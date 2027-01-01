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

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.WeakHashMap;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/**
 * Outlines the bag items named by {@link HighlightState}, each along its own shape. RuneLite's item outline is one
 * pixel wide, so it is widened to the "Outline width" setting, away from the item and fading out like in the arena.
 */
@Singleton
final class BagOverlay extends WidgetItemOverlay
{
	/** The widest outline, which just reaches the next item. */
	private static final int MAX_WIDTH = 6;

	/** How many of the outer pixels fade out. */
	private static final int FEATHER = 2;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final HighlightState highlights;
	private final ItemManager itemManager;
	private final Fade fade = new Fade();
	private final BagRoles roles;
	private final Map<BufferedImage, BufferedImage> widened = new WeakHashMap<>();
	private int widenedTo;
	private double shown;

	@Inject
	BagOverlay(Client client, EasyWintertodtConfig config, HighlightState highlights, ItemManager itemManager,
		WarmFood food)
	{
		this.client = client;
		this.config = config;
		this.highlights = highlights;
		this.itemManager = itemManager;
		roles = new BagRoles(food::isWarming);
		showOnInventory();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		roles.start(roots(), held());
		shown = fade.update(!highlights.isBusy(), System.currentTimeMillis());
		return super.render(graphics);
	}

	private int roots()
	{
		ItemContainer bag = client.getItemContainer(InventoryID.INV);
		if (bag == null)
			return 0;

		int count = 0;
		for (Item item : bag.getItems())
			if (item.getId() == WintertodtIds.ROOT)
				count++;

		return count;
	}

	/** The item picked with "Use", waiting for the one to use it on; -1 for none. */
	private int held()
	{
		Widget selected = client.isWidgetSelected() ? client.getSelectedWidget() : null;

		return selected == null ? -1 : selected.getItemId();
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		for (Target target : highlights.targets())
		{
			if (roles.take(target, itemId))
			{
				double glow = HighlightStyle.glow(System.currentTimeMillis(), config.glowSpeed(),
						highlights.isUrgent());
				draw(graphics, itemId, widgetItem, HighlightStyle.scale(highlights.color(target),
						HighlightState.isFading(target) ? shown * glow : glow));
				return;
			}
		}

		for (Target target : highlights.outlines())
		{
			if (roles.take(target, itemId))
			{
				draw(graphics, itemId, widgetItem, highlights.outlineColor(target, config.highlightColor()));
				return;
			}
		}
	}

	private void draw(Graphics2D graphics, int itemId, WidgetItem widgetItem, Color color)
	{
		Rectangle bounds = widgetItem.getCanvasBounds();
		if (bounds == null || color.getAlpha() == 0)
			return;

		Color opaque = new Color(color.getRed(), color.getGreen(), color.getBlue());
		BufferedImage outline = itemManager.getItemOutline(itemId, widgetItem.getQuantity(), opaque);
		if (outline == null)
			return;

		int width = Math.min(MAX_WIDTH, config.outlineWidth());
		BufferedImage wide = widened(outline, itemId, width);
		Graphics2D copy = (Graphics2D) graphics.create();
		copy.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER,
				color.getAlpha() / 255f));
		copy.drawImage(wide, bounds.x - width + 1, bounds.y - width + 1, null);
		copy.dispose();
	}

	/** The widened outline, made once for each item and colour. */
	private BufferedImage widened(BufferedImage outline, int itemId, int width)
	{
		if (width != widenedTo)
		{
			widened.clear();
			widenedTo = width;
		}

		BufferedImage wide = widened.get(outline);
		if (wide != null)
			return wide;

		BufferedImage item = itemManager.getImage(itemId);
		wide = widen(outline, item, width);
		if (isDrawn(item))
			widened.put(outline, wide);

		return wide;
	}

	/** Whether an item's picture has arrived: RuneLite fills it in a little after it is first asked for. */
	private static boolean isDrawn(BufferedImage item)
	{
		for (int y = 0; y < item.getHeight(); y++)
			for (int x = 0; x < item.getWidth(); x++)
				if (item.getRGB(x, y) >>> 24 != 0)
					return true;

		return false;
	}

	/**
	 * Widens a one-pixel outline away from its item, fading out over the last pixels.
	 *
	 * @param outline the outline
	 * @param item    the item's picture, which stays uncovered
	 * @param width   the wanted width in pixels, at least 1
	 * @return the wide outline, larger than the item by the width less 1 on every side
	 */
	static BufferedImage widen(BufferedImage outline, BufferedImage item, int width)
	{
		int reach = width - 1;
		BufferedImage wide = new BufferedImage(outline.getWidth() + 2 * reach, outline.getHeight() + 2 * reach,
				BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < outline.getHeight(); y++)
			for (int x = 0; x < outline.getWidth(); x++)
				if (outline.getRGB(x, y) >>> 24 != 0)
					spread(wide, x + reach, y + reach, outline.getRGB(x, y), width);

		for (int y = 0; y < outline.getHeight(); y++)
			for (int x = 0; x < outline.getWidth(); x++)
				if (outline.getRGB(x, y) >>> 24 == 0 && covers(item, x, y))
					wide.setRGB(x + reach, y + reach, 0);

		return wide;
	}

	private static boolean covers(BufferedImage item, int x, int y)
	{
		return x < item.getWidth() && y < item.getHeight() && item.getRGB(x, y) >>> 24 != 0;
	}

	/** Draws one pixel of the outline as a round dot, keeping whatever is already stronger. */
	private static void spread(BufferedImage wide, int x, int y, int rgb, int width)
	{
		int reach = width - 1;
		double fading = Math.min(FEATHER, reach) + 1.0;
		for (int dy = -reach; dy <= reach; dy++)
		{
			for (int dx = -reach; dx <= reach; dx++)
			{
				double strength = Math.min(1, (width - Math.hypot(dx, dy)) / fading);
				int alpha = (int) Math.round(255 * Math.max(0, strength));
				if (alpha > wide.getRGB(x + dx, y + dy) >>> 24)
					wide.setRGB(x + dx, y + dy, alpha << 24 | rgb & 0xFFFFFF);
			}
		}
	}
}
