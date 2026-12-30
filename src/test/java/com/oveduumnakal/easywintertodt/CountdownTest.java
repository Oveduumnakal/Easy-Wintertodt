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
import static org.junit.Assert.assertTrue;

/** The wait for the next round passes second by second. */
public class CountdownTest
{
	private final Countdown countdown = new Countdown();

	/** A whole wait of 100 ticks, looked at 50 times a second, with ticks that arrive a little early and late. */
	@Test
	public void noSecondIsSkippedOrRepeated()
	{
		int last = 61;
		for (long now = 0; now < 60_000; now += 20)
		{
			if (now % 600 == 0)
			{
				long jitter = now / 600 % 3 * 40;
				countdown.update(100 - (int) (now / 600), now + jitter);
			}

			int seconds = (int) ((countdown.left(now) + 999) / 1000);
			assertTrue(last + " then " + seconds, seconds == last || seconds == last - 1);
			last = seconds;
		}

		countdown.update(0, 60_000);
		assertTrue(countdown.left(60_000) <= 1000);
		assertEquals(0, countdown.left(61_000));
	}

	/** A count that is far off, as after joining another world, is taken over at once. */
	@Test
	public void bigDifferenceJumps()
	{
		countdown.update(100, 0);
		assertEquals(60_000, countdown.left(0));
		countdown.update(20, 600);
		assertEquals(12_000, countdown.left(600));
	}

	@Test
	public void notCounting()
	{
		assertEquals(-1, countdown.left(0));
		countdown.update(100, 0);
		countdown.update(0, 600);
		assertEquals(-1, countdown.left(600));
		countdown.update(100, 0);
		countdown.reset();
		assertEquals(-1, countdown.left(0));
	}
}
