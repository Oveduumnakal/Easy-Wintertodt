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

import org.junit.Test;

import net.runelite.api.coords.WorldPoint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** When the time to relight a brazier is counted down. */
public class RelightWindowTest
{
	private static final WorldPoint MINE = new WorldPoint(1620, 3997, 0);
	private static final WorldPoint OTHER = new WorldPoint(1638, 3997, 0);

	private final RelightWindow window = new RelightWindow();
	private int tick = 10;
	private int distance = 2;

	private void tick(RoundPhase phase, BrazierState state, WorldPoint point)
	{
		tick++;
		window.update(RoundSnapshot.builder()
				.tick(tick)
				.phase(phase)
				.myBrazier(state)
				.brazierDistance(distance)
				.build(), point, tick * 600L);
	}

	private void tick(BrazierState state)
	{
		tick(RoundPhase.ACTIVE, state, MINE);
	}

	private long left()
	{
		return window.left(tick * 600L);
	}

	@Test
	public void countsFromTheMomentItGoesOut()
	{
		tick(BrazierState.LIT);
		assertEquals(0, left());
		tick(BrazierState.UNLIT);
		assertEquals(2400, left());
		assertEquals(2150, window.left(tick * 600L + 250));
		tick(BrazierState.UNLIT);
		assertEquals(1800, left());
		tick(BrazierState.LIT);
		assertEquals(0, left());
	}

	/** Once the time is up it does not start over while the brazier stays out. */
	@Test
	public void countsOnceForEachTimeItGoesOut()
	{
		tick(BrazierState.LIT);
		for (int i = 0; i < 6; i++)
			tick(BrazierState.UNLIT);

		assertEquals(0, left());
		tick(BrazierState.LIT);
		tick(BrazierState.UNLIT);
		assertEquals(2400, left());
	}

	/** A repaired brazier is out too, and may be missing for a tick in between. */
	@Test
	public void countsAfterARepair()
	{
		tick(BrazierState.BROKEN);
		tick(BrazierState.UNKNOWN);
		tick(BrazierState.UNLIT);
		assertEquals(2400, left());
	}

	/** Nobody knows how long a brazier has been out when it was not seen going out. */
	@Test
	public void needsToSeeItGoOut()
	{
		tick(BrazierState.UNLIT);
		assertEquals(0, left());

		tick(BrazierState.LIT);
		tick(RoundPhase.ACTIVE, BrazierState.UNLIT, OTHER);
		assertEquals(0, left());
	}

	/**
	 * Running a tile takes half a tick and the click takes a tick, so 6 tiles is the farthest that leaves time to start
	 * lighting within the 4 ticks.
	 */
	@Test
	public void sixTilesIsInReachAndSevenIsNot()
	{
		distance = 6;
		tick(BrazierState.LIT);
		tick(BrazierState.UNLIT);
		assertFalse(window.isOutOfReach());

		distance = 7;
		tick(BrazierState.LIT);
		tick(BrazierState.UNLIT);
		assertTrue(window.isOutOfReach());

		distance = -1;
		tick(BrazierState.LIT);
		tick(BrazierState.UNLIT);
		assertTrue(window.isOutOfReach());
	}

	/** The chopping tile is 8 tiles off: from there it has never paid, at any tick of the outage. */
	@Test
	public void theRootsAreOutOfReachUntilNobodyElseHasLitIt()
	{
		distance = 8;
		tick(BrazierState.LIT);
		for (int i = 0; i <= RelightWindow.TICKS; i++)
		{
			tick(BrazierState.UNLIT);
			assertTrue("tick " + i, window.isOutOfReach());
		}

		tick(BrazierState.UNLIT);
		assertFalse(window.isOutOfReach());
	}

	@Test
	public void onceInReachItStaysSoUntilTheBrazierBurnsOrBreaks()
	{
		for (BrazierState up : new BrazierState[] {BrazierState.LIT, BrazierState.BROKEN})
		{
			distance = 2;
			tick(up);
			tick(BrazierState.UNLIT);
			distance = 30;
			for (int i = 0; i < 8; i++)
			{
				tick(BrazierState.UNLIT);
				assertFalse(window.isOutOfReach());
			}

			tick(up);
			tick(BrazierState.UNLIT);
			assertTrue(window.isOutOfReach());
		}
	}

	/** Seen only once it is out, as after joining late: nobody is lighting it once that has lasted over 4 ticks. */
	@Test
	public void aBrazierFirstSeenOutCountsFromThere()
	{
		distance = 30;
		for (int i = 0; i < 5; i++)
		{
			tick(BrazierState.UNLIT);
			assertTrue("tick " + i, window.isOutOfReach());
			assertEquals(0, left());
		}

		tick(BrazierState.UNLIT);
		assertFalse(window.isOutOfReach());
	}

	/** It may have burned while it could not be seen; a tick or two unseen is only the object being replaced. */
	@Test
	public void comingBackIntoViewStartsTheCountOver()
	{
		distance = 30;
		for (int i = 0; i < 6; i++)
			tick(BrazierState.UNLIT);

		tick(RoundPhase.ACTIVE, BrazierState.UNKNOWN, null);
		tick(BrazierState.UNLIT);
		assertFalse(window.isOutOfReach());

		for (int i = 0; i < 3; i++)
			tick(RoundPhase.ACTIVE, BrazierState.UNKNOWN, null);

		tick(BrazierState.UNLIT);
		assertTrue(window.isOutOfReach());
	}

	@Test
	public void anUnreadableTickForgetsNothing()
	{
		tick(BrazierState.LIT);
		tick(BrazierState.UNLIT);
		tick(RoundPhase.UNKNOWN, BrazierState.UNLIT, MINE);
		assertEquals(1800, left());
		assertFalse(window.isOutOfReach());
	}

	@Test
	public void onlyDuringARound()
	{
		tick(BrazierState.LIT);
		tick(RoundPhase.WAITING, BrazierState.UNLIT, MINE);
		assertEquals(0, left());
		tick(BrazierState.UNLIT);
		assertEquals(0, left());
		distance = 30;
		tick(RoundPhase.WAITING, BrazierState.UNLIT, MINE);
		assertFalse(window.isOutOfReach());
	}
}
