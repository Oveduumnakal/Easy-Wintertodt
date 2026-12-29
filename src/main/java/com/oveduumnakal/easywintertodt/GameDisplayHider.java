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

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Hides the game's brazier circle, warmth bar and energy bar while a frame is drawn, and shows them again straight
 * after it, so they are never hidden while the game's scripts run: the client skips the timers of hidden widgets, and
 * the energy label's timer runs the countdown between rounds. A part the game hid itself is left alone. It draws
 * nothing; it is an overlay only to be called once the frame is drawn, with {@link #onClientTick} as a fallback. The
 * same method as the Wintertodt Interface Scaler plugin.
 */
@Singleton
final class GameDisplayHider extends Overlay
{
	private static final int[] PARTS = {
		InterfaceID.WintStatus.BRAZIER_LAYER,
		InterfaceID.WintStatus.WARMTH,
		InterfaceID.WintStatus.ENERGY,
	};

	private final Client client;
	private final ClientThread clientThread;

	/** The parts this class has hidden and not yet shown again. */
	private final List<Widget> hidden = new ArrayList<>();

	/** Game ticks the display stays hidden while it cannot be read, as when it reloads around a round's start. */
	static final int GRACE_TICKS = 5;

	private volatile boolean hiding;

	/** Game ticks since our panel could last stand in; more than {@link #GRACE_TICKS} before it ever could. */
	private int unreadable = GRACE_TICKS + 1;

	@Inject
	GameDisplayHider(Client client, ClientThread clientThread)
	{
		this.client = client;
		this.clientThread = clientThread;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
	}

	/**
	 * Whether the game's display may be hidden: our panel stands in for it only when it can show the same three
	 * things. Between rounds the countdown stands in for the energy.
	 *
	 * @param settingOn  whether hiding is turned on
	 * @param panelShown whether our panel is turned on
	 * @param snapshot   this tick's facts
	 * @return true to hide
	 */
	static boolean isWanted(boolean settingOn, boolean panelShown, RoundSnapshot snapshot)
	{
		if (!settingOn || !panelShown || snapshot.getPhase() == RoundPhase.OUTSIDE)
			return false;

		boolean counting = snapshot.getPhase() == RoundPhase.WAITING && snapshot.getSecondsToStart() > 0;
		return snapshot.getPoints() >= 0 && snapshot.getWarmth() >= 0 && (snapshot.getEnergy() >= 0 || counting);
	}

	/**
	 * Decides whether to hide from the next frame on. Call once a game tick in the area.
	 *
	 * @param settingOn  whether hiding is turned on
	 * @param panelShown whether our panel is showing
	 * @param snapshot   this tick's facts
	 */
	void update(boolean settingOn, boolean panelShown, RoundSnapshot snapshot)
	{
		if (isWanted(settingOn, panelShown, snapshot))
			unreadable = 0;
		else if (unreadable <= GRACE_TICKS)
			unreadable++;

		boolean allowed = settingOn && panelShown && snapshot.getPhase() != RoundPhase.OUTSIDE;
		hiding = allowed && unreadable <= GRACE_TICKS;
	}

	/** Whether the display is to be hidden in the next frame. */
	boolean isHiding()
	{
		return hiding;
	}

	/**
	 * How far to the right the game's own display reaches.
	 *
	 * @return its right edge on the screen, or 0 while it is hidden
	 */
	int rightEdge()
	{
		int right = 0;
		for (int part : PARTS)
		{
			Widget widget = client.getWidget(part);
			if (!hiding && widget != null && !widget.isHidden())
				right = Math.max(right, widget.getBounds().x + widget.getBounds().width);
		}

		return right;
	}

	/** Stops hiding from the next frame on and forgets the display was ever read. */
	void show()
	{
		hiding = false;
		unreadable = GRACE_TICKS + 1;
	}

	/** Stops hiding and shows anything still hidden. Call after the event bus has let go of this class. */
	void shutDown()
	{
		hiding = false;
		clientThread.invokeLater(this::restore);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN)
			hiding = false;
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		restore();
		if (!hiding)
			return;

		for (int part : PARTS)
		{
			Widget widget = client.getWidget(part);
			if (widget != null && !widget.isSelfHidden())
			{
				widget.setHidden(true);
				hidden.add(widget);
			}
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		restore();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		restore();
		return null;
	}

	private void restore()
	{
		for (Widget widget : hidden)
			widget.setHidden(false);

		hidden.clear();
	}
}
