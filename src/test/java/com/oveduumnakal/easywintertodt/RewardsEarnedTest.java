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

/** Checks how many rewards a round is said to have paid, and for how long. */
public class RewardsEarnedTest
{
	private final RewardsEarned rewards = new RewardsEarned();

	@Test
	public void showsWhatTheRoundPaidAndThenGoesAway()
	{
		assertEquals(0, rewards.update(RoundPhase.ACTIVE, 6));
		for (int i = 0; i < ResultTimer.SHOWN_TICKS; i++)
			assertEquals(3, rewards.update(RoundPhase.WAITING, 9));

		assertEquals(0, rewards.update(RoundPhase.WAITING, 9));
	}

	@Test
	public void thePayMayComeATickEarlyOrLate()
	{
		rewards.update(RoundPhase.ACTIVE, 6);
		rewards.update(RoundPhase.ACTIVE, 9);
		assertEquals(3, rewards.update(RoundPhase.WAITING, 9));

		rewards.update(RoundPhase.ACTIVE, 9);
		assertEquals(0, rewards.update(RoundPhase.WAITING, 9));
		assertEquals(2, rewards.update(RoundPhase.WAITING, 11));
	}

	@Test
	public void takingRewardsFromTheCartDoesNotCount()
	{
		rewards.update(RoundPhase.ACTIVE, 9);
		rewards.update(RoundPhase.ACTIVE, 0);
		assertEquals(3, rewards.update(RoundPhase.WAITING, 3));
		assertEquals(3, rewards.update(RoundPhase.WAITING, 0));
	}

	@Test
	public void aRoundWithoutPayShowsNothing()
	{
		rewards.update(RoundPhase.ACTIVE, 6);
		assertEquals(0, rewards.update(RoundPhase.WAITING, 6));
	}

	@Test
	public void nothingShowsWithoutARoundOrAfterLeaving()
	{
		assertEquals(0, rewards.update(RoundPhase.WAITING, 6));
		rewards.update(RoundPhase.ACTIVE, 6);
		rewards.update(RoundPhase.OUTSIDE, 6);
		assertEquals(0, rewards.update(RoundPhase.WAITING, 9));
	}
}
