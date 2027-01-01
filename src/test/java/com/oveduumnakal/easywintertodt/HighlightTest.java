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

import java.awt.Color;
import java.util.EnumSet;

import org.junit.Test;

import net.runelite.api.gameval.ItemID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The glow, the fade, what is highlighted and which bag items take it. */
public class HighlightTest
{
	private static final Color AMBER = new Color(255, 176, 64);

	@Test
	public void glowNeverDropsUnderFortyPercent()
	{
		for (GlowSpeed speed : GlowSpeed.values())
		{
			for (long millis = 0; millis < 5000; millis += 37)
			{
				double glow = HighlightStyle.glow(millis, speed, millis % 2 == 0);

				assertTrue(glow >= HighlightStyle.FLOOR - 1e-9 && glow <= 1 + 1e-9);
			}
		}

		assertEquals(HighlightStyle.FLOOR, HighlightStyle.glow(0, GlowSpeed.SLOW, false), 1e-9);
		assertEquals(1, HighlightStyle.glow(1200, GlowSpeed.SLOW, false), 1e-9);
	}

	@Test
	public void urgentGlowsFasterAndSolidStaysSolid()
	{
		assertEquals(1200, HighlightStyle.period(GlowSpeed.SLOW, true));
		assertEquals(500, HighlightStyle.period(GlowSpeed.FAST, true));
		assertEquals(0, HighlightStyle.period(GlowSpeed.SOLID, true));
		assertEquals(1, HighlightStyle.glow(123, GlowSpeed.SOLID, true), 0);
	}

	@Test
	public void scaleKeepsTheColourAndHoldsTheAlpha()
	{
		assertEquals(128, HighlightStyle.scale(AMBER, 0.5).getAlpha());
		assertEquals(255, HighlightStyle.scale(AMBER, 3).getAlpha());
		assertEquals(0, HighlightStyle.scale(AMBER, -1).getAlpha());
		assertEquals(176, HighlightStyle.scale(AMBER, 0.5).getGreen());
	}

	@Test
	public void fadeGoesOutAndComesBack()
	{
		Fade fade = new Fade();

		assertEquals(1, fade.update(true, 1000), 0);
		assertEquals(0.5, fade.update(false, 1000 + Fade.MILLIS / 2), 1e-9);
		assertEquals(0, fade.update(false, 5000), 0);
		assertEquals(0.25, fade.update(true, 5000 + Fade.MILLIS / 4), 1e-9);
		assertEquals(1, fade.update(true, 9000), 0);
	}

	@Test
	public void eachStepKnowsItsOwnActivity()
	{
		assertTrue(HighlightState.doing(Step.CHOP, Activity.CHOPPING));
		assertTrue(HighlightState.doing(Step.BURN, Activity.CHOPPING));
		assertTrue(HighlightState.doing(Step.FINISH, Activity.FEEDING));
		assertTrue(HighlightState.doing(Step.RELIGHT, Activity.LIGHTING));
		assertFalse(HighlightState.doing(Step.FEED, Activity.CHOPPING));
		assertFalse(HighlightState.doing(Step.LIGHT, Activity.FEEDING));
		assertFalse(HighlightState.doing(Step.GET, Activity.IDLE));
		assertFalse(HighlightState.doing(Step.CHOP, null));
	}

	@Test
	public void settingsSeparateSuppliesFromTheNextStep()
	{
		Advice advice = Advice.builder()
				.step(Step.PREP)
				.tone(Tone.ACTION)
				.targets(EnumSet.of(Target.CRATE_AXE, Target.MY_BRAZIER))
				.supplies(EnumSet.of(Target.CRATE_AXE))
				.build();
		HighlightState state = new HighlightState();

		state.update(advice, Activity.IDLE, AMBER, HighlightState.DANGER, false, true);
		assertEquals(EnumSet.of(Target.CRATE_AXE), state.targets());

		state.update(advice, Activity.IDLE, AMBER, HighlightState.DANGER, true, false);
		assertEquals(EnumSet.of(Target.MY_BRAZIER), state.targets());
		assertEquals(AMBER, state.color());
	}

	@Test
	public void lowWarmthIsRedAndUrgentAndAHealIsBlue()
	{
		HighlightState state = new HighlightState();
		Advice drink = Advice.builder()
				.step(Step.DRINK)
				.tone(Tone.DANGER)
				.targets(EnumSet.of(Target.BAG_POTION))
				.build();

		state.update(drink, Activity.FEEDING, AMBER, HighlightState.DANGER, true, true);

		assertEquals(HighlightState.DANGER, state.color());
		assertTrue(state.isUrgent());
		assertFalse(state.isBusy());
		assertEquals(HighlightState.HEAL, HighlightState.colorOf(Tone.HEAL, AMBER, Color.PINK));
	}

