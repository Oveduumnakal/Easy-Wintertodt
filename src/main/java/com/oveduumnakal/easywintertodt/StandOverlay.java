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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Outlines the tile in {@link StandTile} until the player stands on it. It does not glow: it is not the next click. */
@Singleton
final class StandOverlay extends Overlay
{
	private static final double FILL_SHARE = 0.18;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final StandTile stand;
	private final Fade fade = new Fade();

	@Inject
	StandOverlay(Client client, EasyWintertodtConfig config, StandTile stand)
	{
		this.client = client;
		this.config = config;
		this.stand = stand;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		WorldPoint tile = stand.get();
		Player player = client.getLocalPlayer();
		if (tile == null || player == null)
			return null;

		double shown = fade.update(!tile.equals(player.getWorldLocation()), System.currentTimeMillis());
		LocalPoint local = LocalPoint.fromWorld(client.getTopLevelWorldView(), tile);
		Polygon shape = local == null ? null : Perspective.getCanvasTilePoly(client, local);
		if (shape == null || shown == 0)
			return null;

		Color color = HighlightStyle.scale(config.highlightColor(), shown);
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setColor(HighlightStyle.scale(color, FILL_SHARE));
		g.fill(shape);
		g.setColor(HighlightStyle.rim(color));
		g.setStroke(new BasicStroke(config.outlineWidth() + HighlightStyle.RIM, BasicStroke.CAP_ROUND,
				BasicStroke.JOIN_ROUND));
		g.draw(shape);
		g.setColor(color);
		g.setStroke(new BasicStroke(config.outlineWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(shape);
		g.dispose();

		return null;
	}
}
