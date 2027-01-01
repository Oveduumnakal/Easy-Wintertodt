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
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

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
		assertTrue("15 lower again", low(20));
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

	private boolean lowAt(RoundPhase phase, Tone tone, int warmth, int level)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.phase(phase)
			.warmth(warmth)
			.build();
		Advice a = FaceFixtures.advice(Step.DRINK)
			.toBuilder()
			.tone(tone)
			.lowWarmthLevel(level)
			.build();

		return causes.due(s, a, false, 5)
			.contains(AlertCause.LOW_WARMTH);
	}

	/** The warmths, of a run of ticks, at which the danger sound played. */
	private List<Integer> warnings(int... warmths)
	{
		List<Integer> heard = new ArrayList<>();
		for (int warmth : warmths)
			if (lowAt(RoundPhase.ACTIVE, Tone.DANGER, warmth, 70))
				heard.add(warmth);

		return heard;
	}

	@Test
	public void warmthFallingOnSoundsOncePerFallOfFifteen()
	{
		assertEquals(Arrays.asList(68, 52, 34, 19, 4),
			warnings(75, 68, 61, 54, 52, 45, 38, 34, 20, 19, 18, 12, 4, 3, 1, 0));
	}

	@Test
	public void aDoseThatIsNotEnoughIsFollowedByAnotherWarning()
	{
		assertEquals(Arrays.asList(35), warnings(80, 35, 30, 25, 21));
		assertEquals(Collections.emptyList(), warnings(51, 65, 58, 51));
		assertEquals(Arrays.asList(50), warnings(50));
		assertEquals(Collections.emptyList(), warnings(44, 36));
	}

	@Test
	public void recoveredWarmthIsSilentUntilItFallsBelowTheLevelAgain()
	{
		assertEquals(Arrays.asList(60), warnings(60));
		assertEquals(Collections.emptyList(), warnings(90, 85, 76, 71));
		assertEquals(Arrays.asList(69), warnings(69));
	}

	@Test
	public void coldWithTheDisplayUnreadableSoundsOnceWithTheCard()
	{
		assertFalse(lowAt(RoundPhase.ACTIVE, Tone.ACTION, 60, 40));
		assertFalse("the card does not say so yet", lowAt(RoundPhase.UNKNOWN, Tone.ACTION, 30, 40));
		assertTrue(lowAt(RoundPhase.UNKNOWN, Tone.DANGER, 30, 40));
		assertFalse(lowAt(RoundPhase.UNKNOWN, Tone.DANGER, 30, 40));
		assertFalse("the display is back", lowAt(RoundPhase.ACTIVE, Tone.DANGER, 30, 40));
		assertTrue("and on falling", lowAt(RoundPhase.UNKNOWN, Tone.DANGER, 15, 40));
		assertFalse("outside", lowAt(RoundPhase.OUTSIDE, Tone.DANGER, 15, 40));
		assertFalse("lobby", lowAt(RoundPhase.WAITING, Tone.DANGER, 15, 40));
	}

	/** Feeds, then a root dropped, then the real last feed; the points are the game's and arrive a tick late. */
	@Test
	public void aDroppedRootDoesNotPlayTheGoalAndTheRealOnePlaysIt()
	{
		PointsLag lag = new PointsLag();
		int[][] ticks = {{480, 6}, {480, 5}, {490, 5}, {490, 4}, {490, 4}, {490, 3}, {500, 3}, {500, 3}};
		List<Integer> heard = new ArrayList<>();
		for (int i = 0; i < ticks.length; i++)
		{
			RoundSnapshot settled = lag.settle(Snapshots.holding(ticks[i][0], ticks[i][1], 0)
				.toBuilder()
				.tick(100 + i)
				.activity(Activity.FEEDING)
				.build());
			if (causes.due(settled, FaceFixtures.advice(Step.FEED), false, 5)
					.contains(AlertCause.GOAL_REACHED))
				heard.add(i);
		}

		assertEquals(Arrays.asList(6), heard);
	}

	@Test
	public void theGoalPassedOnAnUnreadableTickStillSounds()
	{
		assertFalse(goal(RoundPhase.ACTIVE, 490));
		assertFalse(goal(RoundPhase.UNKNOWN, -1));
		assertFalse(goal(RoundPhase.ACTIVE, -1));
		assertTrue(goal(RoundPhase.ACTIVE, 510));
		assertFalse(goal(RoundPhase.ACTIVE, 510));
	}

	private boolean emptied(Step step, Activity activity, int roots)
	{
		RoundSnapshot s = FaceFixtures.active()
			.toBuilder()
			.activity(activity)
			.roots(roots)
			.kindling(0)
			.build();

		return causes.due(s, FaceFixtures.advice(step), false, 5)
			.contains(AlertCause.BAG_EMPTY);
	}

	@Test
	public void feedingTheLastRootComesUpOnce()
	{
		for (Step next : new Step[] {Step.CHOP, Step.BURN})
		{
			assertFalse(emptied(Step.FEED, Activity.FEEDING, 2));
			assertFalse(emptied(Step.FEED, Activity.IDLE, 1));
			assertTrue(emptied(next, Activity.IDLE, 0));
			assertFalse(emptied(next, Activity.IDLE, 0));
		}
	}

	@Test
	public void anEmptyBagIsSilentAtTheEndAndWithoutFeeding()
	{
		emptied(Step.FINISH, Activity.FEEDING, 1);
		assertFalse("the round is ending", emptied(Step.WAIT, Activity.IDLE, 0));
		emptied(Step.FEED, Activity.FEEDING, 2);
		emptied(Step.FEED, Activity.MOVING, 1);
		assertFalse("dropped on the way", emptied(Step.CHOP, Activity.IDLE, 0));
	}

	/** The same tick is also a stop, and the sound is the one for a step done, also with "Important only". */
	@Test
	public void anEmptyBagSoundsAsAStepDone()
	{
		Set<AlertCause> both = EnumSet.of(AlertCause.BAG_EMPTY, AlertCause.IDLE);
		assertEquals(AlertCause.BAG_EMPTY, AlertPicker.pick(both, SoundLevel.ALL));
		assertEquals(AlertCause.BAG_EMPTY, AlertPicker.pick(both, SoundLevel.IMPORTANT));
		assertEquals(Alert.STEP_DONE, AlertCause.BAG_EMPTY.alert());
	}
}
