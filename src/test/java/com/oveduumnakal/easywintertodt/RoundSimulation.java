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

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * A small made-up round in which the player does exactly what the advice says, one game tick at a time. It checks on
 * every tick the promises that must hold whatever happens.
 */
final class RoundSimulation
{
	/** Where the simulated player stands, with its distance to the brazier. */
	private enum Place
	{
		/** Beside the brazier. */
		BRAZIER(1),

		/** At the bruma roots. */
		ROOTS(4),

		/** At the crates. */
		CRATES(8),

		/** In the safe area. */
		SAFE(12);

		private final int distance;

		Place(int distance)
		{
			this.distance = distance;
		}
	}

	private static final int CHOP_TICKS = 3;
	private static final int FLETCH_TICKS = 4;
	private static final int FAST_FLETCH_TICKS = 3;
	private static final int SHORT_TICKS = 3;

	/** The facts from here to the brazier may be set by a scenario before running. */
	int points;
	int roots;
	int kindling;
	int junk;
	int slots = 25;
	int doses = 4;
	int warmth = 100;
	int energyStart = 100;
	int ticksPerPercent = 5;
	boolean axe = true;
	boolean knife = true;
	boolean hammer = true;
	boolean tinderbox = true;
	boolean fletchingKnife;
	boolean mayKindleFirst = true;
	BrazierState brazier = BrazierState.UNLIT;

	/** Random trouble: hits, broken braziers, downed pyromancers and unreadable ticks, with a jittering estimate. */
	boolean chaos;

	/** An estimate that is up to 3 seconds out either way, differently every tick. */
	boolean jitter;

	/** How the round went. */
	int fletches;
	int fed;
	final List<Step> steps = new ArrayList<>();
	boolean everXpOnly;

	/** "XP only" was settled with a knife in the bag, so nothing may take it back. */
	private boolean xpOnlyForGood;

	private final Random random;
	private final StepAdvisor advisor = new StepAdvisor();
	private final RoundForecast forecast = new RoundForecast();
	private final AdvisorSettings settings = Snapshots.settings();
	private Place place = Place.BRAZIER;
	private int unfinished;
	private int herbs;
	private boolean pyromancerDown;
	private int pyromancerBack;
	private int walkLeft;
	private Place walkingTo;
	private String doing = "";
	private int progress;
	private boolean fletchedLast;

	RoundSimulation(long seed)
	{
		random = new Random(seed);
	}

	/** Plays until the energy is gone. */
	void play()
	{
		double energy = energyStart;
		Advice previous = null;
		for (int tick = 1; energy > 0 && tick < 3000; tick++)
		{
			if (chaos)
				trouble(tick);

			forecast.sample(tick, (int) Math.ceil(energy), brazier == BrazierState.LIT ? 4 : 3);
			RoundSnapshot snapshot = snapshot(tick, (int) Math.ceil(energy));
			Advice advice = advisor.advise(snapshot, settings);
			check(previous, advice, snapshot);
			previous = advice;
			steps.add(advice.getStep());
			act(advice);
			energy -= 1.0 / ticksPerPercent;
		}
	}

	/** Returns the fuel still in the bag. */
	int fuel()
	{
		return roots + kindling;
	}

	private void check(Advice previous, Advice advice, RoundSnapshot snapshot)
	{
		assertTrue(advice.getTitle().length() <= 16);
		if (previous == null || snapshot.getPhase() == RoundPhase.UNKNOWN)
			return;

		if (previous.isProcessing() && fuel() > 0)
		{
			Step step = advice.getStep();
			assertFalse("flipped back to gathering", step == Step.CHOP || step == Step.BURN || step == Step.LIGHT);
			assertTrue("stopped processing with fuel held", advice.isProcessing());
		}

		if (xpOnlyForGood)
			assertTrue("XP only was taken back", advice.isXpOnly());

		if (previous.isXpOnly() && !advice.isXpOnly())
			assertTrue("XP only was taken back without a knife", snapshot.isKnife());

		xpOnlyForGood |= advice.isXpOnly() && snapshot.isKnife();
		everXpOnly |= advice.isXpOnly();
		int size = steps.size();
		if (!chaos && size >= 2
				&& advice.getStep() == steps.get(size - 2)
				&& advice.getStep() != steps.get(size - 1))
			fail("flicker " + steps.subList(Math.max(0, size - 4), size) + " " + advice.getStep());
	}

	private RoundSnapshot snapshot(int tick, int energy)
	{
		int seconds = forecast.secondsLeft();
		if ((chaos || jitter) && seconds >= 0)
			seconds = Math.max(0, seconds + random.nextInt(7) - 3);

		boolean unreadable = chaos && random.nextInt(50) == 0;
		Place where = walkLeft > 0 ? walkingTo : place;
		return RoundSnapshot.builder()
				.tick(tick)
				.phase(unreadable && random.nextBoolean() ? RoundPhase.UNKNOWN : RoundPhase.ACTIVE)
				.points(unreadable ? -1 : points)
				.energy(energy)
				.warmth(unreadable ? -1 : warmth)
				.roots(roots)
				.kindling(kindling)
				.freeSlots(Math.max(0, slots - roots - kindling - junk))
				.doses(doses)
				.unfinishedPotions(unfinished)
				.herbs(herbs)
				.axe(axe)
				.knife(knife)
				.hammer(hammer)
				.tinderbox(tinderbox)
				.fletchingKnife(fletchingKnife)
				.warmItems(1)
				.firemakingLevel(81)
				.myBrazier(brazier)
				.myPyromancerDown(pyromancerDown)
				.litBraziers(brazier == BrazierState.LIT ? 4 : 3)
				.otherBrazierLit(true)
				.brazierDistance(where.distance)
				.inCorner(where == Place.BRAZIER || where == Place.ROOTS)
				.inSafeArea(walkLeft == 0 && place == Place.SAFE)
				.activity(walkLeft > 0 ? Activity.MOVING : Activity.IDLE)
				.secondsLeft(seconds)
				.forecastMeasured(forecast.isMeasured())
				.build();
	}

