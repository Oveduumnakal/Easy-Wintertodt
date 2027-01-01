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

/** The automatic low-warmth level. */
public class WarmthLevelTest
{
	/** Firemaking 81 with one warm item is about 45 to 52 percent. */
	@Test
	public void midLevel()
	{
		assertEquals(45, WarmthLevel.automatic(81, 1, 4));
		assertEquals(45, WarmthLevel.automatic(81, 1, 3));
		assertEquals(47, WarmthLevel.automatic(81, 1, 2));
		assertEquals(52, WarmthLevel.automatic(81, 1, 0));
	}

	/** Firemaking 50 with nothing warm is capped. */
	@Test
	public void capped()
	{
		assertEquals(70, WarmthLevel.automatic(50, 0, 4));
		assertEquals(70, WarmthLevel.automatic(50, 0, 0));
	}

	/** Four warm items are the most that count. */
	@Test
	public void fourWarmItems()
	{
		assertEquals(25, WarmthLevel.automatic(99, 4, 4));
		assertEquals(25, WarmthLevel.automatic(99, 9, 4));
	}

	/** A number above zero overrides the automatic level. */
	@Test
	public void manual()
	{
		assertEquals(33, WarmthLevel.effective(33, 81, 1, 4));
		assertEquals(90, WarmthLevel.effective(90, 81, 1, 4));
		assertEquals(45, WarmthLevel.effective(0, 81, 1, 4));
	}

	/** At the level itself, a snowfall and a standard hit in a row always leave some warmth. */
	@Test
	public void bothHitsAreSurvived()
	{
		assertEquals(30, WarmthLevel.automatic(82, 4, 4));
		for (int level = 1; level <= 99; level++)
		{
			for (int warm = 0; warm <= 4; warm++)
			{
				for (int lit = 0; lit <= 4; lit++)
				{
					int hits = 3 * ((10 - warm) * 1000 / level)
							+ (16 - warm - Math.min(6, 2 * lit)) * 1000 / level;
					int automatic = WarmthLevel.automatic(level, warm, lit);
					assertTrue(automatic == WarmthLevel.MAX || automatic * 10 > hits);
				}
			}
		}
	}

	/** Unknown inputs take the careful side. */
	@Test
	public void unknowns()
	{
		assertEquals(WarmthLevel.MAX, WarmthLevel.automatic(-1, 1, 4));
		assertEquals(WarmthLevel.MAX, WarmthLevel.automatic(0, 1, 4));
		assertEquals(WarmthLevel.automatic(81, 0, 0), WarmthLevel.automatic(81, -1, -1));
	}

	/** At Firemaking 82 with four warm items and every brazier lit a standard hit takes 7.3 percent. */
	@Test
	public void survivingTheStandardHits()
	{
		assertTrue(WarmthLevel.survives(15, 11, 82, 4, 4));
		assertFalse(WarmthLevel.survives(14, 11, 82, 4, 4));
		assertFalse(WarmthLevel.survives(15, 12, 82, 4, 4));
		assertFalse(WarmthLevel.survives(-1, 1, 82, 4, 4));
		assertFalse(WarmthLevel.survives(90, 1, 0, 4, 4));
	}
}
