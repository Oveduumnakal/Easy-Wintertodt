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

import lombok.Getter;

/** What the bag and the worn items hold that matters in a round. */
@Getter
final class BagCount
{
	/** Slots in the bag. */
	static final int SLOTS = 28;

	private int roots;
	private int kindling;
	private int freeSlots = SLOTS;
	private int doses;
	private int unfinishedPotions;
	private int herbs;
	private boolean axe;
	private boolean knife;
	private boolean hammer;
	private boolean tinderbox;
	private boolean fletchingKnife;

	private BagCount()
	{
	}

	/**
	 * Counts the items. An empty slot has an id of -1 or a quantity of 0.
	 *
	 * @param bagIds        the item in each bag slot
	 * @param bagQuantities how many of it, in the same order
	 * @param wornIds       the worn items
	 * @return the counts
	 */
	static BagCount of(int[] bagIds, int[] bagQuantities, int[] wornIds)
	{
		BagCount count = new BagCount();
		for (int slot = 0; slot < bagIds.length; slot++)
		{
			if (bagIds[slot] > 0 && bagQuantities[slot] > 0)
				count.carried(bagIds[slot], bagQuantities[slot]);
		}

		for (int id : wornIds)
		{
			if (id > 0)
				count.tool(id);
		}

		return count;
	}

	private void carried(int id, int quantity)
	{
		freeSlots = Math.max(0, freeSlots - 1);
		doses += WintertodtIds.doses(id) * quantity;
		if (id == WintertodtIds.ROOT)
			roots += quantity;
		else if (id == WintertodtIds.KINDLING)
			kindling += quantity;
		else if (id == WintertodtIds.UNFINISHED_POTION)
			unfinishedPotions += quantity;
		else if (id == WintertodtIds.HERB)
			herbs += quantity;

		knife |= WintertodtIds.isKnife(id);
		tool(id);
	}

	/** The tools that count whether they are carried or worn. */
	private void tool(int id)
	{
		axe |= WintertodtIds.isAxe(id);
		hammer |= WintertodtIds.isHammer(id);
		tinderbox |= WintertodtIds.isTinderbox(id);
		fletchingKnife |= WintertodtIds.isFletchingKnife(id);
	}
}