	private void trouble(int tick)
	{
		if (random.nextInt(25) == 0)
		{
			warmth = Math.max(1, warmth - 15);
			progress = 0;
		}

		if (brazier == BrazierState.LIT && random.nextInt(70) == 0)
		{
			brazier = random.nextBoolean() ? BrazierState.BROKEN : BrazierState.UNLIT;
			if (random.nextBoolean())
			{
				pyromancerDown = true;
				pyromancerBack = tick + 10 + random.nextInt(40);
			}
		}

		if (pyromancerDown && tick >= pyromancerBack)
			pyromancerDown = false;

		if (brazier != BrazierState.LIT && !pyromancerDown && random.nextInt(60) == 0)
			brazier = BrazierState.LIT;
	}

	private void act(Advice advice)
	{
		Step step = advice.getStep();
		String next = step + " " + advice.getTargets();
		if (!next.equals(doing))
		{
			doing = next;
			progress = 0;
		}

		Place needed = placeFor(advice);
		if (needed != null && needed != place)
		{
			if (walkingTo != needed || walkLeft == 0)
			{
				walkingTo = needed;
				walkLeft = Math.max(2, Math.abs(needed.distance - place.distance));
			}

			if (--walkLeft == 0)
				place = needed;

			return;
		}

		walkLeft = 0;
		if (step == Step.CHOP || step == Step.BURN)
		{
			if (take(CHOP_TICKS) && roots + kindling + junk < slots)
				roots++;
		}
		else if (step == Step.FLETCH)
		{
			fletch();
		}
		else if (step == Step.FEED || step == Step.FINISH)
		{
			feed();
		}
		else if (take(SHORT_TICKS))
		{
			shortAction(advice);
		}

		if (step != Step.FLETCH)
			fletchedLast = false;
	}

	private Place placeFor(Advice advice)
	{
		switch (advice.getStep())
		{
			case CHOP:
			case BURN:
				return Place.ROOTS;
			case FLETCH:
				return place == Place.SAFE ? Place.ROOTS : null;
			case LIGHT:
			case FEED:
			case FINISH:
			case GO_BRAZIER:
			case WAIT_BRAZIER:
			case MOVE_BRAZIER:
			case HEAL:
			case REPAIR:
			case RELIGHT:
				return Place.BRAZIER;
			case GO_SAFE:
				return Place.SAFE;
			case GET:
				if (advice.getTargets().contains(Target.BAG_MIX))
					return null;

				boolean potion = advice.getTargets().contains(Target.CRATE_POTION)
						|| advice.getTargets().contains(Target.HERB_ROOTS);
				return potion ? Place.SAFE : Place.CRATES;
			default:
				return null;
		}
	}

	/** Spends one tick on an action of this length and says whether it has just finished. */
	private boolean take(int ticks)
	{
		if (++progress < ticks)
			return false;

		progress = 0;
		return true;
	}

	private void fletch()
	{
		int ticks = fletchingKnife && fletchedLast ? FAST_FLETCH_TICKS : FLETCH_TICKS;
		if (!take(ticks) || roots == 0)
			return;

		assertTrue("fletched without a knife", knife);
		assertTrue("wasted fletch at " + points + " with " + roots + " and " + kindling,
				points + FletchPlan.bagPoints(roots, kindling) < FletchPlan.GOAL);
		roots--;
		kindling++;
		fletches++;
		fletchedLast = true;
	}

	private void feed()
	{
		if (!take(SHORT_TICKS) || brazier != BrazierState.LIT || fuel() == 0)
			return;

		if (kindling > 0 && (mayKindleFirst || roots == 0))
		{
			kindling--;
			points += FletchPlan.KINDLING;
		}
		else
		{
			roots--;
			points += FletchPlan.ROOT;
		}

		fed++;
	}

	private void shortAction(Advice advice)
	{
		switch (advice.getStep())
		{
			case LIGHT:
			case RELIGHT:
				brazier = BrazierState.LIT;
				points += 25;
				break;
			case REPAIR:
				brazier = BrazierState.UNLIT;
				points += 25;
				break;
			case HEAL:
				doses--;
				pyromancerDown = false;
				points += 75;
				break;
			case DRINK:
				doses--;
				warmth = Math.min(100, warmth + 30);
				break;
			case MOVE_BRAZIER:
				brazier = BrazierState.LIT;
				pyromancerDown = false;
				break;
			case MAKE_SPACE:
				if (junk > 0)
					junk--;
				else if (roots > 0)
					roots--;
				else
					kindling--;

				break;
			case GET:
				get(advice);
				break;
			default:
				break;
		}
	}

	private void get(Advice advice)
	{
		if (advice.getTargets().contains(Target.BAG_MIX))
		{
			unfinished--;
			herbs--;
			doses += 4;
		}
		else if (advice.getTargets().contains(Target.CRATE_POTION))
		{
			unfinished++;
		}
		else if (advice.getTargets().contains(Target.HERB_ROOTS))
		{
			herbs++;
		}
		else if (advice.getTargets().contains(Target.CRATE_AXE))
		{
			axe = true;
		}
		else if (advice.getTargets().contains(Target.CRATE_KNIFE))
		{
			knife = true;
		}
		else if (advice.getTargets().contains(Target.CRATE_TINDERBOX))
		{
			tinderbox = true;
		}
		else if (advice.getTargets().contains(Target.CRATE_HAMMER))
		{
			hammer = true;
		}
	}
}
