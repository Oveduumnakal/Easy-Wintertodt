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

import java.util.Random;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Whole rounds played by obeying the advice. */
public class RoundSimulationTest
{
	/** Every bag size, either knife, lit by the player or by someone else: the goal is reached. */
	@Test
	public void calmRoundsReachTheGoal()
	{
		for (int slots = 12; slots <= 27; slots++)
		{
			for (int variant = 0; variant < 8; variant++)
			{
				RoundSimulation round = new RoundSimulation(1);
				round.slots = slots;
				round.fletchingKnife = (variant & 1) != 0;
				round.brazier = (variant & 2) != 0 ? BrazierState.LIT : BrazierState.UNLIT;
				round.mayKindleFirst = (variant & 4) != 0;
				round.play();
				String name = "slots " + slots + " variant " + variant;
				assertTrue(name + " scored " + round.points, round.points >= 500);
				assertFalse(name, round.everXpOnly);
				assertEquals(name, 0, round.fuel());
			}
		}
	}

	/** A first load of 19 roots or more is fletched exactly as often as the formula says, and no more. */
	@Test
	public void oneTripFletchCount()
	{
		for (int slots = 19; slots <= 27; slots++)
		{
			RoundSimulation lit = new RoundSimulation(1);
			lit.slots = slots;
			lit.play();
			assertEquals("slots " + slots, FletchPlan.needed(25, slots, 0), lit.fletches);

			RoundSimulation other = new RoundSimulation(1);
			other.slots = slots;
			other.brazier = BrazierState.LIT;
			other.play();
			if (slots >= 20)
				assertEquals("slots " + slots, FletchPlan.needed(0, slots, 0), other.fletches);
		}
	}

	/**
	 * Short and long rounds, joined at any time: nothing is left in the bag when the energy runs out. A round that is
	 * both faster than the assumed speed and over before it can be measured is left out, since no estimate of it
	 * exists.
	 */
	@Test
	public void nothingLeftInTheBag()
	{
		for (int speed = 2; speed <= 8; speed++)
		{
			for (int energy = 20; energy <= 100; energy += 5)
			{
				if (speed < 4 && energy * speed < 150)
					continue;

				for (int slots : new int[] {17, 25})
				{
					RoundSimulation round = new RoundSimulation(1);
					round.ticksPerPercent = speed;
					round.energyStart = energy;
					round.slots = slots;
					round.brazier = BrazierState.LIT;
					round.play();
					assertEquals("speed " + speed + " energy " + energy + " slots " + slots, 0, round.fuel());
				}
			}
		}
	}

	/** An estimate that jumps a few seconds each tick never makes the card flicker, at any round speed. */
	@Test
	public void jitteringEstimate()
	{
		for (int seed = 0; seed < 600; seed++)
		{
			RoundSimulation round = new RoundSimulation(seed);
			round.jitter = true;
			round.slots = 12 + seed % 16;
			round.ticksPerPercent = 4 + seed % 4;
			round.energyStart = 40 + seed % 61;
			round.fletchingKnife = seed % 2 == 0;
			round.brazier = seed % 3 == 0 ? BrazierState.LIT : BrazierState.UNLIT;
			try
			{
				round.play();
			}
			catch (AssertionError e)
			{
				throw new AssertionError("seed " + seed + ": " + e.getMessage(), e);
			}
		}
	}

	/** A short round that cannot reach the goal is all XP only, with no fletching once that is known. */
	@Test
	public void lateJoinNeverFletches()
	{
		for (int energy = 5; energy <= 30; energy += 5)
		{
			RoundSimulation round = new RoundSimulation(1);
			round.energyStart = energy;
			round.ticksPerPercent = 3;
			round.doses = 0;
			round.brazier = BrazierState.LIT;
			round.play();
			assertTrue(round.everXpOnly);
			assertEquals(0, round.fletches);
		}
	}

	/** Thousands of troubled rounds: no promise breaks and nothing throws. */
	@Test
	public void troubledRounds()
	{
		Random random = new Random(7);
		for (int seed = 0; seed < 3000; seed++)
		{
			RoundSimulation round = new RoundSimulation(seed);
			round.chaos = true;
			round.slots = 8 + random.nextInt(20);
			round.junk = random.nextInt(4) == 0 ? random.nextInt(round.slots + 1) : 0;
			round.doses = random.nextInt(5);
			round.warmth = 30 + random.nextInt(71);
			round.energyStart = 10 + random.nextInt(91);
			round.ticksPerPercent = 2 + random.nextInt(6);
			round.axe = random.nextInt(8) != 0;
			round.knife = random.nextInt(8) != 0;
			round.hammer = random.nextInt(4) != 0;
			round.tinderbox = random.nextInt(8) != 0;
			round.fletchingKnife = random.nextBoolean();
			round.mayKindleFirst = random.nextBoolean();
			round.brazier = random.nextBoolean() ? BrazierState.LIT : BrazierState.UNLIT;
			try
			{
				round.play();
			}
			catch (AssertionError e)
			{
				throw new AssertionError("seed " + seed + ": " + e.getMessage(), e);
			}
		}
	}

	/** A full-length round with braziers breaking and cold hits still reaches the goal. */
	@Test
	public void troubledFullRoundsReachTheGoal()
	{
		for (int seed = 0; seed < 500; seed++)
		{
			RoundSimulation round = new RoundSimulation(seed);
			round.chaos = true;
			round.slots = 20 + seed % 8;
			round.ticksPerPercent = 5;
			round.play();
			assertTrue("seed " + seed + " scored " + round.points, round.points >= 500);
		}
	}
}
