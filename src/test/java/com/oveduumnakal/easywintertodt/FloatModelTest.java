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

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Collections;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The small cards that hover in the scene. */
public class FloatModelTest
{
	private static PanelModel card(String number)
	{
		return PanelModel.builder()
				.title("Chop")
				.number(number)
				.tone(Tone.ACTION)
				.icon(PanelIcon.ROOT)
				.solid(0.25)
				.faint(0.5)
				.build();
	}

	@Test
	public void saysTheSameAsTheMainCard()
	{
		FloatModel model = FloatModel.of(card("12 left"), FaceFixtures.advice(Step.CHOP));
		assertEquals("Chop", model.getTitle());
		assertEquals("12 left", model.getNumber());
		assertEquals(0.5, model.getFaint(), 0);
		assertTrue(model.isRing());
	}

	@Test
	public void onlyStepsWithACountHaveOne()
	{
		assertNull(FloatModel.of(card(""), FaceFixtures.advice(Step.CHOP)));
		assertNull(FloatModel.of(card("+75"), FaceFixtures.advice(Step.HEAL)));
		assertNull(FloatModel.of(card("28%"), FaceFixtures.advice(Step.DRINK)));
	}

	@Test
	public void hoversOverWhatTheStepNeeds()
	{
		assertEquals(Target.ROOTS, FloatModel.anchor(Step.BURN));
		assertEquals(Target.MY_BRAZIER, FloatModel.anchor(Step.FLETCH));
		assertEquals(Target.MY_BRAZIER, FloatModel.anchor(Step.FINISH));
		assertEquals(Target.LIT_BRAZIER, FloatModel.anchor(Step.MOVE_BRAZIER));
	}

	@Test
	public void theTimeToRelightIsCountedInTenths()
	{
		assertEquals("2.4s", FloatModel.relight(2400).getNumber());
		assertEquals("Relight +25", FloatModel.relight(2400).getTitle());
		assertEquals(0.5, FloatModel.relight(1200).getSolid(), 0);
		assertEquals("0.1s", FloatModel.relight(1).getNumber());
		assertNull(FloatModel.relight(0));
	}

	/** Also while chopping, but not when warmth comes first or it cannot be lit. */
	@Test
	public void relightingIsCountedWhileThePlayerCanStillGo()
	{
		RoundSnapshot out = Snapshots.active()
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.tinderbox(true)
				.build();
		assertTrue(counted(out, Step.RELIGHT));
		assertTrue(counted(out, Step.CHOP));
		assertTrue(counted(out, Step.BURN));
		assertFalse(counted(out, Step.DRINK));
		assertFalse(counted(out, Step.HEAL));
		assertFalse(counted(out.toBuilder()
				.activity(Activity.LIGHTING)
				.build(), Step.RELIGHT));
		assertFalse(counted(out.toBuilder()
				.myPyromancerDown(true)
				.build(), Step.CHOP));
		assertFalse(counted(out.toBuilder()
				.tinderbox(false)
				.build(), Step.CHOP));
		assertFalse(counted(out.toBuilder()
				.relightOutOfReach(true)
				.build(), Step.CHOP));
	}

	private static boolean counted(RoundSnapshot s, Step step)
	{
		return FloatModel.isRelightCounted(s, Snapshots.settings(), FaceFixtures.advice(step));
	}

	/** Drinking takes the place of the card for the bag, where the player is looking; not between rounds. */
	@Test
	public void drinkingHoversWhereThePlayerWorks()
	{
		Advice drink = FaceFixtures.advice(Step.DRINK);
		assertNull(FloatModel.anchor(drink));
		assertEquals(Target.ROOTS, FloatModel.anchor(drink.toBuilder()
				.bagStep(Step.CHOP)
				.build()));
		assertEquals("22%", FloatModel.of(card("22%"), drink.toBuilder()
				.bagStep(Step.FEED)
				.build()).getNumber());
	}

	@Test
	public void theLastSecondsBeforeARoundAreCounted()
	{
		assertNull(FloatModel.start(-1));
		assertNull(FloatModel.start(0));
		assertNull(FloatModel.start(5001));
		assertEquals("5", FloatModel.start(5000).getNumber());
		assertEquals(1, FloatModel.start(5000).getSolid(), 0);
		assertEquals("5", FloatModel.start(4500).getNumber());
		assertEquals(0.9, FloatModel.start(4500).getSolid(), 1e-9);
		assertEquals("1", FloatModel.start(1).getNumber());
	}

	@Test
	public void rewardsOwed()
	{
		assertEquals("Reward", FloatModel.rewards(1).getTitle());
		assertEquals("8000", FloatModel.rewards(8000).getNumber());
		assertTrue(FloatOverlay.cartHeight(50) > FloatOverlay.cartHeight(49));
	}

	/** Even with the longest texts, the card stays above its tip and in the middle of it. */
	@Test
	public void tailPointsAtTheSpot()
	{
		PanelPainter painter = FaceFixtures.painter(Collections.emptyMap());
		FloatModel wide = FloatModel.of(card("WWWWWWWWWWWWWWWWWWWW"), FaceFixtures.advice(Step.FEED));
		BufferedImage image = new BufferedImage(400, 200, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		painter.paintFloat(g, wide, 200, 150, 1.4, 0);
		g.dispose();

		int left = 400;
		int right = 0;
		int bottom = 0;
		for (int y = 0; y < 200; y++)
		{
			for (int x = 0; x < 400; x++)
			{
				if (image.getRGB(x, y) != 0)
				{
					left = Math.min(left, x);
					right = Math.max(right, x);
					bottom = Math.max(bottom, y);
				}
			}
		}

		assertEquals(200, (left + right) / 2.0, 1.5);
		assertEquals(150, bottom, 1.5);
		assertTrue(right - left < 230);
	}

	@Test
	public void sizeFollowsTheZoomWithinLimits()
	{
		assertEquals(1, FloatOverlay.scale(512), 1e-9);
		assertEquals(0.85, FloatOverlay.scale(10), 1e-9);
		assertEquals(1.4, FloatOverlay.scale(5000), 1e-9);
	}

	@Test
	public void aBrazierOutOfActionSaysWhatToDo()
	{
		for (Step step : new Step[] {Step.LIGHT, Step.RELIGHT, Step.REPAIR})
		{
			assertEquals(Target.MY_BRAZIER, FloatModel.anchor(step));
			assertEquals("+25", FloatModel.of(card("+25"), FaceFixtures.advice(step)).getNumber());
		}

		int lit = FloatOverlay.brazierHeight(WintertodtIds.BRAZIER_LIT);
		assertTrue(lit > FloatOverlay.brazierHeight(WintertodtIds.BRAZIER_BROKEN));
		assertTrue(lit > FloatOverlay.brazierHeight(WintertodtIds.BRAZIER_UNLIT));
	}

	@Test
	public void theStoppedFlashIsTakenFromTheMainCard()
	{
		PanelModel stopped = card("12 left").toBuilder()
			.flashing(true)
			.build();
		assertTrue(FloatModel.of(stopped, FaceFixtures.advice(Step.FEED)).isFlashing());
		assertFalse(FloatModel.of(card("12 left"), FaceFixtures.advice(Step.FEED)).isFlashing());
	}
}
