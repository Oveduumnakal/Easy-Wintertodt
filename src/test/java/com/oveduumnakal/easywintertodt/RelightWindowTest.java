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

/** When the time to relight a brazier is counted down. */
public class RelightWindowTest
{
	private static final WorldPoint MINE = new WorldPoint(1620, 3997, 0);
	private static final WorldPoint OTHER = new WorldPoint(1638, 3997, 0);

	private final RelightWindow window = new RelightWindow();
	private int tick = 10;

	private void tick(RoundPhase phase, BrazierState state, WorldPoint point)
	{
		tick++;
		window.update(RoundSnapshot.builder()
				.tick(tick)
				.phase(phase)
				.myBrazier(state)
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

	@Test
	public void onlyDuringARound()
	{
		tick(BrazierState.LIT);
		tick(RoundPhase.WAITING, BrazierState.UNLIT, MINE);
		assertEquals(0, left());
		tick(BrazierState.UNLIT);
		assertEquals(0, left());
	}
}
