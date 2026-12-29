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

import org.junit.Test;

import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The tool lists, animations and bag counting. */
public class GameDataTest
{
	private static final int[] NOTHING = new int[0];

	@Test
	public void emptyBagHasEverySlotFreeAndNoTools()
	{
		BagCount count = BagCount.of(NOTHING, NOTHING, NOTHING);

		assertEquals(28, count.getFreeSlots());
		assertFalse(count.isAxe());
		assertFalse(count.isKnife());
		assertFalse(count.isHammer());
		assertFalse(count.isTinderbox());
	}

	@Test
	public void emptySlotsAreNotCounted()
	{
		BagCount count = BagCount.of(new int[] {-1, ItemID.WINT_BRUMA_ROOT, 0}, new int[] {0, 1, 0}, NOTHING);

		assertEquals(27, count.getFreeSlots());
		assertEquals(1, count.getRoots());
	}

	@Test
	public void fuelAndSuppliesAreCounted()
	{
		int[] ids = {ItemID.WINT_BRUMA_ROOT, ItemID.WINT_BRUMA_ROOT, ItemID.WINT_BRUMA_KINDLING, ItemID.WINT_VIAL,
			ItemID.WINT_HERB};
		int[] quantities = {1, 1, 1, 1, 1};

		BagCount count = BagCount.of(ids, quantities, NOTHING);

		assertEquals(2, count.getRoots());
		assertEquals(1, count.getKindling());
		assertEquals(1, count.getUnfinishedPotions());
		assertEquals(1, count.getHerbs());
		assertEquals(23, count.getFreeSlots());
	}

	@Test
	public void dosesAreSummedOverEveryPotionSize()
	{
		int[] ids = {ItemID.WINT_POTION4, ItemID.WINT_POTION3, ItemID.WINT_POTION2, ItemID.WINT_POTION1};

		BagCount count = BagCount.of(ids, new int[] {1, 1, 1, 1}, NOTHING);

		assertEquals(10, count.getDoses());
	}

	@Test
	public void toolsCountWhenWorn()
	{
		int[] worn = {ItemID.DRAGON_AXE, ItemID.IMCANDO_HAMMER_OFFHAND, ItemID.WINT_TORCH};

		BagCount count = BagCount.of(NOTHING, NOTHING, worn);

		assertTrue(count.isAxe());
		assertTrue(count.isHammer());
		assertTrue(count.isTinderbox());
		assertEquals(28, count.getFreeSlots());
	}

	/** The blessed axe only chops undead trees, so its owner still needs an axe. */
	@Test
	public void blessedAxeIsNoAxe()
	{
		assertFalse(BagCount.of(NOTHING, NOTHING, new int[] {ItemID.ANMA_AXE}).isAxe());
	}

	@Test
	public void onlyFremennikGracefulIsWarm()
	{
		assertTrue(WintertodtIds.isWarmGraceful(ItemID.GRACEFUL_HOOD_FREMENNIK));
		assertTrue(WintertodtIds.isWarmGraceful(ItemID.GRACEFUL_BOOTS_FREMENNIK_WORN));
		assertFalse(WintertodtIds.isWarmGraceful(ItemID.GRACEFUL_HOOD));
		assertFalse(WintertodtIds.isWarmGraceful(ItemID.GRACEFUL_HOOD_HALLOWED));
	}

	@Test
	public void toolsCountWhenCarried()
	{
		int[] ids = {ItemID.BRONZE_AXE, ItemID.HAMMER, ItemID.TINDERBOX, ItemID.KNIFE};

		BagCount count = BagCount.of(ids, new int[] {1, 1, 1, 1}, NOTHING);

		assertTrue(count.isAxe());
		assertTrue(count.isHammer());
		assertTrue(count.isTinderbox());
		assertTrue(count.isKnife());
		assertFalse(count.isFletchingKnife());
	}

	@Test
	public void wieldedFletchingKnifeIsNotAKnifeInTheBag()
	{
		BagCount count = BagCount.of(NOTHING, NOTHING, new int[] {ItemID.FLETCHING_KNIFE});

		assertFalse(count.isKnife());
		assertTrue(count.isFletchingKnife());
	}

	@Test
	public void carriedFletchingKnifeIsBoth()
	{
		BagCount count = BagCount.of(new int[] {ItemID.FLETCHING_KNIFE}, new int[] {1}, NOTHING);

		assertTrue(count.isKnife());
		assertTrue(count.isFletchingKnife());
	}

	@Test
	public void brazierObjectsGiveTheirState()
	{
		assertEquals(BrazierState.UNLIT, WintertodtIds.brazierState(29312));
		assertEquals(BrazierState.BROKEN, WintertodtIds.brazierState(29313));
		assertEquals(BrazierState.LIT, WintertodtIds.brazierState(29314));
		assertEquals(BrazierState.UNKNOWN, WintertodtIds.brazierState(29311));
	}

	@Test
	public void animationsGiveActivities()
	{
		assertEquals(Activity.CHOPPING, WintertodtIds.activityOf(AnimationID.HUMAN_WOODCUTTING_DRAGON_AXE));
		assertEquals(Activity.FLETCHING, WintertodtIds.activityOf(AnimationID.HUMAN_FLETCHING));
		assertEquals(Activity.FEEDING, WintertodtIds.activityOf(AnimationID.HUMAN_PICKUPTABLE));
		assertEquals(Activity.LIGHTING, WintertodtIds.activityOf(AnimationID.WINT_LIGHT_BRAZIER_BRUMA));
		assertEquals(Activity.REPAIRING, WintertodtIds.activityOf(AnimationID.HUMAN_POH_BUILD));
		assertNull(WintertodtIds.activityOf(-1));
	}
}
