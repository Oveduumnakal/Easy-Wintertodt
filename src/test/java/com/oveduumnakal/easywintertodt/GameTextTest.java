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

/** Reading the display's labels. */
public class GameTextTest
{
	@Test
	public void pointsFollowTheLabel()
	{
		assertEquals(1120, GameText.points("<col=ff0000>Points<br>1,120</col>"));
		assertEquals(0, GameText.points("Points<br>0"));
		assertEquals(525, GameText.points("Points: 525"));
	}

	@Test
	public void unreadablePointsAreNotZero()
	{
		assertEquals(-1, GameText.points(null));
		assertEquals(-1, GameText.points(""));
		assertEquals(-1, GameText.points("Points"));
		assertEquals(-1, GameText.points("Points<br>120 / 500"));
		assertEquals(-1, GameText.points("99999999999"));
	}

	@Test
	public void energyIsThePercentage()
	{
		assertEquals(70, GameText.percent("<col=00ff00>Wintertodt's Energy: 70%</col>"));
		assertEquals(0, GameText.percent("Wintertodt's Energy: 0%"));
		assertEquals(100, GameText.percent("100%"));
	}

	@Test
	public void countdownIsNotEnergy()
	{
		assertEquals(-1, GameText.percent("The Wintertodt returns in: 0:45"));
		assertEquals(-1, GameText.percent(null));
		assertEquals(-1, GameText.percent("250%"));
	}
}
