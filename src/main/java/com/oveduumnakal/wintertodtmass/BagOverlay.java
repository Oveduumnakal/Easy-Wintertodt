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
package com.oveduumnakal.wintertodtmass;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/** Outlines the bag items named by {@link HighlightState}, each along its own shape. */
@Singleton
final class BagOverlay extends WidgetItemOverlay
{
	private final WintertodtMassConfig config;
	private final HighlightState highlights;
	private final ItemManager itemManager;
	private final Fade fade = new Fade();
	private final BagRoles roles = new BagRoles();
	private double shown;

	@Inject
	BagOverlay(WintertodtMassConfig config, HighlightState highlights, ItemManager itemManager)
	{
		this.config = config;
		this.highlights = highlights;
		this.itemManager = itemManager;
		showOnInventory();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		roles.start();
		shown = fade.update(!highlights.isBusy(), System.currentTimeMillis());
		return super.render(graphics);
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		for (Target target : highlights.targets())
		{
			if (roles.take(target, itemId))
			{
				draw(graphics, itemId, widgetItem);
				return;
			}
		}
	}

	private void draw(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		Rectangle bounds = widgetItem.getCanvasBounds();
		double glow = HighlightStyle.glow(System.currentTimeMillis(), config.glowSpeed(), highlights.isUrgent());
		Color color = HighlightStyle.scale(highlights.color(), shown * glow);
		if (bounds == null || color.getAlpha() == 0)
			return;

		Color opaque = new Color(color.getRed(), color.getGreen(), color.getBlue());
		BufferedImage outline = itemManager.getItemOutline(itemId, widgetItem.getQuantity(), opaque);
		Graphics2D copy = (Graphics2D) graphics.create();
		copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
				color.getAlpha() / 255f));
		copy.drawImage(outline, bounds.x, bounds.y, null);
		copy.dispose();
	}
}
