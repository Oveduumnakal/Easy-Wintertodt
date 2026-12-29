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

/** Each cause comes up once, when it begins. */
public class AlertCausesTest
{
	private final AlertCauses causes = new AlertCauses();

	private boolean low(int warmth)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.warmth(warmth)
			.build();

		return causes.due(s, FaceFixtures.advice(Step.DRINK), false, 5)
			.contains(AlertCause.LOW_WARMTH);
	}

	private boolean fletched(Step step, int roots)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.roots(roots)
			.kindling(10)
			.build();

		return causes.due(s, FaceFixtures.advice(step), false, 5)
			.contains(AlertCause.FLETCHED_ENOUGH);
	}

	private boolean starting(int seconds, int lead)
	{
		return causes.due(FaceFixtures.waiting(seconds), FaceFixtures.advice(Step.READY), false, lead)
			.contains(AlertCause.ROUND_START);
	}

	@Test
	public void lowWarmthWarnsOncePerEpisode()
	{
		assertFalse(low(45));
		assertTrue(low(44));
		assertFalse(low(20));
		assertFalse(low(38));
		assertFalse(low(47));
		assertFalse(low(44));
		assertFalse(low(50));
		assertTrue(low(30));
	}

	@Test
	public void unknownWarmthNeitherWarnsNorEndsTheEpisode()
	{
		assertFalse(low(-1));
		assertTrue(low(20));
		assertFalse(low(-1));
		assertFalse(low(20));
	}

	@Test
	public void fletchedEnoughWhenFeedingTakesOver()
	{
		assertFalse(fletched(Step.FEED, 4));
		assertFalse(fletched(Step.FLETCH, 4));
		assertFalse(fletched(Step.FLETCH, 4));
		assertFalse(fletched(Step.HEAL, 4));
		assertTrue(fletched(Step.FEED, 4));
		assertFalse(fletched(Step.FEED, 4));
		assertFalse(fletched(Step.FLETCH, 4));
		assertFalse(fletched(Step.FLETCH, 4));
		assertTrue(fletched(Step.FINISH, 4));
	}

	@Test
	public void roundStartWarnsOnceAtTheChosenTime()
	{
		assertFalse(starting(30, 5));
		assertFalse(starting(6, 5));
		assertTrue(starting(5, 5));
		assertFalse(starting(4, 5));
		causes.due(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP), false, 5);
		assertTrue(starting(3, 5));
	}

	@Test
	public void roundStartCanBeTurnedOff()
	{
		assertFalse(starting(3, 0));
		assertFalse(starting(0, 5));
	}

	@Test
	public void aStopIsPassedOn()
	{
		assertEquals(1, causes.due(FaceFixtures.active(), FaceFixtures.advice(Step.CHOP), true, 5)
			.size());
	}

	@Test
	public void aDoseEndsTheEpisodeSoTheNextDropWarnsAgain()
	{
		assertTrue(low(16));
		assertFalse(low(46));
		assertTrue(low(13));
	}

	@Test
	public void fletchedEnoughAlsoWarnsAtAnUnusableBrazier()
	{
		fletched(Step.FLETCH, 12);
		fletched(Step.FLETCH, 11);
		assertTrue(fletched(Step.WAIT_BRAZIER, 10));
		assertFalse(fletched(Step.MOVE_BRAZIER, 10));
	}

	@Test
	public void oneTickOfFletchingWhileFeedingMakesNoSound()
	{
		assertFalse(fletched(Step.FEED, 10));
		assertFalse(fletched(Step.FLETCH, 10));
		assertFalse(fletched(Step.FEED, 9));
	}

	private boolean chopped(Step step, Activity activity)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.roots(20)
			.activity(activity)
			.build();

		return causes.due(s, FaceFixtures.advice(step), false, 5)
			.contains(AlertCause.CHOPPED_ENOUGH);
	}

	/** Near the end of a round the player is still chopping when the advice turns to feeding. */
	@Test
	public void stopChoppingSoundsOnceWhenTimeRunsOut()
	{
		assertFalse(chopped(Step.BURN, Activity.CHOPPING));
		assertTrue(chopped(Step.FINISH, Activity.CHOPPING));
		assertFalse(chopped(Step.FINISH, Activity.CHOPPING));
	}

	/** A full bag ends the chopping by itself, so the player is already idle. */
	@Test
	public void stopChoppingSoundsWhenTheBagIsFull()
	{
		assertFalse(chopped(Step.CHOP, Activity.CHOPPING));
		assertTrue(chopped(Step.FLETCH, Activity.IDLE));
	}

	@Test
	public void cuesAndOtherWorkAreNotTheEndOfChopping()
	{
		assertFalse(chopped(Step.CHOP, Activity.CHOPPING));
		assertFalse(chopped(Step.DRINK, Activity.CHOPPING));
		assertFalse(chopped(Step.CHOP, Activity.FEEDING));
		assertFalse(chopped(Step.FINISH, Activity.FEEDING));
	}

	private boolean noPotion(RoundPhase phase, boolean missing)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.phase(phase)
			.build();
		Advice a = FaceFixtures.advice(Step.CHOP)
			.toBuilder()
			.noPotion(missing)
			.build();

		return causes.due(s, a, false, 5)
			.contains(AlertCause.NO_POTION);
	}

	/** One sound when a round begins without a potion, and none for drinking the last dose during it. */
	@Test
	public void startingWithoutAPotionSoundsOnceARound()
	{
		assertFalse(noPotion(RoundPhase.WAITING, true));
		assertTrue(noPotion(RoundPhase.ACTIVE, true));
		assertFalse(noPotion(RoundPhase.ACTIVE, true));
		assertFalse(noPotion(RoundPhase.UNKNOWN, true));
		assertFalse(noPotion(RoundPhase.ACTIVE, true));
		assertFalse(noPotion(RoundPhase.WAITING, false));
		assertFalse(noPotion(RoundPhase.ACTIVE, false));
		assertFalse(noPotion(RoundPhase.ACTIVE, true));
		assertFalse(noPotion(RoundPhase.WAITING, true));
		assertTrue(noPotion(RoundPhase.ACTIVE, true));
	}

	private boolean choppedUnder(Step step, Step bagStep, Activity activity)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.activity(activity)
			.build();
		Advice a = FaceFixtures.advice(step)
			.toBuilder()
			.bagStep(bagStep)
			.build();

		return causes.due(s, a, false, 5)
			.contains(AlertCause.CHOPPED_ENOUGH);
	}

	/** A warmth step on top does not hold the sound back, and it never comes while feeding. */
	@Test
	public void stopChoppingSoundsUnderAWarmthStep()
	{
		assertFalse(choppedUnder(Step.GO_SAFE, Step.BURN, Activity.CHOPPING));
		assertTrue(choppedUnder(Step.GO_SAFE, Step.FINISH, Activity.CHOPPING));
		assertFalse(choppedUnder(Step.FINISH, Step.FINISH, Activity.IDLE));

		assertFalse(choppedUnder(Step.CHOP, Step.CHOP, Activity.CHOPPING));
		assertFalse(choppedUnder(Step.FINISH, Step.FINISH, Activity.FEEDING));
		assertFalse(choppedUnder(Step.FINISH, Step.FINISH, Activity.IDLE));
	}

	private boolean goal(RoundPhase phase, int points)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.phase(phase)
			.points(points)
			.build();

		return causes.due(s, FaceFixtures.advice(Step.FEED), false, 5)
			.contains(AlertCause.GOAL_REACHED);
	}

	/** Once when 500 is passed, and not when joining with it scored already. */
	@Test
	public void theGoalSoundsOnceARound()
	{
		assertFalse(goal(RoundPhase.ACTIVE, 490));
		assertTrue(goal(RoundPhase.ACTIVE, 515));
		assertFalse(goal(RoundPhase.ACTIVE, 540));
		assertFalse(goal(RoundPhase.WAITING, 540));
		assertFalse(goal(RoundPhase.ACTIVE, 600));
	}
}
