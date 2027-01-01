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

/** Checks when a round's result is shown and for how long. */
public class ResultTimerTest
{
	private final ResultTimer timer = new ResultTimer();
	private int paid;

	@Test
	public void resultShowsAfterTheRoundAndThenGoesAway()
	{
		assertEquals("", tick(RoundPhase.ACTIVE, 590));
		String expected = RoundResult.line(612);
		assertEquals(expected, tick(RoundPhase.WAITING, 612));
		for (int i = 1; i < ResultTimer.SHOWN_TICKS; i++)
			assertEquals(expected, tick(RoundPhase.WAITING, 0));

		assertEquals("", tick(RoundPhase.WAITING, 0));
	}

	@Test
	public void unreadableTicksDoNotLoseThePoints()
	{
		tick(RoundPhase.ACTIVE, 510);
		tick(RoundPhase.ACTIVE, -1);
		tick(RoundPhase.UNKNOWN, -1);

		assertEquals(RoundResult.line(510), tick(RoundPhase.WAITING, -1));
	}

	@Test
	public void nothingShowsWithoutARoundOrWithoutPoints()
	{
		assertEquals("", tick(RoundPhase.WAITING, 400));
		tick(RoundPhase.ACTIVE, 0);
		assertEquals("", tick(RoundPhase.WAITING, 0));
	}

	@Test
	public void aNewRoundDoesNotKeepTheOldPoints()
	{
		tick(RoundPhase.ACTIVE, 700);
		tick(RoundPhase.WAITING, 700);
		tick(RoundPhase.ACTIVE, 0);
		tick(RoundPhase.ACTIVE, 40);

		assertEquals(RoundResult.line(40), tick(RoundPhase.WAITING, -1));
	}

	/** The chance of another reward goes once the game has told how many there were, which can be a tick later. */
	@Test
	public void whatTheRoundPaidReplacesTheChance()
	{
		tick(RoundPhase.ACTIVE, 890);
		assertEquals("890 points, 2 rewards +78%", tick(RoundPhase.WAITING, 890));
		paid = 3;
		assertEquals("890 points, 3 rewards", tick(RoundPhase.WAITING, 0));
		paid = 1;
		assertEquals("890 points, 1 reward", tick(RoundPhase.WAITING, 0));
	}

	@Test
	public void leavingForgetsTheRound()
	{
		tick(RoundPhase.ACTIVE, 700);
		tick(RoundPhase.OUTSIDE, -1);

		assertEquals("", tick(RoundPhase.WAITING, 700));
	}

	private String tick(RoundPhase phase, int points)
	{
		return timer.update(RoundSnapshot.builder()
				.phase(phase)
				.points(points)
				.build(), paid);
	}
}
