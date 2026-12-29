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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The time-left estimate and how many roots fit in it. */
public class RoundForecastTest
{
	private final RoundForecast forecast = new RoundForecast();
	private int tick;
	private int energy = 100;

	/** Energy falling one percent every five ticks is three seconds a percent. */
	@Test
	public void steadyFall()
	{
		fall(8, 5);
		assertTrue(forecast.isMeasured());
		assertEquals(energy * 3, forecast.secondsLeft(), 3);
	}

	/** Between two falls the estimate keeps counting down, and never below the next percent. */
	@Test
	public void countsDownBetweenFalls()
	{
		fall(8, 5);
		int before = forecast.secondsLeft();
		forecast.sample(++tick, energy, 4);
		forecast.sample(++tick, energy, 4);
		assertEquals(before - 1, forecast.secondsLeft(), 1);
	}

	/** Without enough ticks or falls the assumed speed is used. */
	@Test
	public void notMeasuredYet()
	{
		fall(2, 20);
		assertFalse(forecast.isMeasured());
		assertEquals(206, forecast.secondsLeft());

		forecast.reset();
		tick = 0;
		energy = 100;
		fall(5, 3);
		assertFalse(forecast.isMeasured());
	}

	/** No fall at all stays unmeasured. */
	@Test
	public void noFall()
	{
		for (int i = 0; i < 100; i++)
			forecast.sample(++tick, 100, 4);

		assertFalse(forecast.isMeasured());
		assertEquals(210, forecast.secondsLeft());
	}

	/** Twenty ticks without a fall drop the measurement. */
	@Test
	public void goesStale()
	{
		fall(8, 5);
		for (int i = 0; i < 19; i++)
			forecast.sample(++tick, energy, 4);

		assertTrue(forecast.isMeasured());
		forecast.sample(++tick, energy, 4);
		assertFalse(forecast.isMeasured());
	}

	/** Rising energy starts the measurement again. */
	@Test
	public void energyRising()
	{
		fall(8, 5);
		forecast.sample(++tick, energy + 3, 4);
		assertFalse(forecast.isMeasured());
		assertEquals((int) Math.round((energy + 3) * 2.1), forecast.secondsLeft());
	}

	/** With every brazier out the measured speed no longer applies. */
	@Test
	public void noLitBraziers()
	{
		fall(8, 5);
		forecast.sample(++tick, energy, 0);
		assertFalse(forecast.isMeasured());
	}

	/** Unknown energy gives an unknown answer and does not disturb the measurement. */
	@Test
	public void unknownEnergy()
	{
		assertEquals(-1, forecast.secondsLeft());
		fall(8, 5);
		forecast.sample(++tick, -1, 4);
		assertEquals(-1, forecast.secondsLeft());
		assertFalse(forecast.isMeasured());
		forecast.sample(++tick, energy, 4);
		assertTrue(forecast.isMeasured());
	}

	/** A reset, or ticks running backwards, forgets the last round. */
	@Test
	public void resetBetweenRounds()
	{
		fall(8, 5);
		forecast.reset();
		assertEquals(-1, forecast.secondsLeft());
		assertFalse(forecast.isMeasured());

		fall(8, 5);
		forecast.sample(1, 100, 4);
		assertFalse(forecast.isMeasured());
		assertEquals(210, forecast.secondsLeft());
	}

	/** An empty round end leaves nothing. */
	@Test
	public void emptyEnergy()
	{
		forecast.sample(1, 0, 4);
		assertEquals(0, forecast.secondsLeft());
	}

	/** How many more roots fit, with and without fletching them. */
	@Test
	public void rootsThatFit()
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.points(500)
				.secondsLeft(60)
				.build();
		assertEquals(15, RoundForecast.rootsThatFit(s, roots -> 0));
		assertEquals(9, RoundForecast.rootsThatFit(s, roots -> roots));
	}

	/** Never more than the free slots, never below zero, and every slot when the time is unknown. */
	@Test
	public void rootsThatFitLimits()
	{
		RoundSnapshot s = Snapshots.holding(500, 20, 0);
		assertEquals(5, RoundForecast.rootsThatFit(s, roots -> 0));
		assertEquals(0, RoundForecast.rootsThatFit(s.toBuilder()
				.secondsLeft(10)
				.build(), roots -> 0));
		assertEquals(5, RoundForecast.rootsThatFit(s.toBuilder()
				.secondsLeft(-1)
				.build(), roots -> 0));
	}

	/** Samples every tick while the energy falls one percent every {@code every} ticks. */
	private void fall(int drops, int every)
	{
		forecast.sample(++tick, energy, 4);
		for (int drop = 0; drop < drops; drop++)
		{
			for (int i = 1; i < every; i++)
				forecast.sample(++tick, energy, 4);

			forecast.sample(++tick, --energy, 4);
		}
	}
}
