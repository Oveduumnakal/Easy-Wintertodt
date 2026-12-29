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
package com.oveduumnakal.wintertodtmass;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The fletch count formula. */
public class FletchPlanTest
{
	/** Every row of the plan's fletch table. */
	@Test
	public void planTable()
	{
		assertEquals(15, FletchPlan.needed(25, 25, 0));
		assertEquals(14, FletchPlan.needed(50, 25, 0));
		assertEquals(17, FletchPlan.needed(0, 25, 0));
		assertEquals(17, FletchPlan.needed(25, 22, 0));
		assertEquals(19, FletchPlan.needed(25, 19, 0));
	}

	/** Nineteen roots are the smallest load that reaches the goal in one trip. */
	@Test
	public void smallestOneTripLoad()
	{
		assertEquals(20, FletchPlan.needed(25, 18, 0));
		assertEquals(18, FletchPlan.toFletch(25, 18, 0));
		assertEquals(19, FletchPlan.toFletch(25, 19, 0));
	}

	/** At or past the goal nothing is fletched. */
	@Test
	public void alreadyThere()
	{
		assertEquals(0, FletchPlan.needed(500, 25, 0));
		assertEquals(0, FletchPlan.needed(612, 0, 0));
		assertEquals(0, FletchPlan.needed(250, 25, 0));
	}

	/** More can be needed than is held. */
	@Test
	public void moreNeededThanHeld()
	{
		assertEquals(30, FletchPlan.needed(0, 5, 0));
		assertEquals(5, FletchPlan.toFletch(0, 5, 0));
		assertEquals(0, FletchPlan.toFletch(0, 0, 3));
	}

	/** Kindling already made counts at its full value. */
	@Test
	public void kindlingInTheBag()
	{
		assertEquals(5, FletchPlan.needed(25, 15, 10));
		assertEquals(0, FletchPlan.needed(25, 10, 15));
	}

	/** Feeding moves points from the bag to the score and leaves the answer alone. */
	@Test
	public void unchangedWhileFeeding()
	{
		assertEquals(5, FletchPlan.needed(25, 15, 10));
		assertEquals(5, FletchPlan.needed(50, 15, 9));
		assertEquals(5, FletchPlan.needed(275, 15, 0));
		assertEquals(5, FletchPlan.needed(285, 14, 0));
	}

	/** The last fletch leaves exactly the goal between score and bag. */
	@Test
	public void lastFletchLandsOnTheGoal()
	{
		assertEquals(1, FletchPlan.needed(35, 15, 12));
		assertEquals(0, FletchPlan.needed(35, 14, 13));
		assertEquals(500, 35 + FletchPlan.bagPoints(14, 13));
	}

	/** Unknown points never count as zero. */
	@Test
	public void unknownPoints()
	{
		assertEquals(0, FletchPlan.needed(-1, 25, 0));
		assertEquals(0, FletchPlan.toFletch(-1, 25, 0));
	}
}
