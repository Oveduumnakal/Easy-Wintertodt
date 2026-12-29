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
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Checks the shared data types behave as the other classes expect. */
public class SharedTypesTest
{
	@Test
	public void snapshotRoundTripsThroughItsBuilder()
	{
		RoundSnapshot snapshot = RoundSnapshot.builder()
				.tick(12)
				.phase(RoundPhase.ACTIVE)
				.points(-1)
				.roots(7)
				.knife(true)
				.myBrazier(BrazierState.LIT)
				.activity(Activity.FEEDING)
				.secondsLeft(-1)
				.build();

		assertEquals(snapshot, snapshot.toBuilder().build());

		RoundSnapshot changed = snapshot.toBuilder()
				.roots(8)
				.build();

		assertNotEquals(snapshot, changed);
		assertEquals(7, snapshot.getRoots());
		assertEquals(-1, changed.getPoints());
	}

	@Test
	public void adviceSetsCanBeEmpty()
	{
		Advice advice = Advice.builder()
				.step(Step.OUTSIDE)
				.build();

		assertTrue(advice.getTargets().isEmpty());
		assertTrue(advice.getOutlines().isEmpty());
		assertEquals("", advice.getTitle());
		assertEquals("", advice.getNumber());
		assertEquals("", advice.getHint());
		assertEquals(advice, advice.toBuilder().build());
	}
}
