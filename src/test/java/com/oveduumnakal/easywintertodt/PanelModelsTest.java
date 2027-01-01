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

/** What the card is told to show. */
public class PanelModelsTest
{
	private static final AdvisorSettings SETTINGS = AdvisorSettings.builder()
		.dosesWanted(4)
		.needHammer(true)
		.brazierCues(true)
		.build();

	private static PanelModel of(RoundSnapshot s, Advice a)
	{
		return PanelModels.of(s, a, SETTINGS, false, null);
	}

	private static RoundSnapshot points(int points)
	{
		return FaceFixtures.active()
			.toBuilder()
			.points(points)
			.roots(5)
			.kindling(2)
			.build();
	}

	@Test
	public void theRingShowsScoredPointsAndWhatTheBagIsWorth()
	{
		PanelModel m = of(points(100), FaceFixtures.advice(Step.FEED));
		assertEquals(0.2, m.getSolid(), 1e-9);
		assertEquals(0.4, m.getFaint(), 1e-9);
		assertEquals("100 / 500", m.getLine());
		assertFalse(m.isSecured());
		assertFalse(m.isLobby());
		assertEquals("", m.getResult());
	}

	@Test
	public void theGoalTurnsTheLineIntoPointsAndRewards()
	{
		PanelModel m = of(points(545), FaceFixtures.advice(Step.BURN));
		assertEquals("545 \u00b7 2 rewards +9%", m.getLine());
		assertTrue(m.isSecured());
	}

	private static void assertRing(int points, double solid, double faint)
	{
		PanelModel m = of(points(points), FaceFixtures.advice(Step.BURN));
		assertEquals(points + " scored", solid, m.getSolid(), 1e-9);
		assertEquals(points + " with the bag", faint, m.getFaint(), 1e-9);
	}

	/** The bag holds 100 points: 5 roots and 2 kindling. */
	@Test
	public void theRingStartsAgainAtEveryReward()
	{
		assertRing(0, 0, 0.2);
		assertRing(450, 0.9, 1);
		assertRing(499, 0.998, 1);
		assertRing(500, 0, 0.2);
		assertRing(775, 0.55, 0.75);
		assertRing(950, 0.9, 1);
		assertRing(1000, 0, 0.2);
		assertRing(1250, 0.5, 0.7);
	}

	/** The ring and the percentage beside it say the same. */
	@Test
	public void theRingAgreesWithTheChanceOfOneMoreReward()
	{
		for (int points = 505; points < 1500; points += 5)
		{
			PanelModel m = of(points(points), FaceFixtures.advice(Step.BURN));
			int percent = (int) Math.round(m.getSolid() * 100);
			assertEquals(points + "", percent == 0 ? "" : "+" + percent + "%",
				m.getShortLine()
					.replaceAll("^[^+]*", ""));
		}
	}

	@Test
	public void aHintReplacesThePoints()
	{
		Advice advice = FaceFixtures.advice(Step.HEAL)
			.toBuilder()
			.hint("460 / 500, 40 short")
			.build();
		assertEquals("460 / 500, 40 short", of(points(460), advice).getLine());
	}

	/** The time left is given only once it is measured. */
	@Test
	public void theTimeLeftIsGivenOnlyOnceMeasured()
	{
		RoundSnapshot s = points(100).toBuilder()
			.secondsLeft(43)
			.forecastMeasured(true)
			.build();
		assertEquals(43, of(s, FaceFixtures.advice(Step.FEED)).getSecondsLeft());
		assertEquals(-1, of(s.toBuilder()
			.forecastMeasured(false)
			.build(), FaceFixtures.advice(Step.FEED)).getSecondsLeft());
	}

	@Test
	public void unknownValuesStayUnknown()
	{
		RoundSnapshot s = points(-1).toBuilder()
			.warmth(-1)
			.energy(-1)
			.build();
		PanelModel m = of(s, FaceFixtures.advice(Step.CHOP));
		assertEquals("\u2013 / 500", m.getLine());
		assertEquals(0, m.getSolid(), 0);
		assertEquals(0, m.getFaint(), 0);
		assertEquals(-1, m.getWarmth());
		assertEquals(-1, m.getEnergy());
		assertFalse(m.isWarmthLow());
	}

	@Test
	public void warmthBelowTheMarkIsLow()
	{
		assertFalse(of(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP)).isWarmthLow());
		PanelModel m = of(FaceFixtures.active()
			.toBuilder()
			.warmth(44)
			.build(), FaceFixtures.advice(Step.DRINK));
		assertTrue(m.isWarmthLow());
		assertEquals(45, m.getWarmthMark());
	}

	@Test
	public void betweenRoundsIsTheLobbyCardWithItsCountdown()
	{
		PanelModel m = PanelModels.of(FaceFixtures.waiting(42), FaceFixtures.advice(Step.PREP), SETTINGS, false,
			"612 points, +22% extra roll");
		assertTrue(m.isLobby());
		assertEquals(42_000, m.getCountdown());
		assertEquals("612 points, +22% extra roll", m.getResult());
		assertEquals(-1, of(FaceFixtures.waiting(0), FaceFixtures.advice(Step.READY)).getCountdown());
		assertEquals(-1, of(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP)).getCountdown());
	}

	/** The tool row holds only the tools the settings call for. */
	@Test
	public void brazierToolsAreShownWithTheCuesOnly()
	{
		PanelModel on = of(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP));
		assertTrue(on.isShowTinderbox());
		assertTrue(on.isShowHammer());

		PanelModel off = PanelModels.of(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP), SETTINGS.toBuilder()
			.brazierCues(false)
			.build(), false, null);
		assertFalse(off.isShowTinderbox());
		assertFalse(off.isShowHammer());
	}

	@Test
	public void aStopFlashesTheEdge()
	{
		assertTrue(PanelModels.of(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP), SETTINGS, true, "")
			.isFlashing());
	}
}
