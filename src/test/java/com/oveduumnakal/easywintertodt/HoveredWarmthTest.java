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

import com.google.inject.Guice;
import org.junit.Before;
import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.Menu;
import net.runelite.api.MenuEntry;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.plugins.itemstats.ItemStatChanges;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What hovering a bag item promises, with RuneLite's real healing data. */
public class HoveredWarmthTest
{
	private static final int BAG = InterfaceID.Inventory.ITEMS;

	private final Client client = mock(Client.class);
	private final Menu menu = mock(Menu.class);
	private final HoveredWarmth hovered = new HoveredWarmth(client, new WarmFood(client, Guice.createInjector()
			.getInstance(ItemStatChanges.class)));

	@Before
	public void start()
	{
		ItemComposition item = mock(ItemComposition.class);
		when(item.getName()).thenReturn("Food");
		when(item.getInventoryActions()).thenReturn(new String[] {"Eat", null, null, null, "Drop"});
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getMenu()).thenReturn(menu);
	}

	private static MenuEntry entry(int widgetId, int itemId)
	{
		Widget widget = mock(Widget.class);
		when(widget.getId()).thenReturn(widgetId);
		when(widget.getItemId()).thenReturn(itemId);
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getWidget()).thenReturn(widget);
		when(entry.getOption()).thenReturn(WintertodtIds.doses(itemId) > 0 ? "Drink" : "Eat");

		return entry;
	}

	private int over(MenuEntry... entries)
	{
		when(menu.getMenuEntries()).thenReturn(entries);
		return hovered.gain();
	}

	@Test
	public void everyPotionRestoresOneDose()
	{
		for (int potion : new int[] {ItemID.WINT_POTION1, ItemID.WINT_POTION2, ItemID.WINT_POTION3,
			ItemID.WINT_POTION4})
			assertEquals(30, over(entry(BAG, potion)));
	}

	@Test
	public void foodRestoresABiteAndHunterMeatTwo()
	{
		assertEquals(35, over(entry(BAG, ItemID.SHARK)));
		assertEquals(35, over(entry(BAG, ItemID.CAKE)));
		for (int meat : new int[] {ItemID.WILDKEBBIT_COOKED, ItemID.BARBKEBBIT_COOKED, ItemID.DASHINGKEBBIT_COOKED,
			ItemID.FENNECFOX_COOKED, ItemID.ANTELOPESUN_COOKED, ItemID.ANTELOPEMOON_COOKED, ItemID.LARUPIA_COOKED,
			ItemID.GRAAHK_COOKED, ItemID.KYATT_COOKED})
			assertEquals("item " + meat, 70, over(entry(BAG, meat)));
	}

	@Test
	public void nothingElseCounts()
	{
		assertEquals(0, over());
		assertEquals(0, over(mock(MenuEntry.class)));
		assertEquals(0, over(entry(BAG, ItemID.SHRIMP)));
		assertEquals(0, over(entry(BAG, ItemID.WINT_VIAL)));
		assertEquals(0, over(entry(BAG, -1)));
		assertEquals("not in the bag", 0, over(entry(InterfaceID.Bankmain.ITEMS, ItemID.SHARK)));
		assertEquals("the last entry is the hovered one", 0,
				over(entry(BAG, ItemID.SHARK), entry(BAG, ItemID.KNIFE)));
	}

	/** With "Use" or a spell picked, a left click uses it on the item and nothing is drunk or eaten. */
	@Test
	public void noPreviewWhileSomethingIsSelected()
	{
		when(client.isWidgetSelected()).thenReturn(true);
		assertEquals(0, over(entry(BAG, ItemID.WINT_POTION4)));
		assertEquals(0, over(entry(BAG, ItemID.SHARK)));

		when(client.isWidgetSelected()).thenReturn(false);
		assertEquals(30, over(entry(BAG, ItemID.WINT_POTION4)));
	}

	@Test
	public void noPreviewWhenTheLeftClickDoesSomethingElse()
	{
		for (String option : new String[] {"Drop", "Use", "Examine"})
		{
			for (int itemId : new int[] {ItemID.WINT_POTION4, ItemID.SHARK})
			{
				MenuEntry entry = entry(BAG, itemId);
				when(entry.getOption()).thenReturn(option);
				assertEquals(option, 0, over(entry));
			}
		}

		assertEquals(35, over(entry(BAG, ItemID.SHARK)));
	}
}
