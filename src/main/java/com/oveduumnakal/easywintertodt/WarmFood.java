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

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.client.plugins.itemstats.Effect;
import net.runelite.client.plugins.itemstats.ItemStatChanges;
import net.runelite.client.plugins.itemstats.StatChange;
import net.runelite.client.plugins.itemstats.stats.Stats;

/**
 * Tells which food restores warmth. By the OSRS wiki that is any food that heals at least 4 Hitpoints, except the
 * triangle sandwich. What a food heals comes from RuneLite's own Item Stats data, which lacks some hunter meats; all of
 * those heal enough. Client thread only.
 */
@Singleton
final class WarmFood
{
	private static final int MIN_HEAL = 4;

	/** The warmth one bite restores, by the OSRS wiki. */
	private static final int GAIN = 35;

	private static final String EXCEPTION = "triangle sandwich";

	private final Client client;
	private final ItemStatChanges stats;
	private final Map<Integer, Boolean> known = new HashMap<>();

	@Inject
	WarmFood(Client client, ItemStatChanges stats)
	{
		this.client = client;
		this.stats = stats;
	}

	/**
	 * Whether eating an item restores warmth.
	 *
	 * @param itemId the item
	 * @return true for food that does
	 */
	boolean isWarming(int itemId)
	{
		return itemId > 0 && known.computeIfAbsent(itemId, this::look);
	}

	/**
	 * How much warmth one click on an item restores. Hunter meat restores it twice: at once and again 7 ticks later.
	 *
	 * @param itemId the item
	 * @return the warmth out of 100, 0 for anything but warming food
	 */
	int gain(int itemId)
	{
		if (!isWarming(itemId))
			return 0;

		return WintertodtIds.isHunterMeat(itemId) ? 2 * GAIN : GAIN;
	}

	/**
	 * How many bag slots hold food that restores warmth.
	 *
	 * @param itemIds the item in each slot
	 * @return the number of slots
	 */
	int count(int[] itemIds)
	{
		int count = 0;
		for (int id : itemIds)
			if (isWarming(id))
				count++;

		return count;
	}

	private boolean look(int itemId)
	{
		ItemComposition item = client.getItemDefinition(itemId);
		String name = item.getName()
				.toLowerCase(Locale.ROOT);

		return isEaten(item) && !name.contains(EXCEPTION)
				&& (WintertodtIds.isHunterMeat(itemId) || heals(itemId) >= MIN_HEAL);
	}

	private static boolean isEaten(ItemComposition item)
	{
		for (String action : item.getInventoryActions())
			if ("Eat".equals(action))
				return true;

		return false;
	}

	private int heals(int itemId)
	{
		Effect effect = stats.get(itemId);
		if (effect == null)
			return 0;

		int heals = 0;
		for (StatChange change : effect.calculate(client)
				.getStatChanges())
			if (change.getStat() == Stats.HITPOINTS)
				heals = Math.max(heals, change.getTheoretical());

		return heals;
	}
}
