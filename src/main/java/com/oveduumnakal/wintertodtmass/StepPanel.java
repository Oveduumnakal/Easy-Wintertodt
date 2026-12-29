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

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * The card as a RuneLite overlay. It can be moved and, with the overlay key held, resized by its edge; everything
 * scales together and RuneLite remembers the size and place. The plugin adds it to the overlay manager, hands it a
 * finished model each tick with {@link #setModel}, and removes it on shut down.
 */
@Singleton
class StepPanel extends Overlay
{
	private final ItemManager itemManager;
	private final WintertodtMassConfig config;
	private final PanelResize resize = new PanelResize();
	private PanelPainter painter;
	private volatile PanelModel model;

	@Inject
	StepPanel(ItemManager itemManager, WintertodtMassConfig config)
	{
		this.itemManager = itemManager;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(PRIORITY_HIGH);
		setResizable(true);
		setMinimumSize((int) Math.round(PanelPainter.H * PanelResize.MIN_SCALE));
	}

	/**
	 * Sets what the card shows from the next frame on.
	 *
	 * @param model the card, or null to show nothing
	 */
	void setModel(PanelModel model)
	{
		this.model = model;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		PanelModel shown = model;
		if (shown == null || !config.showPanel())
			return null;

		if (painter == null)
			painter = new PanelPainter(icons());

		Dimension preferred = getPreferredSize();
		Dimension size = resize.update(preferred);
		if (preferred != null && !preferred.equals(size))
			setPreferredSize(size);

		painter.paint(graphics, shown, resize.scale(), System.currentTimeMillis());

		return size;
	}

	private Map<PanelIcon, BufferedImage> icons()
	{
		Map<PanelIcon, BufferedImage> icons = new EnumMap<>(PanelIcon.class);
		icons.put(PanelIcon.ROOT, itemManager.getImage(ItemID.WINT_BRUMA_ROOT));
		icons.put(PanelIcon.KINDLING, itemManager.getImage(ItemID.WINT_BRUMA_KINDLING));
		icons.put(PanelIcon.POTION, itemManager.getImage(ItemID.WINT_POTION4));
		icons.put(PanelIcon.KNIFE, itemManager.getImage(ItemID.KNIFE));
		icons.put(PanelIcon.AXE, itemManager.getImage(ItemID.BRONZE_AXE));
		icons.put(PanelIcon.HAMMER, itemManager.getImage(ItemID.HAMMER));
		icons.put(PanelIcon.TINDERBOX, itemManager.getImage(ItemID.TINDERBOX));

		return icons;
	}
}
