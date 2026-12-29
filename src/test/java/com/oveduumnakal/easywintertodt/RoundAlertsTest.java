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

import java.awt.Color;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.junit.After;
import org.junit.Test;

import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.config.FlashNotification;
import net.runelite.client.config.Notification;
import net.runelite.client.config.NotificationSound;
import net.runelite.client.config.RequestFocusType;
import net.runelite.client.config.RuneLiteConfig;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The sounds that are played, the notification that goes with them, and the sound files themselves. */
public class RoundAlertsTest
{
	private final List<String> played = new ArrayList<>();
	private final List<Float> gains = new ArrayList<>();
	private final List<String> notified = new ArrayList<>();

	private SoundLevel level = SoundLevel.ALL;
	private int volume = 60;
	private Notification notification = Notification.OFF;

	private final ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(1)
	{
		@Override
		public void execute(Runnable command)
		{
			command.run();
		}
	};

	private final RuneLiteConfig global = new RuneLiteConfig()
	{
		@Override
		public FlashNotification flashNotification()
		{
			return FlashNotification.FLASH_TWO_SECONDS;
		}
	};

	private final EasyWintertodtConfig config = new EasyWintertodtConfig()
	{
		@Override
		public SoundLevel soundLevel()
		{
			return level;
		}

		@Override
		public int volume()
		{
			return volume;
		}

		@Override
		public Notification notification()
		{
			return notification;
		}
	};

	private final AudioPlayer player = new AudioPlayer()
	{
		@Override
		public void play(Class<?> resources, String path, float gain)
		{
			assertNotNull(path, resources.getResource(path));
			played.add(path);
			gains.add(gain);
		}
	};

	private final RoundAlerts alerts = new RoundAlerts(config, global, player, executor,
		(n, message) -> notified.add(message));

	@After
	public void stopExecutor()
	{
		executor.shutdownNow();
	}

	private void lowAndIdleInOneTick()
	{
		for (int i = 0; i < 4; i++)
			alerts.onTick(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP), false);

		alerts.onTick(FaceFixtures.active()
			.toBuilder()
			.warmth(20)
			.build(), FaceFixtures.advice(Step.DRINK), false);
	}

	@Test
	public void twoCausesInOneTickPlayTheMoreImportantOne()
	{
		lowAndIdleInOneTick();
		assertEquals(List.of("danger.wav"), played);
		assertTrue(alerts.isStopped());
	}

	@Test
	public void volumeZeroAndOffAreSilent()
	{
		volume = 0;
		lowAndIdleInOneTick();
		volume = 60;
		level = SoundLevel.OFF;
		alerts.reset();
		lowAndIdleInOneTick();
		assertTrue(played.isEmpty());
	}

	@Test
	public void theNotificationStillGoesOutWithSoundsOff()
	{
		level = SoundLevel.OFF;
		notification = Notification.ON;
		lowAndIdleInOneTick();
		assertEquals(List.of(AlertCause.LOW_WARMTH.message()), notified);
		assertTrue(played.isEmpty());
	}

	@Test
	public void noNotificationWhenTheSettingIsOff()
	{
		lowAndIdleInOneTick();
		assertTrue(notified.isEmpty());
		assertNull(RoundAlerts.focused(Notification.OFF, global));
		assertNull(RoundAlerts.focused(null, global));
	}

	@Test
	public void aFreshNotificationTakesTheGlobalSettingsButShowsWhileFocusedWithoutSound()
	{
		Notification sent = RoundAlerts.focused(Notification.ON, global);
		assertTrue(sent.isEnabled());
		assertTrue(sent.isOverride());
		assertTrue(sent.isInitialized());
		assertTrue(sent.isSendWhenFocused());
		assertTrue(sent.isTray());
		assertEquals(NotificationSound.OFF, sent.getSound());
		assertEquals(RequestFocusType.OFF, sent.getRequestFocus());
		assertEquals(FlashNotification.FLASH_TWO_SECONDS, sent.getFlash());
		assertNotNull(sent.getTrayIconType());
	}

	@Test
	public void aCustomisedNotificationKeepsItsOwnChoices()
	{
		Notification own = Notification.ON.withOverride(true)
			.withInitialized(true)
			.withFlash(FlashNotification.SOLID_TWO_SECONDS)
			.withFlashColor(Color.RED)
			.withSound(NotificationSound.NATIVE)
			.withRequestFocus(RequestFocusType.TASKBAR);
		Notification sent = RoundAlerts.focused(own, global);
		assertEquals(FlashNotification.SOLID_TWO_SECONDS, sent.getFlash());
		assertEquals(Color.RED, sent.getFlashColor());
		assertEquals(RequestFocusType.TASKBAR, sent.getRequestFocus());
		assertEquals(NotificationSound.OFF, sent.getSound());
		assertTrue(sent.isSendWhenFocused());
	}

	@Test
	public void volumeBecomesDecibels()
	{
		assertEquals(0f, RoundAlerts.gain(100), 0f);
		assertEquals(0f, RoundAlerts.gain(500), 0f);
		assertEquals(-6.02f, RoundAlerts.gain(50), 0.01f);
		assertEquals(-40f, RoundAlerts.gain(1), 0.01f);
		assertEquals(-40f, RoundAlerts.gain(0), 0.01f);
		volume = 50;
		lowAndIdleInOneTick();
		assertEquals(-6.02f, gains.get(0), 0.01f);
	}

	@Test
	public void theSoundsAreShortPcmThatFadesInAndOutWithoutClipping()
		throws IOException, UnsupportedAudioFileException
	{
		for (Alert alert : Alert.values())
		{
			try (InputStream in = RoundAlerts.class.getResourceAsStream(alert.resource());
				AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in)))
			{
				AudioFormat format = audio.getFormat();
				assertEquals(AudioFormat.Encoding.PCM_SIGNED, format.getEncoding());
				assertEquals(16, format.getSampleSizeInBits());
				assertEquals(1, format.getChannels());
				byte[] data = audio.readAllBytes();
				assertTrue(data.length / 2 < format.getSampleRate());
				int peak = 0;
				for (int i = 0; i < data.length; i += 2)
					peak = Math.max(peak, Math.abs(sample(data, i)));

				assertTrue(alert.name(), peak > 16000 && peak < 30000);
				assertTrue(alert.name(), Math.abs(sample(data, 0)) < 200);
				assertTrue(alert.name(), Math.abs(sample(data, data.length - 2)) < 200);
			}
		}
	}

	private static int sample(byte[] data, int at)
	{
		return (short) (data[at] & 0xff | data[at + 1] << 8);
	}
}
