/*
 * Copyright (c) 2026, Oveduumnakal
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.oveduumnakal.easywintertodt;

import java.awt.TrayIcon;
import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.BiConsumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.runelite.client.Notifier;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.config.Notification;
import net.runelite.client.config.NotificationSound;
import net.runelite.client.config.RequestFocusType;
import net.runelite.client.config.RuneLiteConfig;

/**
 * Plays at most one of the plugin's sounds per tick, and sends the optional RuneLite notification with it. The sounds
 * are class resources played on the client's background executor, so they are heard with the game focused and never
 * hold up the game. {@link #onTick} and {@link #reset} belong on the client thread.
 */
@Singleton
class RoundAlerts
{
	private static final Logger log = LoggerFactory.getLogger(RoundAlerts.class);

	/** The shortest idle delay; arriving somewhere and starting to work alone takes up to 3 ticks. */
	private static final int MIN_IDLE_TICKS = 4;

	/** Ticks the ring pulses after the goal is scored, about 3 seconds. */
	private static final int CHEER_TICKS = 5;

	private final EasyWintertodtConfig config;
	private final RuneLiteConfig runeLiteConfig;
	private final AudioPlayer audioPlayer;
	private final ScheduledExecutorService executor;
	private final BiConsumer<Notification, String> notifications;
	private final IdleWatch idleWatch = new IdleWatch();
	private final AlertCauses causes = new AlertCauses();
	private int cheering;

	@Inject
	RoundAlerts(EasyWintertodtConfig config, RuneLiteConfig runeLiteConfig, AudioPlayer audioPlayer,
		ScheduledExecutorService executor, Notifier notifier)
	{
		this(config, runeLiteConfig, audioPlayer, executor, notifier::notify);
	}

	RoundAlerts(EasyWintertodtConfig config, RuneLiteConfig runeLiteConfig, AudioPlayer audioPlayer,
		ScheduledExecutorService executor, BiConsumer<Notification, String> notifications)
	{
		this.config = config;
		this.runeLiteConfig = runeLiteConfig;
		this.audioPlayer = audioPlayer;
		this.executor = executor;
		this.notifications = notifications;
	}

	/**
	 * Takes one game tick's facts.
	 *
	 * @param s the tick's facts
	 * @param a what the player is being told to do
	 * @param interrupted the game reported an interruption this tick
	 */
	void onTick(RoundSnapshot s, Advice a, boolean interrupted)
	{
		boolean idleNow = idleWatch.update(s, a, interrupted, Math.max(MIN_IDLE_TICKS, config.idleTicks()));
		Set<AlertCause> due = causes.due(s, a, idleNow, config.roundStartSeconds());
		cheering = due.contains(AlertCause.GOAL_REACHED) ? CHEER_TICKS : Math.max(0, cheering - 1);
		if (due.isEmpty())
			return;

		log.debug("RoundLog tick={} alerts={}", s.getTick(), due);
		SoundLevel level = config.soundLevel();
		play(AlertPicker.pick(due, level));
		notify(AlertPicker.pick(due, level == SoundLevel.OFF ? SoundLevel.ALL : level));
	}

	/** Whether the player is stopped, which makes the card's edge flash. */
	boolean isStopped()
	{
		return idleWatch.isStopped();
	}

	/** Whether the points goal was scored in the last few seconds. */
	boolean isCheering()
	{
		return cheering > 0;
	}

	/** Forgets everything, on leaving the area, hopping, logging out or shutting down. */
	void reset()
	{
		idleWatch.reset();
		causes.reset();
		cheering = 0;
	}

	/** Plays one sound at the current volume, for trying out the volume setting; silent while sounds are off. */
	void playSample()
	{
		if (config.soundLevel() != SoundLevel.OFF)
			play(AlertCause.CHOPPED_ENOUGH);
	}

	/**
	 * The gain that gives a volume setting.
	 *
	 * @param volume the volume, above 0; 100 or more leaves the sound as it is
	 * @return the change in decibels, never above 0
	 */
	static float gain(int volume)
	{
		int held = Math.max(1, Math.min(100, volume));

		return (float) (20 * Math.log10(held / 100.0));
	}

	/**
	 * The notification to send so that it shows while the game is focused and makes no sound of its own. RuneLite
	 * replaces a notification the player has not customised with its global settings, which stay silent while focused,
	 * so those settings are copied in here instead.
	 *
	 * @param chosen the plugin's notification setting
	 * @param global RuneLite's notification settings, used where the player has not customised this one
	 * @return the notification to send, or null when the setting is off
	 */
	static Notification focused(Notification chosen, RuneLiteConfig global)
	{
		if (chosen == null || !chosen.isEnabled())
			return null;

		Notification base = chosen;
		if (!chosen.isOverride() || !chosen.isInitialized())
			base = chosen.withTray(global.enableTrayNotifications())
				.withRequestFocus(global.notificationRequestFocus())
				.withTimeout(global.notificationTimeout())
				.withGameMessage(global.enableGameMessageNotification())
				.withFlash(global.flashNotification())
				.withFlashColor(global.notificationFlashColor());

		RequestFocusType focus = base.getRequestFocus() == null ? RequestFocusType.OFF : base.getRequestFocus();
		FlashNotification flash = base.getFlash() == null ? FlashNotification.DISABLED : base.getFlash();
		TrayIcon.MessageType icon = base.getTrayIconType() == null ? TrayIcon.MessageType.NONE : base.getTrayIconType();

		return base.withOverride(true)
			.withInitialized(true)
			.withSendWhenFocused(true)
			.withSound(NotificationSound.OFF)
			.withRequestFocus(focus)
			.withFlash(flash)
			.withTrayIconType(icon);
	}

	private void play(AlertCause cause)
	{
		int volume = config.volume();
		if (cause == null || volume <= 0)
			return;

		String resource = cause.alert().resource();
		float gain = gain(volume);
		executor.execute(() ->
		{
			try
			{
				audioPlayer.play(RoundAlerts.class, resource, gain);
			}
			catch (IOException | UnsupportedAudioFileException | LineUnavailableException | IllegalArgumentException e)
			{
				log.debug("Could not play {}", resource, e);
			}
		});
	}

	private void notify(AlertCause cause)
	{
		if (cause == null)
			return;

		Notification notification = focused(config.notification(), runeLiteConfig);
		if (notification != null)
			notifications.accept(notification, cause.message());
	}
}
