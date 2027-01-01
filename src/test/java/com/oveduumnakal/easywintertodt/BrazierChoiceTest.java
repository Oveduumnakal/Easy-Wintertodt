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

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import net.runelite.api.coords.WorldPoint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** Which brazier counts as the player's. */
public class BrazierChoiceTest
{
	private static final WorldPoint WEST = new WorldPoint(1620, 3997, 0);
	private static final WorldPoint EAST = new WorldPoint(1640, 3997, 0);
	private static final WorldPoint BY_WEST = new WorldPoint(1622, 3997, 0);
	private static final WorldPoint BY_EAST = new WorldPoint(1638, 3997, 0);
	private static final List<WorldPoint> BOTH = Arrays.asList(WEST, EAST);

	private final BrazierChoice choice = new BrazierChoice();

	@Test
	public void followsTheNearestBeforeTheFirstRound()
	{
		choice.update(BY_WEST, BOTH, Activity.MOVING, false, false);
		assertEquals(WEST, choice.point());

		choice.update(BY_EAST, BOTH, Activity.MOVING, false, false);
		assertEquals(EAST, choice.point());
	}

	@Test
	public void isLockedWhenTheRoundStarts()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, true, false);
		choice.update(BY_EAST, BOTH, Activity.CHOPPING, false, false);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void feedingAnotherChangesIt()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, true, false);
		choice.update(BY_EAST, BOTH, Activity.FEEDING, false, false);

		assertEquals(EAST, choice.point());
	}

	@Test
	public void workingFarFromABrazierChangesNothing()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, true, false);
		choice.update(new WorldPoint(1632, 3997, 0), BOTH, Activity.FEEDING, false, false);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void lastRoundsBrazierIsKeptWhileAwayFromAnother()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.IDLE, false, false);
		choice.update(new WorldPoint(1629, 3990, 0), BOTH, Activity.IDLE, true, false);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void aStartBesideAnotherBrazierSwitches()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.IDLE, true, false);

		assertEquals(EAST, choice.point());
	}

	@Test
	public void stoppingBesideAnotherBetweenRoundsSwitches()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.IDLE, false, true);

		assertEquals(EAST, choice.point());
	}

	@Test
	public void walkingPastAnotherBetweenRoundsChangesNothing()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.MOVING, false, true);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void leavingForTheCratesBetweenRoundsKeepsIt()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, false, true);
		choice.update(new WorldPoint(1632, 3985, 0), BOTH, Activity.IDLE, false, true);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void stoppingBesideAnotherDuringARoundChangesNothing()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.IDLE, false, false);

		assertEquals(WEST, choice.point());
	}

	@Test
	public void choppingInAnotherCornerSwitches()
	{
		choice.update(BY_WEST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_EAST, BOTH, Activity.CHOPPING, false, false);
		choice.update(BY_EAST, BOTH, Activity.CHOPPING, false, false);
		assertEquals(WEST, choice.point());

		choice.update(BY_EAST, BOTH, Activity.CHOPPING, false, false);
		assertEquals(EAST, choice.point());
	}

	@Test
	public void aStartAwayFromAnyBrazierWaitsForTheFirstUse()
	{
		choice.update(new WorldPoint(1629, 3990, 0), BOTH, Activity.MIXING, true, false);
		assertEquals(WEST, choice.point());

		choice.update(BY_EAST, BOTH, Activity.FLETCHING, false, false);
		assertEquals(EAST, choice.point());

		choice.update(BY_EAST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_WEST, BOTH, Activity.CHOPPING, false, false);
		assertEquals(EAST, choice.point());
	}

	@Test
	public void braziersThatLoadLateAreFollowedUntilTheFirstUse()
	{
		choice.update(BY_WEST, Collections.emptyList(), Activity.IDLE, true, false);
		assertNull(choice.point());

		choice.update(BY_WEST, BOTH, Activity.IDLE, false, false);
		choice.update(BY_EAST, BOTH, Activity.IDLE, false, false);
		assertEquals(EAST, choice.point());
	}

	@Test
	public void resetForgetsIt()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, true, false);
		choice.reset();

		assertNull(choice.point());
	}

	@Test
	public void afterJoiningLateItFollowsUntilABrazierIsUsed()
	{
		choice.update(BY_WEST, BOTH, Activity.IDLE, false, false);
		choice.update(BY_EAST, BOTH, Activity.CHOPPING, false, false);
		assertEquals(EAST, choice.point());

		choice.update(BY_EAST, BOTH, Activity.FEEDING, false, false);
		choice.update(BY_WEST, BOTH, Activity.MOVING, false, false);
		assertEquals(EAST, choice.point());
	}
}
