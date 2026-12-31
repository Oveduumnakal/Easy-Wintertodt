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

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.MenuEntry;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

/** The warmth that the bag item under the mouse would restore. Client thread only. */
@Singleton
final class HoveredWarmth
{
	/** The warmth one dose of rejuvenation potion restores, by the OSRS wiki. */
	private static final int DOSE = 30;

	private final Client client;
	private final WarmFood food;

	@Inject
	HoveredWarmth(Client client, WarmFood food)
	{
		this.client = client;
		this.food = food;
	}

	/**
	 * How much warmth one click on the hovered item restores.
	 *
	 * @return the warmth out of 100, 0 unless a left click would drink or eat a potion or warming food in the bag
	 */
	int gain()
	{
		int itemId = hoveredItem();
		return WintertodtIds.doses(itemId) > 0 ? DOSE : food.gain(itemId);
	}

	/**
	 * The game's last menu entry is the one a left click would use. With an item or spell selected, or when that entry
	 * is another action such as Drop, the click neither drinks nor eats.
	 */
	private int hoveredItem()
	{
		if (client.isWidgetSelected())
			return -1;

		MenuEntry[] entries = client.getMenu()
				.getMenuEntries();
		if (entries.length == 0)
			return -1;

		MenuEntry top = entries[entries.length - 1];
		String option = top.getOption();
		if (!"Drink".equals(option) && !"Eat".equals(option))
			return -1;

		Widget widget = top.getWidget();
		return widget != null && widget.getId() == InterfaceID.Inventory.ITEMS ? widget.getItemId() : -1;
	}
}
