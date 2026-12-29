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

import static org.junit.Assert.assertEquals;

/** Points that arrive a tick after the item has left the bag. */
public class PointsLagTest
{
	private final PointsLag lag = new PointsLag();
	private int tick = 211;

	private RoundSnapshot at(int points, int roots, int kindling, Activity activity)
	{
		return lag.settle(Snapshots.holding(points, roots, kindling)
				.toBuilder()
				.tick(++tick)
				.activity(activity)
				.build());
	}

	private int feeding(int points, int roots, int kindling)
	{
		return at(points, roots, kindling, Activity.FEEDING).getPoints();
	}

	/** Ticks 214 to 221 of the first round played: every other item left the bag a tick before its points. */
	@Test
	public void aRealRoundNeverAsksForAnotherFletch()
	{
		int[][] ticks = {{10, 7, 17}, {35, 7, 16}, {35, 7, 16}, {35, 7, 16}, {35, 7, 15}, {60, 7, 15}, {60, 7, 15},
			{85, 7, 14}};
		StepAdvisor advisor = new StepAdvisor();
		advisor.advise(Snapshots.holding(10, 25, 0), Snapshots.settings());
		for (int[] t : ticks)
		{
			RoundSnapshot settled = at(t[0], t[1], t[2], Activity.FEEDING);
			assertEquals(505, settled.getPoints() + FletchPlan.bagPoints(t[1], t[2]));
			assertEquals(Step.FEED, advisor.advise(settled, Snapshots.settings())
					.getStep());
		}
	}

	/** Points that never come are not made up for longer than a tick. */
	@Test
	public void missingPointsAreDropped()
	{
		assertEquals(100, feeding(100, 5, 0));
		assertEquals(110, feeding(100, 4, 0));
		assertEquals(110, feeding(100, 4, 0));
		assertEquals(100, feeding(100, 4, 0));
	}

	@Test
	public void droppingAndFletchingDoNotCount()
	{
		assertEquals(100, at(100, 5, 0, Activity.IDLE).getPoints());
		assertEquals(100, at(100, 4, 0, Activity.IDLE).getPoints());
		assertEquals(100, at(100, 3, 1, Activity.FLETCHING).getPoints());
	}

	/** A cold hit stopped the feeding on the tick a root left the bag; its points came a tick later. */
	@Test
	public void aHitWhileAnItemLeavesStillCounts()
	{
		assertEquals(100, feeding(100, 5, 0));
		assertEquals(110, at(100, 4, 0, Activity.IDLE).getPoints());
		assertEquals(110, at(110, 4, 0, Activity.IDLE).getPoints());
		assertEquals(110, at(110, 3, 0, Activity.IDLE).getPoints());
	}
}
