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
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Outlines the inventory tab when the next click is in the bag and the bag is closed. */
@Singleton
final class BagTabOverlay extends Overlay
{
	/** The inventory tab in fixed mode and in the two resizable modes. */
	private static final int[] TABS = {
		InterfaceID.Toplevel.STONE3,
		InterfaceID.ToplevelOsrsStretch.STONE3,
		InterfaceID.ToplevelPreEoc.STONE3,
	};

	private final Client client;
	private final EasyWintertodtConfig config;
	private final HighlightState highlights;

	@Inject
	BagTabOverlay(Client client, EasyWintertodtConfig config, HighlightState highlights)
	{
		this.client = client;
		this.config = config;
		this.highlights = highlights;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Target wanted = highlights.bagTarget();
		if (wanted == null || isVisible(client.getWidget(InterfaceID.Inventory.ITEMS)))
			return null;

		double glow = HighlightStyle.glow(System.currentTimeMillis(), config.glowSpeed(), highlights.isUrgent());
		Color color = HighlightStyle.scale(highlights.color(wanted), glow);
		for (int id : TABS)
		{
			Widget tab = client.getWidget(id);
			if (isVisible(tab))
				outline(graphics, tab.getBounds(), color);
		}

		return null;
	}

	private static boolean isVisible(Widget widget)
	{
		return widget != null && !widget.isHidden();
	}

	private void outline(Graphics2D graphics, Rectangle tab, Color color)
	{
		int width = Math.min(4, config.outlineWidth());
		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setStroke(new BasicStroke(width));
		g.setColor(color);
		g.drawRoundRect(tab.x + width / 2, tab.y + width / 2, tab.width - width, tab.height - width, 8, 8);
		g.dispose();
	}
}
