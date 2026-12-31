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

import java.util.EnumSet;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** What the advisor shows for one tick after another. */
public class StepAdvisorTest
{
	private final StepAdvisor advisor = new StepAdvisor();
	private AdvisorSettings settings = Snapshots.settings();
	private int tick = 100;

	/** Light, chop, fletch exactly what is needed, feed, then burn. */
	@Test
	public void fullRoundInOrder()
	{
		RoundSnapshot start = Snapshots.active()
				.toBuilder()
				.points(0)
				.myBrazier(BrazierState.UNLIT)
				.build();
		check(start, Step.LIGHT, "Light brazier", "+25", Target.MY_BRAZIER);
		check(Snapshots.active(), Step.CHOP, "Chop", "25 left", Target.ROOTS);
		check(Snapshots.holding(25, 24, 0), Step.CHOP, "Chop", "1 left", Target.ROOTS);
		check(Snapshots.holding(25, 25, 0), Step.FLETCH, "Fletch", "15 left", Target.BAG_FLETCH);
		check(Snapshots.holding(25, 11, 14), Step.FLETCH, "Fletch", "1 left", Target.BAG_FLETCH);
		check(Snapshots.holding(25, 10, 15), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		check(Snapshots.holding(275, 10, 5), Step.FEED, "Feed", "15 left", Target.MY_BRAZIER);
		check(Snapshots.holding(400, 10, 0), Step.FEED, "Feed", "10 left", Target.MY_BRAZIER);
		check(Snapshots.holding(500, 0, 0), Step.BURN, "Chop and burn", "25 left", Target.ROOTS);
	}

	/** When someone else lights the brazier the count goes from 15 to 17 by itself. */
	@Test
	public void someoneElseLightsFirst()
	{
		RoundSnapshot start = Snapshots.active()
				.toBuilder()
				.points(0)
				.build();
		check(start, Step.CHOP, "Chop", "25 left", Target.ROOTS);
		check(Snapshots.holding(0, 25, 0), Step.FLETCH, "Fletch", "17 left", Target.BAG_FLETCH);
	}

	/** Feeding makes the bag less than full without turning the card back to chopping. */
	@Test
	public void feedingDoesNotFlipBack()
	{
		advise(Snapshots.holding(25, 25, 0));
		assertEquals(Step.FEED, advise(Snapshots.holding(25, 10, 15)).getStep());
		for (int fed = 1; fed < 25; fed++)
		{
			int kindling = Math.max(0, 15 - fed);
			int roots = 10 - Math.max(0, fed - 15);
			int points = 25 + 25 * Math.min(15, fed) + 10 * Math.max(0, fed - 15);
			Advice advice = advise(Snapshots.holding(points, roots, kindling));
			assertEquals("after " + fed, Step.FEED, advice.getStep());
			assertTrue(advice.isProcessing());
		}

		Advice done = advise(Snapshots.holding(500, 0, 0));
		assertEquals(Step.BURN, done.getStep());
		assertEquals(Tone.SECURED, done.getTone());
		assertFalse(done.isProcessing());
	}

	/** After the goal a full bag is fed without ever asking for the knife. */
	@Test
	public void burningAfterTheGoal()
	{
		check(Snapshots.holding(510, 25, 0), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		check(Snapshots.holding(600, 16, 0), Step.FEED, "Feed", "16 left", Target.MY_BRAZIER);
	}

	/** The number after the goal is the roots that still fit, once the round's speed is measured. */
	@Test
	public void rootsThatStillFit()
	{
		RoundSnapshot late = Snapshots.holding(520, 0, 0)
				.toBuilder()
				.secondsLeft(40)
				.build();
		assertEquals("9 left", advise(late).getNumber());
		assertEquals("25 left", advise(late.toBuilder()
				.forecastMeasured(false)
				.build()).getNumber());
	}

	/** A 15-slot bag fletches everything on the first load and nothing on the second. */
	@Test
	public void smallBag()
	{
		RoundSnapshot full = Snapshots.active()
				.toBuilder()
				.roots(15)
				.freeSlots(0)
				.build();
		check(full, Step.FLETCH, "Fletch", "15 left", Target.BAG_FLETCH);
		advise(Snapshots.holding(400, 0, 0));
		check(full.toBuilder()
				.points(400)
				.build(), Step.FEED, "Feed", "15 left", Target.MY_BRAZIER);
	}

	/** A bag full of other things asks for space, and with a few roots among them processes those. */
	@Test
	public void junkFilledBag()
	{
		RoundSnapshot junk = Snapshots.active()
				.toBuilder()
				.freeSlots(0)
				.build();
		check(junk, Step.MAKE_SPACE, "Make space", "");

		RoundSnapshot fewRoots = junk.toBuilder()
				.roots(3)
				.build();
		check(fewRoots, Step.FLETCH, "Fletch", "3 left", Target.BAG_FLETCH);
		check(fewRoots.toBuilder()
				.roots(0)
				.kindling(3)
				.build(), Step.FEED, "Feed", "3 left", Target.MY_BRAZIER);
	}

	/** Without a knife the round is played with plain roots; a knife found later brings the fletching back. */
	@Test
	public void withoutAKnifeRootsAreFedPlain()
	{
		RoundSnapshot s = Snapshots.holding(25, 24, 0)
				.toBuilder()
				.knife(false)
				.build();
		check(s, Step.CHOP, "Chop", "1 left", Target.ROOTS);
		RoundSnapshot full = s.toBuilder()
				.roots(25)
				.freeSlots(0)
				.build();
		check(full, Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		check(full.toBuilder()
				.knife(true)
				.build(), Step.FLETCH, "Fletch", "15 left", Target.BAG_FLETCH);
	}

	/** "XP only" comes sooner with plain roots only, and goes again when a knife makes the goal possible. */
	@Test
	public void xpOnlyCountsTheMissingKnife()
	{
		RoundSnapshot s = Snapshots.holding(100, 0, 0)
				.toBuilder()
				.doses(0)
				.secondsLeft(100)
				.build();
		assertFalse(advise(s).isXpOnly());
		assertTrue(advise(s.toBuilder()
				.knife(false)
				.build()).isXpOnly());
		assertFalse(advise(s).isXpOnly());
	}

	/** With no brazier lit and the tool missing, waiting gets nowhere, so the tool is fetched. */
	@Test
	public void fetchesTheToolWhenNoBrazierIsLit()
	{
		RoundSnapshot out = Snapshots.holding(25, 0, 25)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.otherBrazierLit(false)
				.tinderbox(false)
				.build();
		check(out, Step.GET, "Get a tinderbox", "", Target.CRATE_TINDERBOX);
		assertEquals("Drop 1 item", advise(out).getHint());
		assertEquals(Step.WAIT_BRAZIER, advise(out.toBuilder()
				.myPyromancerDown(true)
				.doses(0)
				.build()).getStep());

		RoundSnapshot broken = out.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.tinderbox(true)
				.hammer(false)
				.kindling(20)
				.freeSlots(5)
				.build();
		check(broken, Step.GET, "Get a hammer", "", Target.CRATE_HAMMER);
		assertEquals("", advise(broken).getHint());

		advisor.reset();
		RoundSnapshot otherLit = Snapshots.holding(25, 0, 25)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.tinderbox(false)
				.build();
		assertEquals(Step.WAIT_BRAZIER, advise(otherLit).getStep());
		tick += 20;
		assertEquals(Step.MOVE_BRAZIER, advise(otherLit).getStep());
	}

	/** Cold in the safe area with a full bag stays a danger and says what to drop. */
	@Test
	public void coldWithAFullBag()
	{
		RoundSnapshot cold = Snapshots.holding(100, 25, 0)
				.toBuilder()
				.warmth(20)
				.doses(0)
				.inSafeArea(true)
				.build();
		Advice advice = advise(cold);
		assertEquals(Step.MAKE_SPACE, advice.getStep());
		assertEquals(Tone.DANGER, advice.getTone());
		assertEquals("20%", advice.getNumber());
		assertEquals("Drop 2 roots", advice.getHint());
		assertEquals("Drop 1 root", advise(cold.toBuilder()
				.herbs(1)
				.build()).getHint());
	}

	/** Cold between rounds asks to warm up first, as long as there is something to warm up with. */
	@Test
	public void coldBetweenRounds()
	{
		RoundSnapshot cold = Snapshots.active()
				.toBuilder()
				.phase(RoundPhase.WAITING)
				.warmth(20)
				.build();
		check(cold, Step.DRINK, "Drink potion", "20%", Target.BAG_POTION);
		assertEquals(Step.DRINK, advise(cold.toBuilder()
				.doses(0)
				.food(1)
				.build()).getStep());
		assertEquals(Step.PREP, advise(cold.toBuilder()
				.doses(0)
				.build()).getStep());
		assertEquals(Step.READY, advise(cold.toBuilder()
				.warmth(90)
				.build()).getStep());
	}

	/** Before the first points every missing crate is outlined; afterwards only the one in the way. */
	@Test
	public void cratesBeforeAndAfterTheFirstPoints()
	{
		RoundSnapshot bare = Snapshots.active()
				.toBuilder()
				.points(0)
				.myBrazier(BrazierState.UNLIT)
				.tinderbox(false)
				.axe(false)
				.knife(false)
				.build();
		check(bare, Step.GET, "Get a tinderbox", "", Target.CRATE_TINDERBOX, Target.CRATE_AXE, Target.CRATE_KNIFE);
		check(bare.toBuilder()
				.points(25)
				.myBrazier(BrazierState.LIT)
				.build(), Step.GET, "Get an axe", "", Target.CRATE_AXE);
	}

	/** A brazier that is out with its pyromancer down: wait five seconds, then point to a lit one. */
	@Test
	public void brazierOutPyromancerDownNoDose()
	{
		RoundSnapshot stuck = Snapshots.holding(200, 0, 10)
				.toBuilder()
				.freeSlots(0)
				.myBrazier(BrazierState.UNLIT)
				.myPyromancerDown(true)
				.doses(0)
				.build();
		for (int i = 0; i < 9; i++)
			assertEquals(Step.WAIT_BRAZIER, advise(stuck).getStep());

		check(stuck, Step.MOVE_BRAZIER, "Use lit brazier", "10 left", Target.LIT_BRAZIER);
		check(stuck.toBuilder()
				.otherBrazierLit(false)
				.build(), Step.MAKE_SPACE, "Make space", "", Target.CRATE_POTION, Target.HERB_ROOTS);
		check(stuck.toBuilder()
				.myBrazier(BrazierState.LIT)
				.myPyromancerDown(false)
				.build(), Step.FEED, "Feed", "10 left", Target.MY_BRAZIER);
		assertEquals(Step.WAIT_BRAZIER, advise(stuck).getStep());
	}

	/** With a dose the pyromancer is healed, then the brazier relit. */
	@Test
	public void brazierOutPyromancerDownWithDose()
	{
		RoundSnapshot stuck = Snapshots.holding(200, 0, 10)
				.toBuilder()
				.freeSlots(0)
				.myBrazier(BrazierState.UNLIT)
				.myPyromancerDown(true)
				.doses(1)
				.build();
		check(stuck, Step.HEAL, "Heal pyromancer", "+75", Target.PYROMANCER);
		check(stuck.toBuilder()
				.myPyromancerDown(false)
				.doses(0)
				.build(), Step.RELIGHT, "Relight brazier", "+25", Target.MY_BRAZIER);
	}

	/** A round ending with a stuck brazier moves on at once. */
	@Test
	public void stuckCornerMovesAtOnceWhenTimeIsShort()
	{
		RoundSnapshot stuck = Snapshots.holding(400, 0, 5)
				.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.hammer(false)
				.secondsLeft(10)
				.build();
		check(stuck, Step.MOVE_BRAZIER, "Use lit brazier", "5 left", Target.LIT_BRAZIER);
	}

	/** While processing a broken brazier is repaired first and an unlit one relit. */
	@Test
	public void repairAndRelightWhileProcessing()
	{
		RoundSnapshot broken = Snapshots.holding(25, 25, 0)
				.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.build();
		check(broken, Step.REPAIR, "Fix brazier", "+25", Target.MY_BRAZIER);
		check(broken.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.build(), Step.RELIGHT, "Relight brazier", "+25", Target.MY_BRAZIER);
	}

	/** While gathering the same trouble is only a quiet outline. */
	@Test
	public void brazierCuesWhileGathering()
	{
		Advice broken = advise(Snapshots.holding(25, 5, 0)
				.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.build());
		assertEquals(Step.CHOP, broken.getStep());
		assertEquals(EnumSet.of(Target.MY_BRAZIER), broken.getOutlines());
		assertEquals(EnumSet.of(Target.ROOTS), broken.getTargets());

		Advice noHammer = advise(Snapshots.holding(25, 5, 0)
				.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.hammer(false)
				.build());
		assertTrue(noHammer.getOutlines().isEmpty());

		Advice down = advise(Snapshots.holding(25, 5, 0)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.myPyromancerDown(true)
				.doses(0)
				.build());
		assertFalse(down.getOutlines().contains(Target.MY_BRAZIER));
	}

	/** With the brazier cues off nothing suggests fixing; a lit brazier is offered instead. */
	@Test
	public void brazierCuesOff()
	{
		settings = settings.toBuilder()
				.brazierCues(false)
				.build();
		RoundSnapshot broken = Snapshots.holding(25, 0, 25)
				.toBuilder()
				.myBrazier(BrazierState.BROKEN)
				.build();
		assertEquals(Step.WAIT_BRAZIER, advise(broken).getStep());
		tick += 20;
		assertEquals(Step.MOVE_BRAZIER, advise(broken).getStep());
	}

	/** The heal cue shows at any score while gathering or processing, with even one dose. */
	@Test
	public void healAtAnyScore()
	{
		for (int points : new int[] {0, 499, 500, 900})
		{
			advisor.reset();
			RoundSnapshot down = Snapshots.holding(points, 3, 0)
					.toBuilder()
					.myPyromancerDown(true)
					.doses(1)
					.build();
			check(down, Step.HEAL, "Heal pyromancer", "+75", Target.PYROMANCER);
			assertEquals(Tone.HEAL, advise(down).getTone());
			assertFalse(advise(down.toBuilder()
					.myPyromancerDown(false)
					.build()).getStep() == Step.HEAL);
		}
	}

	/** No heal cue for another corner, without a dose, or when the setting is off. */
	@Test
	public void noHealCue()
	{
		RoundSnapshot down = Snapshots.holding(200, 3, 0)
				.toBuilder()
				.myPyromancerDown(true)
				.build();
		assertEquals(Step.CHOP, advise(down.toBuilder()
				.inCorner(false)
				.build()).getStep());
		assertEquals(Step.CHOP, advise(down.toBuilder()
				.doses(0)
				.build()).getStep());
		settings = settings.toBuilder()
				.healCue(false)
				.build();
		assertEquals(Step.CHOP, advise(down).getStep());
	}

	/** Low warmth comes before everything, and ends only five percent above the level. */
	@Test
	public void lowWarmthHysteresis()
	{
		RoundSnapshot s = Snapshots.holding(25, 25, 0);
		assertEquals(Step.FLETCH, advise(warm(s, 45)).getStep());
		check(warm(s, 44), Step.DRINK, "Drink potion", "44%", Target.BAG_POTION);
		assertEquals(Tone.DANGER, advise(warm(s, 49)).getTone());
		assertEquals(Step.DRINK, advise(warm(s, 49)).getStep());
		assertEquals(Step.FLETCH, advise(warm(s, 50)).getStep());
		assertEquals(Step.FLETCH, advise(warm(s, 46)).getStep());
		assertEquals(45, advise(warm(s, 46)).getLowWarmthLevel());
	}

	/** Unreadable warmth neither starts nor ends the warning. */
	@Test
	public void unknownWarmth()
	{
		RoundSnapshot s = Snapshots.holding(25, 5, 0);
		assertEquals(Step.CHOP, advise(warm(s, -1)).getStep());
		advise(warm(s, 20));
		Advice held = advise(warm(s, -1));
		assertEquals(Step.DRINK, held.getStep());
		assertEquals("", held.getNumber());
	}

	/** Drinking the last dose while fletching goes back to fletching, then to the doors when cold again. */
	@Test
	public void lastDoseWhileFletching()
	{
		RoundSnapshot s = Snapshots.holding(25, 25, 0);
		advise(s);
		assertEquals(Step.DRINK, advise(warm(s, 30).toBuilder()
				.doses(1)
				.build()).getStep());
		Advice after = advise(warm(s, 60).toBuilder()
				.doses(0)
				.build());
		assertEquals(Step.FLETCH, after.getStep());
		assertEquals("15 left", after.getNumber());
		check(warm(s, 30).toBuilder()
				.doses(0)
				.build(), Step.GO_SAFE, "Go to safe area", "30%", Target.CRATE_POTION);
	}

	/** In the safe area with no doses the potion steps are walked through. */
	@Test
	public void makingAPotionInTheSafeArea()
	{
		RoundSnapshot safe = warm(Snapshots.holding(200, 5, 0), 30)
				.toBuilder()
				.doses(0)
				.inSafeArea(true)
				.inCorner(false)
				.build();
		check(safe, Step.GET, "Get a potion", "30%", Target.CRATE_POTION, Target.HERB_ROOTS);
		check(safe.toBuilder()
				.unfinishedPotions(1)
				.build(), Step.GET, "Get a potion", "30%", Target.HERB_ROOTS);
		check(safe.toBuilder()
				.unfinishedPotions(1)
				.herbs(1)
				.build(), Step.GET, "Get a potion", "30%", Target.BAG_MIX);
	}

	/** Roots cannot be fletched in the safe area. */
	@Test
	public void leaveTheSafeAreaToFletch()
	{
		RoundSnapshot safe = Snapshots.holding(25, 25, 0)
				.toBuilder()
				.inSafeArea(true)
				.build();
		check(safe, Step.GO_BRAZIER, "Go to brazier", "15 left", Target.MY_BRAZIER);
	}

	/** Joining at 30 percent energy: XP only, once the best case is short, and never switched back. */
	@Test
	public void joiningLate()
	{
		RoundSnapshot late = Snapshots.holding(0, 0, 0)
				.toBuilder()
				.energy(30)
				.secondsLeft(63)
				.forecastMeasured(false)
				.build();
		assertFalse(advise(late).isXpOnly());

		Advice measured = advise(late.toBuilder()
				.forecastMeasured(true)
				.build());
		assertTrue(measured.isXpOnly());
		assertEquals("Chop", measured.getTitle());
		assertEquals("500 out of reach", measured.getHint());
		assertEquals(Step.CHOP, measured.getStep());

		Advice later = advise(late.toBuilder()
				.secondsLeft(200)
				.build());
		assertTrue(later.isXpOnly());

		Advice full = advise(Snapshots.holding(25, 25, 0)
				.toBuilder()
				.energy(30)
				.build());
		assertEquals(Step.FEED, full.getStep());
		assertTrue(full.isXpOnly());
	}

	/** Without a dose there is no heal to count on, so a late joiner is told at once. */
	@Test
	public void joiningLateWithoutADose()
	{
		RoundSnapshot late = Snapshots.holding(0, 0, 0)
				.toBuilder()
				.doses(0)
				.energy(30)
				.secondsLeft(63)
				.forecastMeasured(false)
				.build();
		assertTrue(advise(late).isXpOnly());
	}

	/** An unknown time or score never gives up on the goal. */
	@Test
	public void unknownsNeverGiveUp()
	{
		RoundSnapshot s = Snapshots.holding(0, 0, 0)
				.toBuilder()
				.doses(0)
				.secondsLeft(-1)
				.build();
		assertFalse(advise(s).isXpOnly());
		advisor.reset();
		assertFalse(advise(s.toBuilder()
				.points(-1)
				.secondsLeft(5)
				.build()).isXpOnly());
	}

	/** Unreadable points keep the last count; they never act as zero. */
	@Test
	public void unknownPoints()
	{
		advise(Snapshots.holding(400, 0, 0));
		check(Snapshots.holding(400, 25, 0)
				.toBuilder()
				.points(-1)
				.build(), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);

		advisor.reset();
		check(Snapshots.holding(-1, 0, 0), Step.CHOP, "Chop", "25 left", Target.ROOTS);
		check(Snapshots.holding(-1, 25, 0), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		assertEquals("", advise(Snapshots.holding(-1, 25, 0)).getHint());
	}

	/** Unreadable energy repeats the last answer, or shows nothing when there is none. */
	@Test
	public void unknownPhase()
	{
		RoundSnapshot blind = Snapshots.holding(25, 25, 0)
				.toBuilder()
				.phase(RoundPhase.UNKNOWN)
				.energy(-1)
				.build();
		assertEquals(Step.OUTSIDE, advise(blind).getStep());
		Advice before = advise(Snapshots.holding(25, 10, 0));
		assertEquals(before, advise(blind));
		assertEquals(before, advise(blind.toBuilder()
				.phase(null)
				.build()));
		assertEquals(Step.OUTSIDE, advise(blind.toBuilder()
				.phase(RoundPhase.OUTSIDE)
				.build()).getStep());
		assertEquals(Step.OUTSIDE, advise(blind).getStep());
	}

	/** Between rounds everything missing is shown at once, whatever last round's points say. */
	@Test
	public void lobby()
	{
		RoundSnapshot waiting = Snapshots.active()
				.toBuilder()
				.phase(RoundPhase.WAITING)
				.points(612)
				.secondsToStart(42)
				.knife(false)
				.doses(3)
				.build();
		check(waiting, Step.PREP, "Get ready", "", Target.CRATE_KNIFE, Target.CRATE_POTION, Target.HERB_ROOTS);
		check(waiting.toBuilder()
				.knife(true)
				.doses(4)
				.build(), Step.READY, "Ready", "", Target.MY_BRAZIER);
		check(waiting.toBuilder()
				.freeSlots(0)
				.build(), Step.MAKE_SPACE, "Make space", "");
		check(waiting.toBuilder()
				.freeSlots(0)
				.unfinishedPotions(1)
				.herbs(1)
				.build(), Step.PREP, "Get ready", "", Target.BAG_MIX);
		assertFalse(advise(waiting).isProcessing());
	}

	/** With no doses wanted, a cold player with nothing to drink or eat is still not ready for a round. */
	@Test
	public void aColdPlayerWithNothingToDrinkIsNotReady()
	{
		settings = settings.toBuilder()
				.dosesWanted(0)
				.build();
		RoundSnapshot cold = warm(Snapshots.active(), 20).toBuilder()
				.phase(RoundPhase.WAITING)
				.doses(0)
				.build();
		check(cold, Step.PREP, "Get ready", "", Target.CRATE_POTION, Target.HERB_ROOTS);
		check(cold.toBuilder()
				.unfinishedPotions(1)
				.herbs(1)
				.build(), Step.PREP, "Get ready", "", Target.BAG_MIX);
		check(cold.toBuilder()
				.freeSlots(0)
				.build(), Step.MAKE_SPACE, "Make space", "");
		assertEquals("Drop 1 for a potion", advise(cold.toBuilder()
				.freeSlots(0)
				.build()).getHint());

		int level = advise(cold).getLowWarmthLevel();
		check(warm(cold, level - 1), Step.PREP, "Get ready", "", Target.CRATE_POTION, Target.HERB_ROOTS);
		check(warm(cold, level), Step.READY, "Ready", "", Target.MY_BRAZIER);
		check(warm(cold, -1), Step.READY, "Ready", "", Target.MY_BRAZIER);
		check(cold.toBuilder()
				.doses(1)
				.build(), Step.DRINK, "Drink potion", "20%", Target.BAG_POTION);
		check(cold.toBuilder()
				.food(1)
				.build(), Step.DRINK, "Eat food", "20%", Target.BAG_FOOD);
	}

	/** Nothing from one round reaches the next, after the lobby, after leaving, or after a reset. */
	@Test
	public void noStateLeaks()
	{
		RoundSnapshot fresh = Snapshots.active()
				.toBuilder()
				.points(0)
				.roots(4)
				.freeSlots(21)
				.myBrazier(BrazierState.UNLIT)
				.build();
		Advice expected = new StepAdvisor().advise(fresh, settings);
		for (RoundPhase between : new RoundPhase[] {RoundPhase.WAITING, RoundPhase.OUTSIDE, null})
		{
			dirty();
			if (between == null)
				advisor.reset();
			else
				advise(Snapshots.active()
						.toBuilder()
						.phase(between)
						.build());

			assertEquals(expected, advise(fresh));
		}
	}

	/** A round ending with nothing held says so; with fuel it says to feed now. */
	@Test
	public void roundEnding()
	{
		RoundSnapshot empty = Snapshots.holding(520, 0, 0)
				.toBuilder()
				.secondsLeft(7)
				.build();
		Advice wait = advise(empty);
		assertEquals(Step.WAIT, wait.getStep());
		assertEquals(Tone.SECURED, wait.getTone());
		assertTrue(wait.getTargets().isEmpty());

		advisor.reset();
		check(Snapshots.holding(520, 6, 0)
				.toBuilder()
				.secondsLeft(15)
				.build(), Step.FINISH, "Feed now", "6 left", Target.MY_BRAZIER);
	}

	/** Below the goal the end of a round fletches as many as still fit, then feeds. */
	@Test
	public void finishBelowTheGoal()
	{
		RoundSnapshot s = Snapshots.holding(300, 10, 0);
		assertEquals(Step.CHOP, advise(s.toBuilder()
				.secondsLeft(120)
				.build()).getStep());
		check(s.toBuilder()
				.secondsLeft(38)
				.build(), Step.FLETCH, "Fletch", "6 left", Target.BAG_FLETCH);
		check(Snapshots.holding(300, 4, 6)
				.toBuilder()
				.secondsLeft(22)
				.build(), Step.FINISH, "Feed now", "10 left", Target.MY_BRAZIER);
		assertEquals(Step.FINISH, advise(Snapshots.holding(300, 4, 6)
				.toBuilder()
				.secondsLeft(27)
				.build()).getStep());
	}

	/** Standing still near the end, a jittering estimate only ever counts the fletches down. */
	@Test
	public void fletchCountHoldsThroughJitter()
	{
		RoundSnapshot s = Snapshots.holding(300, 10, 0);
		int[] seconds = {36, 34, 36, 33, 35, 31};
		int last = Integer.MAX_VALUE;
		for (int left : seconds)
		{
			Advice advice = advise(s.toBuilder()
					.secondsLeft(left)
					.build());
			assertEquals(Step.FLETCH, advice.getStep());
			int count = Integer.parseInt(advice.getNumber()
					.replace(" left", ""));
			assertTrue(last + " then " + count, count <= last);
			last = count;
		}

		assertTrue(last < 5);
	}

	/** A jittering estimate does not flip the card between feeding, fletching and chopping. */
	@Test
	public void finishHoldsThroughJitter()
	{
		RoundSnapshot s = Snapshots.holding(520, 6, 0);
		int[] seconds = {14, 16, 18, 13, 25, 14, 30, 12};
		for (int left : seconds)
			assertEquals(Step.FINISH, advise(s.toBuilder()
					.secondsLeft(left)
					.build()).getStep());

		assertEquals(Step.FINISH, advise(s.toBuilder()
				.secondsLeft(-1)
				.build()).getStep());
		assertEquals(Step.FEED, advise(s.toBuilder()
				.secondsLeft(120)
				.build()).getStep());
	}

	/** "Round ending" does not flicker either. */
	@Test
	public void waitHoldsThroughJitter()
	{
		RoundSnapshot s = Snapshots.holding(520, 0, 0);
		int[] seconds = {7, 9, 6, 12, -1, 8};
		for (int left : seconds)
			assertEquals(Step.WAIT, advise(s.toBuilder()
					.secondsLeft(left)
					.build()).getStep());

		assertEquals(Step.BURN, advise(s.toBuilder()
				.secondsLeft(100)
				.build()).getStep());
	}

	/** Short of the goal near the end, the missing points are shown next to the score. */
	@Test
	public void shortfallHint()
	{
		RoundSnapshot s = Snapshots.holding(460, 0, 0)
				.toBuilder()
				.secondsLeft(25)
				.build();
		assertEquals("460 / 500, 40 short", advise(s).getHint());
		assertEquals("", advise(s.toBuilder()
				.secondsLeft(120)
				.build()).getHint());
		assertEquals("", advise(s.toBuilder()
				.points(500)
				.build()).getHint());
	}

	/** While still chopping, the roots already held are counted as the fletches they are meant for. */
	@Test
	public void shortfallCountsThePlannedFletches()
	{
		RoundSnapshot chopping = Snapshots.holding(350, 4, 0)
				.toBuilder()
				.freeSlots(16)
				.brazierDistance(3)
				.secondsLeft(28)
				.build();
		Advice advice = advise(chopping);
		assertEquals(Step.CHOP, advice.getStep());
		assertEquals("350 / 500, 50 short", advice.getHint());

		advisor.reset();
		assertEquals("no knife, no fletches", "350 / 500, 110 short", advise(chopping.toBuilder()
				.knife(false)
				.build()).getHint());

		advisor.reset();
		assertEquals("no time to fletch any", "350 / 500, 110 short", advise(chopping.toBuilder()
				.secondsLeft(12)
				.build()).getHint());
	}

	/** "Out of reach" is taken back once the energy has risen and the goal fits with time to spare. */
	@Test
	public void outOfReachIsTakenBackWhenTheEnergyRises()
	{
		RoundSnapshot late = Snapshots.holding(100, 0, 0)
				.toBuilder()
				.energy(10)
				.secondsLeft(15)
				.build();
		assertTrue(advise(late).isXpOnly());
		assertTrue("a longer estimate with no more energy", advise(late.toBuilder()
				.secondsLeft(200)
				.build()).isXpOnly());
		assertTrue("too small a rise", advise(late.toBuilder()
				.energy(12)
				.secondsLeft(200)
				.build()).isXpOnly());
		assertTrue("risen, but no time for it", advise(late.toBuilder()
				.energy(40)
				.secondsLeft(30)
				.build()).isXpOnly());

		Advice back = advise(late.toBuilder()
				.energy(40)
				.secondsLeft(200)
				.build());
		assertFalse(back.isXpOnly());
		assertNotEquals("500 out of reach", back.getHint());
		assertFalse("and stays back", advise(late.toBuilder()
				.energy(38)
				.secondsLeft(190)
				.build()).isXpOnly());
		assertTrue("until the time runs out again", advise(late.toBuilder()
				.energy(8)
				.secondsLeft(12)
				.build()).isXpOnly());
	}

	/** The rise is counted from the lowest the energy has been since the goal was given up. */
	@Test
	public void outOfReachCountsTheRiseFromTheLowestEnergy()
	{
		RoundSnapshot late = Snapshots.holding(100, 0, 0)
				.toBuilder()
				.energy(30)
				.secondsLeft(15)
				.build();
		assertTrue(advise(late).isXpOnly());
		advise(late.toBuilder()
				.energy(8)
				.secondsLeft(10)
				.build());
		assertFalse(advise(late.toBuilder()
				.energy(25)
				.secondsLeft(200)
				.build()).isXpOnly());
	}

	/** Right where it was given up, a little more time is not clearly enough. */
	@Test
	public void outOfReachNeedsAMarginToBeTakenBack()
	{
		RoundSnapshot s = Snapshots.holding(100, 0, 0)
				.toBuilder()
				.energy(10)
				.build();
		int given = 120;
		while (!fresh(s, given))
			given--;

		assertTrue(advise(s.toBuilder()
				.secondsLeft(given)
				.build()).isXpOnly());
		for (int more = 1; more <= 5; more++)
			assertTrue("seconds " + (given + more), advise(s.toBuilder()
					.energy(40)
					.secondsLeft(given + more)
					.build()).isXpOnly());
	}

	/** Whether a player who sees these seconds first is told the goal is out of reach. */
	private boolean fresh(RoundSnapshot s, int seconds)
	{
		return new StepAdvisor().advise(s.toBuilder()
				.secondsLeft(seconds)
				.build(), settings)
				.isXpOnly();
	}

	/** Leaves a lot of state behind: processing, finishing, XP only, low warmth and a score. */
	private void dirty()
	{
		advise(Snapshots.holding(100, 25, 0)
				.toBuilder()
				.warmth(10)
				.doses(0)
				.secondsLeft(12)
				.myBrazier(BrazierState.BROKEN)
				.hammer(false)
				.build());
	}

	private static RoundSnapshot warm(RoundSnapshot s, int warmth)
	{
		return s.toBuilder()
				.warmth(warmth)
				.build();
	}

	/** While somebody else will light it first: no tinderbox to fetch and no quiet outline either. */
	@Test
	public void noRelightCueFromOutOfReach()
	{
		RoundSnapshot out = Snapshots.holding(525, 25, 0)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.otherBrazierLit(false)
				.tinderbox(false)
				.build();
		assertEquals(Step.WAIT_BRAZIER, advise(out.toBuilder()
				.relightOutOfReach(true)
				.build()).getStep());
		assertEquals(Step.GET, advise(out).getStep());

		advisor.reset();
		RoundSnapshot gathering = Snapshots.holding(25, 5, 0)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.build();
		Advice hidden = advise(gathering.toBuilder()
				.relightOutOfReach(true)
				.build());
		assertTrue(hidden.getOutlines().isEmpty());
		assertEquals(EnumSet.of(Target.MY_BRAZIER), advise(gathering).getOutlines());
	}

	/** With "Relight and repair" off a round's start asks for no light, and nowhere for a tinderbox. */
	@Test
	public void cuesOffNeverAsksForALight()
	{
		settings = settings.toBuilder()
				.brazierCues(false)
				.build();
		RoundSnapshot start = Snapshots.active()
				.toBuilder()
				.points(0)
				.myBrazier(BrazierState.UNLIT)
				.build();
		check(start, Step.CHOP, "Chop", "25 left", Target.ROOTS);
		assertTrue(advise(start).getOutlines().isEmpty());

		RoundSnapshot bare = start.toBuilder()
				.tinderbox(false)
				.build();
		check(bare, Step.CHOP, "Chop", "25 left", Target.ROOTS);
		assertTrue(advise(bare).getSupplies().isEmpty());
		check(bare.toBuilder()
				.phase(RoundPhase.WAITING)
				.build(), Step.READY, "Ready", "", Target.MY_BRAZIER);
	}

	/** Alone, nobody else can help: after the short wait a root makes room for a potion to heal her with. */
	@Test
	public void aStrandedPlayerGetsAPotionToHealThePyromancer()
	{
		RoundSnapshot stuck = stranded();
		for (int i = 0; i < 9; i++)
			assertEquals(Step.WAIT_BRAZIER, advise(stuck).getStep());

		check(stuck, Step.MAKE_SPACE, "Make space", "", Target.CRATE_POTION, Target.HERB_ROOTS);
		assertEquals("Drop 2 roots", advise(stuck).getHint());

		RoundSnapshot roomForTwo = stuck.toBuilder()
				.roots(23)
				.freeSlots(2)
				.build();
		check(roomForTwo, Step.GET, "Get a potion", "", Target.CRATE_POTION, Target.HERB_ROOTS);
		check(roomForTwo.toBuilder()
				.unfinishedPotions(1)
				.freeSlots(1)
				.build(), Step.GET, "Get a potion", "", Target.HERB_ROOTS);
		check(roomForTwo.toBuilder()
				.unfinishedPotions(1)
				.herbs(1)
				.freeSlots(0)
				.build(), Step.GET, "Get a potion", "", Target.BAG_MIX);

		RoundSnapshot dosed = roomForTwo.toBuilder()
				.doses(4)
				.freeSlots(1)
				.inCorner(false)
				.inSafeArea(true)
				.build();
		check(dosed, Step.HEAL, "Heal pyromancer", "+75", Target.PYROMANCER);
		check(dosed.toBuilder()
				.myPyromancerDown(false)
				.inCorner(true)
				.inSafeArea(false)
				.build(), Step.RELIGHT, "Relight brazier", "+25", Target.MY_BRAZIER);
	}

	@Test
	public void noPotionTripWhileSomethingElseWillDo()
	{
		assertStaysAt(Step.MOVE_BRAZIER, stranded().toBuilder()
				.otherBrazierLit(true)
				.build(), settings);
		assertStaysAt(Step.RELIGHT, stranded().toBuilder()
				.myPyromancerDown(false)
				.build(), settings);
		assertStaysAt(Step.WAIT_BRAZIER, stranded(), settings.toBuilder()
				.healCue(false)
				.build());
		assertStaysAt(Step.WAIT_BRAZIER, stranded().toBuilder()
				.secondsLeft(15)
				.build(), settings);
		assertStaysAt(Step.WAIT_BRAZIER, stranded().toBuilder()
				.roots(20)
				.freeSlots(5)
				.secondsLeft(15)
				.build(), settings);
	}

	/** With room for a potion already, the trip starts after the same wait and nothing has to be dropped. */
	@Test
	public void aStrandedPlayerWithFreeSlotsIsSentToo()
	{
		for (int free : new int[] {2, 5, 20})
		{
			advisor.reset();
			advise(feedingAFullBag());
			RoundSnapshot stuck = stranded().toBuilder()
					.roots(25 - free)
					.freeSlots(free)
					.build();
			for (int i = 0; i < 9; i++)
				assertEquals(Step.WAIT_BRAZIER, advise(stuck).getStep());

			check(stuck, Step.GET, "Get a potion", "", Target.CRATE_POTION, Target.HERB_ROOTS);
			assertFalse(advise(stuck).getHint()
					.startsWith("Drop"));
		}
	}

	/** One free slot holds only one of the two parts. */
	@Test
	public void aStrandedPlayerWithOneFreeSlotDropsOne()
	{
		advise(feedingAFullBag());
		RoundSnapshot stuck = stranded().toBuilder()
				.roots(24)
				.freeSlots(1)
				.build();
		for (int i = 0; i < 10; i++)
			advise(stuck);

		assertEquals("Drop 1 root", advise(stuck).getHint());
	}

	@Test
	public void thePotionTripEndsWhenAnotherBrazierIsLit()
	{
		RoundSnapshot stuck = stranded();
		for (int i = 0; i < 10; i++)
			advise(stuck);

		assertEquals(Step.MAKE_SPACE, advise(stuck).getStep());
		assertEquals(Step.MOVE_BRAZIER, advise(stuck.toBuilder()
				.otherBrazierLit(true)
				.build()).getStep());
	}

	/** Fletching still comes first: only a player with nothing left to do but wait is sent off. */
	@Test
	public void aStrandedPlayerFletchesBeforeAnyPotionTrip()
	{
		assertStaysAt(Step.FLETCH, stranded().toBuilder()
				.points(200)
				.build(), settings);
	}

	/** The start of emptying a bag, which the stranded player is part way through. */
	private static RoundSnapshot feedingAFullBag()
	{
		return Snapshots.holding(525, 25, 0);
	}

	/** A full bag with nothing to fletch, the brazier out, its pyromancer down, no dose and no other brazier lit. */
	private static RoundSnapshot stranded()
	{
		return Snapshots.holding(525, 25, 0)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.myPyromancerDown(true)
				.doses(0)
				.otherBrazierLit(false)
				.build();
	}

	/** The step a player held at after the wait, from a fresh start. */
	private void assertStaysAt(Step step, RoundSnapshot s, AdvisorSettings with)
	{
		advisor.reset();
		settings = with;
		Advice advice = null;
		for (int i = 0; i < 30; i++)
			advice = advise(s);

		assertEquals(step, advice.getStep());
		settings = Snapshots.settings();
	}

	private Advice advise(RoundSnapshot s)
	{
		return advisor.advise(s.toBuilder()
				.tick(tick++)
				.build(), settings);
	}

	private void check(RoundSnapshot s, Step step, String title, String number, Target... targets)
	{
		Advice advice = advise(s);
		assertEquals(step, advice.getStep());
		assertEquals(title, advice.getTitle());
		assertEquals(number, advice.getNumber());
		Set<Target> expected = EnumSet.noneOf(Target.class);
		for (Target target : targets)
			expected.add(target);

		assertEquals(expected, advice.getTargets());
	}

	/** One dose that lifts warmth over the level ends the warning. */
	@Test
	public void oneDoseIsEnough()
	{
		RoundSnapshot s = Snapshots.holding(25, 25, 0);
		assertEquals(Step.DRINK, advise(warm(s, 16)).getStep());
		assertEquals(Step.FLETCH, advise(warm(s, 46)).getStep());
	}

	/** With the unfinished potion already in the bag, the herb is what is missing. */
	@Test
	public void unfinishedPotionNeedsTheHerb()
	{
		RoundSnapshot s = Snapshots.holding(25, 5, 0)
				.toBuilder()
				.doses(0)
				.unfinishedPotions(1)
				.warmth(20)
				.build();
		assertEquals(EnumSet.of(Target.HERB_ROOTS), advise(s).getTargets());
	}

	/** After the goal, "Feed now" comes as soon as not one more root fits. */
	@Test
	public void feedNowWhenNoMoreRootsFit()
	{
		RoundSnapshot s = Snapshots.holding(520, 5, 0);
		for (int seconds = 60; seconds > 0; seconds--)
		{
			Advice advice = advise(s.toBuilder()
					.secondsLeft(seconds)
					.build());
			assertNotEquals("0 left", advice.getNumber());
		}

		assertEquals(Step.FINISH, advise(s.toBuilder()
				.secondsLeft(18)
				.build()).getStep());
	}

	/** With no doses left, food in the bag is eaten before anything is fetched. */
	@Test
	public void foodStandsInForAPotion()
	{
		RoundSnapshot s = warm(Snapshots.holding(100, 5, 0), 20).toBuilder()
				.food(2)
				.build();
		assertEquals("Drink potion", advise(s).getTitle());
		check(s.toBuilder()
				.doses(0)
				.build(), Step.DRINK, "Eat food", "20%", Target.BAG_FOOD);
	}

	/** Walking off with one root left and chopping again starts a new load. */
	@Test
	public void choppingAgainStartsANewLoad()
	{
		advise(Snapshots.holding(520, 25, 0));
		RoundSnapshot left = Snapshots.holding(520, 1, 0);
		assertEquals(Step.FEED, advise(left).getStep());
		assertEquals(Step.FEED, advise(left.toBuilder()
				.activity(Activity.CHOPPING)
				.build()).getStep());
		assertEquals(Step.BURN, advise(Snapshots.holding(520, 2, 0)
				.toBuilder()
				.activity(Activity.CHOPPING)
				.build()).getStep());
	}

	/** Sixteen held roots are worth 400 points only with the time to fletch them. */
	@Test
	public void heldRootsNeedTimeToFletch()
	{
		RoundSnapshot s = Snapshots.holding(0, 16, 0)
				.toBuilder()
				.doses(0)
				.build();
		assertTrue(advise(s.toBuilder()
				.secondsLeft(52)
				.build()).isXpOnly());
	}

	/** The missing potion stays marked after the first points, without taking over the next click. */
	@Test
	public void noPotionIsMarkedAllRound()
	{
		RoundSnapshot none = Snapshots.active()
				.toBuilder()
				.doses(0)
				.build();
		Advice advice = advise(none);
		assertTrue(advice.isNoPotion());
		assertEquals(Step.CHOP, advice.getStep());
		assertEquals(EnumSet.of(Target.ROOTS), advice.getTargets());
		assertEquals(EnumSet.of(Target.CRATE_POTION, Target.HERB_ROOTS), advice.getOutlines());

		assertFalse(advise(Snapshots.active()).isNoPotion());
		assertFalse(advise(none.toBuilder()
				.food(1)
				.build()).isNoPotion());

		settings = settings.toBuilder()
				.dosesWanted(0)
				.build();
		assertFalse(advise(none).isNoPotion());
	}

	private Advice after(RoundSnapshot s, int ticks)
	{
		Advice advice = null;
		for (int i = 0; i < ticks; i++)
			advice = advise(s);

		return advice;
	}

	/** Old advice stays for a few ticks only; then the player is told, until the numbers are back. */
	@Test
	public void unreadableNumbersAreSaid()
	{
		RoundSnapshot fine = Snapshots.holding(200, 25, 0);
		RoundSnapshot noEnergy = fine.toBuilder()
				.phase(RoundPhase.UNKNOWN)
				.energy(-1)
				.build();
		RoundSnapshot noPoints = fine.toBuilder()
				.points(-1)
				.build();
		for (RoundSnapshot broken : new RoundSnapshot[] {noEnergy, noPoints})
		{
			advisor.reset();
			assertEquals(Step.FLETCH, advise(fine).getStep());
			assertEquals(Step.FLETCH, after(broken, 5).getStep());
			Advice told = advise(broken);
			assertEquals(Step.UNREADABLE, told.getStep());
			assertTrue(told.getTargets().isEmpty());
			assertEquals(Step.DRINK, advise(warm(broken, 20)).getStep());
			assertEquals(Step.FLETCH, advise(fine).getStep());
		}
	}

	/** The winning kindling is fed first when no potion trip fits, but never at the risk of freezing. */
	@Test
	public void theLastLoadGoesBeforeAPotionTrip()
	{
		RoundSnapshot s = warm(Snapshots.holding(450, 0, 2), 29).toBuilder()
				.freeSlots(0)
				.doses(0)
				.secondsLeft(10)
				.build();
		assertEquals(Step.FEED, advise(s).getStep());
		assertEquals(Step.GO_SAFE, advise(warm(s, 5)).getStep());
		assertEquals(Step.GO_SAFE, advise(s.toBuilder()
				.secondsLeft(100)
				.build()).getStep());
		assertEquals(Step.GO_SAFE, advise(s.toBuilder()
				.points(400)
				.build()).getStep());
		assertEquals(Step.DRINK, advise(s.toBuilder()
				.doses(1)
				.build()).getStep());
	}

	/** Only what 500 needs has to fit and be lived through, however much more is in the bag. */
	@Test
	public void spareFuelDoesNotSendAColdPlayerAway()
	{
		RoundSnapshot kindling = cold(450, 0, 10, 15);
		assertEquals(Step.FINISH, advise(kindling).getStep());

		advisor.reset();
		assertEquals("a potion trip still fits", Step.GO_SAFE, advise(kindling.toBuilder()
				.secondsLeft(30)
				.build()).getStep());

		advisor.reset();
		assertEquals("seven roots are enough", Step.FINISH, advise(warm(cold(430, 20, 0, 20), 40)).getStep());

		advisor.reset();
		assertEquals("one kindling and three roots", Step.FINISH, advise(cold(445, 12, 1, 12)).getStep());

		advisor.reset();
		assertEquals("too late even for those", Step.GO_SAFE, advise(warm(cold(430, 20, 0, 8), 40)).getStep());

		advisor.reset();
		assertEquals("too cold even for those", Step.GO_SAFE, advise(warm(cold(430, 20, 0, 20), 5)).getStep());
	}

	/** The time left and the way to the brazier change with every step, and must not turn the player round. */
	@Test
	public void feedingInSpiteOfTheColdIsKept()
	{
		RoundSnapshot far = cold(450, 0, 2, 20).toBuilder()
				.brazierDistance(6)
				.build();
		assertEquals(Step.FEED, advise(far).getStep());
		assertEquals(Step.FEED, advise(far.toBuilder()
				.brazierDistance(2)
				.build()).getStep());
		assertEquals("a longer estimate", Step.FEED, advise(far.toBuilder()
				.secondsLeft(100)
				.build()).getStep());
		assertEquals("no estimate", Step.FEED, advise(far.toBuilder()
				.secondsLeft(-1)
				.build()).getStep());
	}

	/** It ends when the cold can kill first, or when there is no longer a reason for it. */
	@Test
	public void feedingInSpiteOfTheColdEnds()
	{
		RoundSnapshot far = cold(450, 0, 2, 20).toBuilder()
				.brazierDistance(6)
				.build();
		RoundSnapshot near = far.toBuilder()
				.brazierDistance(2)
				.build();
		assertHoldEnds(far, near, warm(near, 5), Step.GO_SAFE);
		assertHoldEnds(far, near, near.toBuilder()
				.brazierDistance(30)
				.warmth(12)
				.build(), Step.GO_SAFE);
		assertHoldEnds(far, near, near.toBuilder()
				.points(500)
				.build(), Step.GO_SAFE);
		assertHoldEnds(far, near, near.toBuilder()
				.kindling(1)
				.freeSlots(24)
				.build(), Step.GO_SAFE);
		assertHoldEnds(far, near, near.toBuilder()
				.kindling(0)
				.freeSlots(25)
				.build(), Step.GO_SAFE);
		assertHoldEnds(far, near, near.toBuilder()
				.doses(1)
				.build(), Step.DRINK);
		assertHoldEnds(far, near, near.toBuilder()
				.food(1)
				.build(), Step.DRINK);

		advisor.reset();
		assertEquals(Step.FEED, advise(far).getStep());
		advise(near.toBuilder()
				.phase(RoundPhase.WAITING)
				.build());
		assertEquals("a new round starts afresh", Step.GO_SAFE, advise(near).getStep());
	}

	/** Feeding is held from the first tick to the second, and the third ends it for good. */
	private void assertHoldEnds(RoundSnapshot start, RoundSnapshot held, RoundSnapshot end, Step after)
	{
		advisor.reset();
		assertEquals(Step.FEED, advise(start).getStep());
		assertEquals(Step.FEED, advise(held).getStep());
		assertEquals(after, advise(end).getStep());
	}

	/** Below the low-warmth level with nothing to drink or eat. */
	private static RoundSnapshot cold(int points, int roots, int kindling, int seconds)
	{
		return warm(Snapshots.holding(points, roots, kindling), 29).toBuilder()
				.doses(0)
				.secondsLeft(seconds)
				.build();
	}

	/** The count goes down with every slot freed, until there is room for both parts of a potion. */
	@Test
	public void dropsUntilThereIsRoom()
	{
		RoundSnapshot cold = warm(Snapshots.holding(200, 25, 0), 20).toBuilder()
				.doses(0)
				.inSafeArea(true)
				.build();
		assertEquals("Drop 2 roots", advise(cold).getHint());
		assertEquals("Drop 1 root", advise(cold.toBuilder()
				.roots(24)
				.freeSlots(1)
				.build()).getHint());
		assertEquals(Step.GET, advise(cold.toBuilder()
				.roots(23)
				.freeSlots(2)
				.build()).getStep());
	}

	/** Below the goal too the count is what still fits. */
	@Test
	public void theChopCountFollowsTheTimeLeft()
	{
		RoundSnapshot s = Snapshots.holding(300, 0, 0);
		assertEquals("25 left", advise(s).getNumber());
		advisor.reset();
		assertEquals("3 left", advise(s.toBuilder()
				.secondsLeft(26)
				.build()).getNumber());
	}

	/** At the brazier the way to the roots and back counts, so no trip is started that cannot pay. */
	@Test
	public void noTripThatCannotPay()
	{
		RoundSnapshot s = Snapshots.holding(520, 0, 0)
				.toBuilder()
				.brazierDistance(1)
				.loadDistance(16)
				.build();
		assertEquals(Step.WAIT, advise(s.toBuilder()
				.secondsLeft(10)
				.build()).getStep());
		advisor.reset();
		check(s.toBuilder()
				.secondsLeft(13)
				.build(), Step.BURN, "Chop and burn", "1 left", Target.ROOTS);
	}

	/** Neither a tool nor a light is suggested once it cannot be done in time. */
	@Test
	public void noErrandsAtTheEnd()
	{
		RoundSnapshot join = Snapshots.holding(0, 0, 0)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.brazierDistance(16)
				.energy(2)
				.secondsLeft(4)
				.build();
		assertEquals(Step.WAIT, advise(join).getStep());
		assertEquals(Step.LIGHT, advise(join.toBuilder()
				.secondsLeft(60)
				.build()).getStep());

		advisor.reset();
		RoundSnapshot stuck = Snapshots.holding(25, 0, 25)
				.toBuilder()
				.myBrazier(BrazierState.UNLIT)
				.otherBrazierLit(false)
				.tinderbox(false)
				.build();
		assertEquals(Step.GET, advise(stuck).getStep());
		assertEquals(Step.WAIT_BRAZIER, advise(stuck.toBuilder()
				.secondsLeft(6)
				.build()).getStep());
	}

	/** Joining late, 20 fletched roots are enough; with lots of time the bag is filled. */
	@Test
	public void aSmallLoadWhenTimeIsShort()
	{
		RoundSnapshot join = Snapshots.holding(0, 0, 0)
				.toBuilder()
				.freeSlots(25)
				.secondsLeft(145)
				.build();
		assertEquals("20 left", advise(join).getNumber());
		assertEquals("25 left", advise(join.toBuilder()
				.secondsLeft(200)
				.build()).getNumber());
		check(Snapshots.holding(0, 20, 0)
				.toBuilder()
				.secondsLeft(110)
				.build(), Step.FLETCH, "Fletch", "20 left", Target.BAG_FLETCH);
		advisor.reset();
		assertEquals(Step.CHOP, advise(Snapshots.holding(0, 19, 0)
				.toBuilder()
				.activity(Activity.CHOPPING)
				.build()).getStep());
	}

	/** Every root is fletched, also after 500, for as long as there is time. */
	@Test
	public void keepFletching()
	{
		settings = settings.toBuilder()
				.goal(Goal.KEEP_FLETCHING)
				.build();
		check(Snapshots.holding(25, 25, 0), Step.FLETCH, "Fletch", "25 left", Target.BAG_FLETCH);
		check(Snapshots.holding(600, 25, 0), Step.FLETCH, "Fletch", "25 left", Target.BAG_FLETCH);
		check(Snapshots.holding(600, 0, 25), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		Advice chop = advise(Snapshots.holding(600, 0, 0));
		assertEquals("Chop", chop.getTitle());
		assertEquals(Tone.SECURED, chop.getTone());
	}

	/** No fletching and no knife wanted, even with one in the bag. */
	@Test
	public void neverFletch()
	{
		settings = settings.toBuilder()
				.goal(Goal.NEVER_FLETCH)
				.build();
		check(Snapshots.holding(25, 25, 0), Step.FEED, "Feed", "25 left", Target.MY_BRAZIER);
		Advice lobby = advise(Snapshots.active()
				.toBuilder()
				.phase(RoundPhase.WAITING)
				.knife(false)
				.build());
		assertEquals(Step.READY, lobby.getStep());
	}

	/** Making space says what for. */
	@Test
	public void makingSpaceSaysWhy()
	{
		Advice advice = advise(Snapshots.active()
				.toBuilder()
				.phase(RoundPhase.WAITING)
				.freeSlots(0)
				.knife(false)
				.build());
		assertEquals(Step.MAKE_SPACE, advice.getStep());
		assertEquals("Drop 1 for the knife", advice.getHint());
	}

	/** What the bag calls for is known while a warmth step goes before it. */
	@Test
	public void theBagStepIsKnownWhileCold()
	{
		Advice advice = advise(warm(Snapshots.holding(200, 0, 25), 10));
		assertEquals(Step.DRINK, advice.getStep());
		assertEquals(Step.FEED, advice.getBagStep());
	}
}
