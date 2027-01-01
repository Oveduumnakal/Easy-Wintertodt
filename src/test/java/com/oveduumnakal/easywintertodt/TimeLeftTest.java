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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.TreeMap;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** That the time left in a round runs down evenly while its estimate jumps about. */
public class TimeLeftTest
{
	private static final String[] ROUNDS = {"first-round", "leftover-root", "late-join", "wrong-brazier", "cold-hits"};
	private static final int TICK_MILLIS = 600;
	private static final int FRAME_MILLIS = 20;

	private final TimeLeft timeLeft = new TimeLeft();

	/** The energy on each tick a real round's log has a line for. */
	private static TreeMap<Integer, Integer> energy(String round) throws IOException
	{
		TreeMap<Integer, Integer> energy = new TreeMap<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
				TimeLeftTest.class.getResourceAsStream("/rounds/" + round + ".csv"), StandardCharsets.UTF_8)))
		{
			in.readLine();
			for (String line = in.readLine(); line != null; line = in.readLine())
			{
				String[] fields = line.split(",");
				energy.put(Integer.parseInt(fields[0]), fields[1].equals("ACTIVE") ? Integer.parseInt(fields[8]) : -1);
			}
		}

		return energy;
	}

	/** In real rounds, whose estimate jumps about, every second is shown in turn and never comes back. */
	@Test
	public void noSecondIsSkippedInRealRounds() throws IOException
	{
		int counted = 0;
		for (String round : ROUNDS)
		{
			TreeMap<Integer, Integer> energy = energy(round);
			RoundForecast forecast = new RoundForecast();
			int last = -1;
			for (int tick = energy.firstKey(); tick <= energy.lastKey(); tick++)
			{
				forecast.sample(tick, energy.floorEntry(tick)
						.getValue(), 3);
				long now = (long) tick * TICK_MILLIS;
				timeLeft.update(forecast.isMeasured() ? forecast.secondsLeft() : -1, now);
				for (int frame = 0; frame < TICK_MILLIS; frame += FRAME_MILLIS)
				{
					int shown = timeLeft.seconds(now + frame);
					String step = round + " tick " + tick + ": " + last + " then " + shown;
					assertTrue(step, last < 0 || shown < 0 || shown == last || shown == last - 1);
					counted += last >= 0 && shown == last - 1 ? 1 : 0;
					last = shown;
				}
			}
		}

		assertTrue("seconds counted: " + counted, counted > 300);
	}

	/** A clock that ran out early starts again when the estimate says there is still time. */
	@Test
	public void theClockLeavesZero()
	{
		timeLeft.update(5, 0);
		timeLeft.update(30, 10_000);
		assertEquals(30, timeLeft.seconds(10_000));
		assertEquals(29, timeLeft.seconds(11_000));
	}

	/** A few seconds of estimate at the very end do not make the clock jump up and run out again. */
	@Test
	public void theClockStaysAtZeroForAFewSeconds()
	{
		timeLeft.update(5, 0);
		for (int tick = 10; tick < 40; tick++)
		{
			timeLeft.update(1 + tick % 9, (long) tick * TICK_MILLIS);
			assertEquals("tick " + tick, 0, timeLeft.seconds((long) tick * TICK_MILLIS));
		}

		timeLeft.update(10, 40L * TICK_MILLIS);
		assertEquals(10, timeLeft.seconds(40L * TICK_MILLIS));
	}

	/** A wrong clock comes back to a steady estimate. */
	@Test
	public void theClockCatchesUp()
	{
		timeLeft.update(120, 0);
		for (int now = TICK_MILLIS; now <= 60_000; now += TICK_MILLIS)
			timeLeft.update(100 - now / 1000, now);

		assertEquals(40, timeLeft.seconds(60_000), 2);
	}

	@Test
	public void bigDifferenceJumps()
	{
		timeLeft.update(120, 0);
		timeLeft.update(60, TICK_MILLIS);
		assertEquals(60, timeLeft.seconds(TICK_MILLIS));
	}

	@Test
	public void notCounting()
	{
		assertEquals(-1, timeLeft.seconds(0));
		timeLeft.update(10, 0);
		assertEquals(10, timeLeft.seconds(0));
		assertEquals(0, timeLeft.seconds(60_000));
		timeLeft.update(-1, 60_000);
		assertEquals(-1, timeLeft.seconds(60_000));
	}
}
