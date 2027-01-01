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

import java.util.EnumSet;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Missing tools and potion steps. */
public class SupplyCheckTest
{
	private static final RoundSnapshot NOTHING = RoundSnapshot.builder()
			.phase(RoundPhase.WAITING)
			.freeSlots(28)
			.build();

	/** With nothing carried every crate and the herbs are wanted. */
	@Test
	public void nothingCarried()
	{
		assertEquals(EnumSet.of(Target.CRATE_AXE, Target.CRATE_KNIFE, Target.CRATE_HAMMER, Target.CRATE_TINDERBOX,
				Target.CRATE_POTION, Target.HERB_ROOTS), SupplyCheck.missing(NOTHING, Snapshots.settings()));
	}

	/** Tools that are carried or equipped are not asked for, whichever item counted for them. */
	@Test
	public void toolsHeld()
	{
		assertTrue(SupplyCheck.missing(Snapshots.active(), Snapshots.settings()).isEmpty());
	}

	/** A wielded fletching knife is not a knife in the bag. */
	@Test
	public void fletchingKnifeAlone()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.knife(false)
				.fletchingKnife(true)
				.build();
		assertEquals(EnumSet.of(Target.CRATE_KNIFE), SupplyCheck.missing(s, Snapshots.settings()));
	}

	/** The hammer is only asked for when it is wanted. */
	@Test
	public void hammerOptional()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.hammer(false)
				.build();
		AdvisorSettings noHammer = Snapshots.settings()
				.toBuilder()
				.needHammer(false)
				.build();
		assertEquals(EnumSet.of(Target.CRATE_HAMMER), SupplyCheck.missing(s, Snapshots.settings()));
		assertTrue(SupplyCheck.missing(s, noHammer).isEmpty());
	}

	/** With "Relight and repair" off no brazier tool is used, so none is asked for. */
	@Test
	public void noBrazierToolsWithoutTheCues()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.hammer(false)
				.tinderbox(false)
				.build();
		AdvisorSettings off = Snapshots.settings()
				.toBuilder()
				.brazierCues(false)
				.build();
		assertEquals(EnumSet.of(Target.CRATE_HAMMER, Target.CRATE_TINDERBOX),
				SupplyCheck.missing(s, Snapshots.settings()));
		assertTrue(SupplyCheck.missing(s, off).isEmpty());
	}

	/** Three doses ask for one potion, and eight wanted with none for two. */
	@Test
	public void potionCount()
	{
		assertEquals(1, potions(3, 4));
		assertEquals(0, potions(4, 4));
		assertEquals(0, potions(6, 4));
		assertEquals(2, potions(0, 8));
		assertEquals(2, potions(3, 8));
		assertEquals(0, potions(0, 0));
		assertEquals(1, potions(-1, 4));
	}

	/** An unfinished potion already carried counts, and only the herb is left. */
	@Test
	public void unfinishedAlreadyCarried()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.doses(3)
				.unfinishedPotions(1)
				.build();
		assertEquals(EnumSet.of(Target.HERB_ROOTS), SupplyCheck.missing(s, Snapshots.settings()));
	}

	/** A herb without a potion asks for the potion, and both held ask to be mixed. */
	@Test
	public void herbAndMix()
	{
		RoundSnapshot herb = Snapshots.active()
				.toBuilder()
				.doses(3)
				.herbs(1)
				.build();
		RoundSnapshot both = herb.toBuilder()
				.unfinishedPotions(1)
				.build();
		assertEquals(EnumSet.of(Target.CRATE_POTION), SupplyCheck.missing(herb, Snapshots.settings()));
		assertEquals(EnumSet.of(Target.BAG_MIX), SupplyCheck.missing(both, Snapshots.settings()));
	}

	/** With enough doses a leftover potion and herb are not pushed. */
	@Test
	public void noMixWhenStocked()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.unfinishedPotions(1)
				.herbs(1)
				.build();
		assertTrue(SupplyCheck.missing(s, Snapshots.settings()).isEmpty());
	}

	private static int potions(int doses, int wanted)
	{
		return SupplyCheck.potionsToMake(Snapshots.active()
				.toBuilder()
				.doses(doses)
				.build(), Snapshots.settings()
				.toBuilder()
				.dosesWanted(wanted)
				.build());
	}
}
