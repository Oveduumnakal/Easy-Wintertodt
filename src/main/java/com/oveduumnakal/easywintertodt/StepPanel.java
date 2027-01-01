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
import java.awt.geom.Point2D;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The card as a RuneLite overlay. It can be moved and, with the overlay key held, resized by its edge; everything
 * scales together and RuneLite remembers the size and place. The plugin adds it to the overlay manager, hands it a
 * finished model each tick with {@link #setModel}, and removes it on shut down.
 */
@Singleton
class StepPanel extends Overlay
{
	private final Client client;
	private final EasyWintertodtConfig config;
	private final PanelResize resize = new PanelResize();
	private final Countdown countdown;
	private final TimeLeft timeLeft = new TimeLeft();
	private final PanelPainter painter;
	private final GameDisplayHider display;
	private final HoveredWarmth hovered;
	private volatile PanelModel model;

	@Inject
	StepPanel(EasyWintertodtPlugin plugin, Client client, PanelPainter painter, GameDisplayHider display,
			EasyWintertodtConfig config, Countdown countdown, HoveredWarmth hovered)
	{
		super(plugin);
		this.countdown = countdown;
		this.hovered = hovered;
		this.client = client;
		this.painter = painter;
		this.display = display;
		this.config = config;
		setPosition(OverlayPosition.TOP_CENTER);
		setPriority(PRIORITY_HIGH);
		setResizable(true);
		setMinimumSize((int) Math.round(PanelPainter.SHORT_H * PanelResize.MIN_SCALE));
		addMenuEntry(MenuAction.RUNELITE_OVERLAY_CONFIG, OverlayManager.OPTION_CONFIGURE, "Easy Wintertodt panel");
	}

	/**
	 * Takes the game's wait for the next round. Call once a game tick, on the client thread.
	 *
	 * @param ticks the game ticks until the round starts; 0 when not counting
	 */
	void setTicksToStart(int ticks)
	{
		countdown.update(ticks, System.currentTimeMillis());
	}

	/** Shows nothing and forgets the countdown. */
	void clear()
	{
		setModel(null);
		countdown.reset();
	}

	/**
	 * Sets what the card shows from the next frame on. Call once a game tick, on the client thread.
	 *
	 * @param model the card, or null to show nothing
	 */
	void setModel(PanelModel model)
	{
		timeLeft.update(model == null ? -1 : model.getSecondsLeft(), System.currentTimeMillis());
		this.model = model;
	}

	/**
	 * What to show at a moment: this tick's facts with the clocks run on, and what the hovered potion or food adds.
	 *
	 * @param now the time in milliseconds
	 * @return the card, or null for nothing
	 */
	PanelModel current(long now)
	{
		PanelModel shown = model;
		if (shown == null)
			return null;

		PanelModel.PanelModelBuilder builder = shown.toBuilder();
		if (shown.isLobby())
			builder.countdown(countdown.left(now));
		else
			builder.secondsLeft(timeLeft.seconds(now));

		int gain = hovered.gain();
		if (gain > 0)
			builder.warmthGain(gain);

		return builder.build();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		long now = System.currentTimeMillis();
		PanelModel shown = current(now);
		if (shown == null || !config.showPanel())
			return null;

		painter.setDanger(config.dangerColor());
		painter.setTextStyle(config.textStyle());
		resize.setUsual(CanvasSize.factor(client));
		boolean bars = config.barsPosition() == BarsPosition.UI;
		int height = bars ? PanelPainter.H : PanelPainter.SHORT_H;
		Dimension turned = resize.setHeight(height);
		if (turned != null && getPreferredSize() != null)
			setPreferredSize(turned);

		Dimension preferred = getPreferredSize();
		Dimension size = resize.update(preferred);
		if (preferred != null && !preferred.equals(size))
			setPreferredSize(size);

		int viewLeft = client.getViewportXOffset();
		setPosition(place(display.rightEdge(), viewLeft + (client.getViewportWidth() - size.width) / 2));
		double scale = resize.scale();
		painter.paint(graphics, shown, scale, now, bars);
		if (shown.isLobby() && shown.getRewards() >= 0)
		{
			int viewRight = viewLeft + client.getViewportWidth();
			Point2D spot = RewardsPlace.of(corner(), getBounds().x, viewRight, scale, height);
			painter.paintRewards(graphics, shown.getRewards(), shown.getRewardsEarned(), spot.getX(), spot.getY(),
					scale, height);
		}

		return size;
	}

	/**
	 * Where the card goes until the player moves it: the top middle, or above the chat box when the game's own display
	 * is in the way there.
	 *
	 * @param displayRight the right edge of the game's display, 0 when it is hidden
	 * @param cardLeft     the left edge of a card in the top middle
	 */
	static OverlayPosition place(int displayRight, int cardLeft)
	{
		return displayRight > cardLeft ? OverlayPosition.ABOVE_CHATBOX_RIGHT : OverlayPosition.TOP_CENTER;
	}

	/** What the card shows, or {@code null} for nothing. */
	PanelModel getModel()
	{
		return model;
	}

	/** RuneLite saves the place and size under this name, so it must differ from every other plugin's. */
	@Override
	public String getName()
	{
		return "EasyWintertodtPanel";
	}

	/** The corner the card is snapped to, or null when the player put it somewhere else. */
	private OverlayPosition corner()
	{
		if (getPreferredLocation() != null)
			return null;

		return getPreferredPosition() == null ? getPosition() : getPreferredPosition();
	}
}