	@Test
	public void aGlowingTargetIsNotAlsoOutlinedAndOutsideShowsNothing()
	{
		HighlightState state = new HighlightState();
		Advice chop = Advice.builder()
				.step(Step.CHOP)
				.targets(EnumSet.of(Target.ROOTS))
				.outlines(EnumSet.of(Target.MY_BRAZIER, Target.ROOTS))
				.build();

		state.update(chop, Activity.CHOPPING, AMBER, HighlightState.DANGER, true, true);
		assertTrue(state.isBusy());
		assertEquals(EnumSet.of(Target.MY_BRAZIER), state.outlines());

		Advice outside = Advice.builder()
				.step(Step.OUTSIDE)
				.build();
		state.update(outside, Activity.IDLE, AMBER, HighlightState.DANGER, true, true);
		assertTrue(state.targets().isEmpty());
		assertTrue(state.outlines().isEmpty());
	}

	@Test
	public void cratesGetAFillAndSproutingRootsDoNot()
	{
		assertTrue(HighlightState.isCrate(Target.CRATE_POTION));
		assertFalse(HighlightState.isCrate(Target.HERB_ROOTS));
		assertFalse(HighlightState.isCrate(Target.ROOTS));
	}

	@Test
	public void oneItemIsOutlinedForEachPart()
	{
		BagRoles roles = new BagRoles(id -> id == ItemID.SHARK);
		roles.start(1, -1);

		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));
		assertFalse(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.KNIFE));
		assertFalse(roles.take(Target.BAG_FLETCH, ItemID.FLETCHING_KNIFE));
		assertTrue(roles.take(Target.BAG_POTION, ItemID.WINT_POTION1));
		assertTrue(roles.take(Target.BAG_MIX, ItemID.WINT_VIAL));
		assertTrue(roles.take(Target.BAG_MIX, ItemID.WINT_HERB));
		assertFalse(roles.take(Target.BAG_POTION, ItemID.KNIFE));
		assertFalse(roles.take(Target.BAG_FOOD, ItemID.KNIFE));
		assertTrue(roles.take(Target.BAG_FOOD, ItemID.SHARK));

		roles.start(1, -1);
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));
	}

	/** Kindling takes the place of the first root, so only the last one is where it was after every fletch. */
	@Test
	public void theLastRootIsOutlinedSoItStaysInPlace()
	{
		BagRoles roles = new BagRoles(id -> false);
		for (int roots = 5; roots > 0; roots--)
		{
			roles.start(roots, -1);
			for (int i = 1; i < roots; i++)
				assertFalse(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));

			assertTrue(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));
		}
	}

	/** After "Use" on one of two items only the other is left to click; a wrong item changes nothing. */
	@Test
	public void theItemAlreadyPickedIsNotOutlined()
	{
		BagRoles roles = new BagRoles(id -> false);
		roles.start(1, ItemID.FLETCHING_KNIFE);
		assertFalse(roles.take(Target.BAG_FLETCH, ItemID.FLETCHING_KNIFE));
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));

		roles.start(1, ItemID.WINT_BRUMA_ROOT);
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.KNIFE));
		assertFalse(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));

		roles.start(1, ItemID.WINT_HERB);
		assertTrue(roles.take(Target.BAG_MIX, ItemID.WINT_VIAL));
		assertFalse(roles.take(Target.BAG_MIX, ItemID.WINT_HERB));

		roles.start(1, ItemID.WINT_BRUMA_KINDLING);
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.KNIFE));
		assertTrue(roles.take(Target.BAG_FLETCH, ItemID.WINT_BRUMA_ROOT));

		roles.start(1, ItemID.WINT_BRUMA_ROOT);
		assertTrue("dropping is one click", roles.take(Target.BAG_DROP, ItemID.WINT_BRUMA_ROOT));
	}

	/** The root to drop is marked only while the advice is to make space, and follows the next step's setting. */
	@Test
	public void makeSpaceMarksOneRootToDrop()
	{
		HighlightState state = new HighlightState();
		Advice full = Advice.builder()
				.step(Step.MAKE_SPACE)
				.tone(Tone.DANGER)
				.build();

		state.update(full, Activity.FEEDING, AMBER, Color.PINK, true, true);
		assertEquals(EnumSet.of(Target.BAG_DROP), state.targets());
		assertEquals(Target.BAG_DROP, state.bagTarget());
		assertEquals(Color.PINK, state.color(Target.BAG_DROP));

		state.update(full, Activity.IDLE, AMBER, Color.PINK, false, true);
		assertTrue(state.targets().isEmpty());

		BagRoles roles = new BagRoles(id -> false);
		roles.start(1, -1);
		assertFalse(roles.take(Target.BAG_DROP, ItemID.WINT_BRUMA_KINDLING));
		assertFalse(roles.take(Target.BAG_DROP, ItemID.KNIFE));
		assertTrue(roles.take(Target.BAG_DROP, ItemID.WINT_BRUMA_ROOT));
		assertFalse(roles.take(Target.BAG_DROP, ItemID.WINT_BRUMA_ROOT));
	}

	@Test
	public void roundLogWritesOnlyChanges()
	{
		RoundLog roundLog = new RoundLog();
		RoundSnapshot snapshot = RoundSnapshot.builder()
				.tick(5)
				.phase(RoundPhase.ACTIVE)
				.activity(Activity.FEEDING)
				.points(25)
				.build();
		RoundSnapshot later = snapshot.toBuilder()
				.tick(6)
				.build();

		assertEquals("phase=ACTIVE step=FEED activity=FEEDING interrupted=false points=25 roots=0 kindling=0 "
				+ "doses=0 energy=0 warmth=0 brazier=null pyromancerDown=false free=0 distance=0 lit=0",
				roundLog.changed(snapshot, Step.FEED, false));
		assertEquals(null, roundLog.changed(later, Step.FEED, false));

		RoundSnapshot scored = later.toBuilder()
				.points(35)
				.build();

		assertEquals("phase=ACTIVE step=FEED activity=FEEDING interrupted=false points=35 roots=0 kindling=0 "
				+ "doses=0 energy=0 warmth=0 brazier=null pyromancerDown=false free=0 distance=0 lit=0",
				roundLog.changed(scored, Step.FEED, false));
	}

	/** White is lost on the snow, so the missing potion's outlines have the danger colour, from the start. */
	@Test
	public void aMissingPotionHasTheDangerColour()
	{
		HighlightState state = new HighlightState();
		Advice start = Advice.builder()
				.step(Step.CHOP)
				.tone(Tone.ACTION)
				.noPotion(true)
				.targets(EnumSet.of(Target.ROOTS, Target.CRATE_KNIFE, Target.CRATE_POTION))
				.supplies(EnumSet.of(Target.CRATE_KNIFE, Target.CRATE_POTION))
				.build();
		state.update(start, Activity.CHOPPING, AMBER, Color.PINK, true, true);

		assertEquals(Color.PINK, state.color(Target.CRATE_POTION));
		assertEquals(AMBER, state.color(Target.CRATE_KNIFE));
		assertEquals(AMBER, state.color(Target.ROOTS));
		assertEquals(Color.PINK, state.outlineColor(Target.HERB_ROOTS, AMBER));
		assertEquals(Color.PINK, state.outlineColor(Target.BAG_MIX, AMBER));
		assertEquals(AMBER, state.outlineColor(Target.MY_BRAZIER, AMBER));
	}

	/** Chopping fades the roots only: the crates are still missing something. */
	@Test
	public void suppliesDoNotFade()
	{
		assertTrue(HighlightState.isFading(Target.ROOTS));
		assertFalse(HighlightState.isFading(Target.CRATE_KNIFE));
		assertFalse(HighlightState.isFading(Target.HERB_ROOTS));
	}

	/** With "Highlight missing supplies" off, a crate that is the next click itself still shows. */
	@Test
	public void theStepsOwnCrateIsNoSupply()
	{
		HighlightState state = new HighlightState();
		Advice axe = Advice.builder()
				.step(Step.GET)
				.tone(Tone.ACTION)
				.targets(EnumSet.of(Target.CRATE_AXE, Target.CRATE_KNIFE))
				.supplies(EnumSet.of(Target.CRATE_KNIFE))
				.build();
		state.update(axe, Activity.IDLE, AMBER, Color.PINK, true, false);

		assertEquals(EnumSet.of(Target.CRATE_AXE), state.targets());
	}

	@Test
	public void theBagIsWantedUntilThePlayerIsBusy()
	{
		HighlightState state = new HighlightState();
		Advice fletch = Advice.builder()
				.step(Step.FLETCH)
				.tone(Tone.ACTION)
				.targets(EnumSet.of(Target.BAG_FLETCH))
				.build();
		state.update(fletch, Activity.IDLE, AMBER, Color.PINK, true, true);
		assertEquals(Target.BAG_FLETCH, state.bagTarget());

		state.update(fletch, Activity.FLETCHING, AMBER, Color.PINK, true, true);
		assertEquals(null, state.bagTarget());
	}
}
