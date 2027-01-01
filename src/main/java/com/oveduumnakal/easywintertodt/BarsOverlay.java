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
import java.awt.geom.Rectangle2D;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Shows the panel's warmth and time bars above the player's head, for {@link BarsPosition#OVERHEAD}. */
@Singleton
final class BarsOverlay extends Overlay
{
	/** How high above the ground the bars float. It is fixed, so they do not move with the player's animations. */
	private static final int HEIGHT = 200;

	/** The room in pixels left between the player and the bars. */
	private static final int GAP = 14;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final PanelPainter painter;
	private final StepPanel panel;

	@Inject
	BarsOverlay(Client client, EasyWintertodtConfig config, PanelPainter painter, StepPanel panel)
	{
		this.client = client;
		this.config = config;
		this.painter = painter;
		this.panel = panel;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/** Whether the bars are above the player's head now. */
	boolean isShown()
	{
		return config.barsPosition() == BarsPosition.OVERHEAD && panel.getModel() != null;
	}

	/** The place the bars take up on the screen, or {@code null} when they are not shown. */
	Rectangle2D box()
	{
		Player player = client.getLocalPlayer();
		if (player == null || !isShown())
			return null;

		Point head = Perspective.localToCanvas(client, player.getLocalLocation(),
				client.getTopLevelWorldView().getPlane(), HEIGHT);
		if (head == null)
			return null;

		double scale = FloatOverlay.scale(client);
		double width = PanelPainter.BARS_W * scale;
		double tall = PanelPainter.BARS_H * scale;
		return new Rectangle2D.Double(head.getX() - width / 2, head.getY() - GAP - tall, width, tall);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Rectangle2D box = box();
		PanelModel shown = panel.current(System.currentTimeMillis());
		if (box == null || shown == null)
			return null;

		painter.setDanger(config.dangerColor());
		painter.setTextStyle(config.textStyle());
		painter.paintBars(graphics, shown, box.getX(), box.getY(), FloatOverlay.scale(client));

		return null;
	}
}
