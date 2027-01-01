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

/** When a stop is worth a sound. */
public class IdleWatchTest
{
	private final IdleWatch watch = new IdleWatch();

	private boolean tick(RoundSnapshot s)
	{
		return watch.update(s, FaceFixtures.advice(Step.CHOP), false, 5);
	}

	private boolean interrupted(RoundSnapshot s)
	{
		return watch.update(s, FaceFixtures.advice(Step.FEED), true, 5);
	}

	private static RoundSnapshot doing(Activity activity, int roots, int kindling, int free)
	{
		return FaceFixtures.active()
			.toBuilder()
			.activity(activity)
			.roots(roots)
			.kindling(kindling)
			.freeSlots(free)
			.build();
	}

	private int firedOver(RoundSnapshot s, int ticks)
	{
		int fired = 0;
		for (int i = 0; i < ticks; i++)
			if (tick(s))
				fired++;

		return fired;
	}

	@Test
	public void quietForTheDelayFiresOnce()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 0, 0, 10);
		assertEquals(0, firedOver(idle, 4));
		assertFalse(watch.isStopped());
		assertTrue(tick(idle));
		assertTrue(watch.isStopped());
		assertEquals(0, firedOver(idle, 40));
	}

	@Test
	public void walkingAndBagChangesAreNotIdle()
	{
		assertEquals(0, firedOver(doing(Activity.MOVING, 0, 0, 10), 20));
		for (int free = 20; free > 1; free--)
		{
			assertFalse(tick(doing(Activity.IDLE, 25 - free, 0, free)));
			assertFalse(tick(doing(Activity.IDLE, 25 - free, 0, free)));
		}
	}

	@Test
	public void damageWhileChoppingStaysSilent()
	{
		tick(doing(Activity.CHOPPING, 3, 0, 10));
		assertFalse(interrupted(doing(Activity.CHOPPING, 3, 0, 10)));
		assertFalse(interrupted(doing(Activity.IDLE, 3, 0, 10)));
		assertFalse(watch.isStopped());
	}

	@Test
	public void interruptedFletchingFiresAtOnceAndOnlyOnce()
	{
		tick(doing(Activity.FLETCHING, 5, 3, 0));
		assertTrue(at(Step.FLETCH, doing(Activity.IDLE, 5, 3, 0), true));
		assertFalse(at(Step.FLETCH, doing(Activity.IDLE, 5, 3, 0), true));
		assertEquals(0, firedOver(doing(Activity.IDLE, 5, 3, 0), 20));
	}

	/** Seen in game: the sound for having fletched enough, and a hit one tick later. */
	@Test
	public void interruptedFletchingThatIsNoLongerNeededOnlyCountsWhenThePlayerStaysPut()
	{
		for (Step step : new Step[] {Step.FEED, Step.FINISH, Step.MOVE_BRAZIER})
		{
			watch.reset();
			at(Step.FLETCH, doing(Activity.FLETCHING, 9, 15, 0), false);
			at(step, doing(Activity.FLETCHING, 8, 16, 0), false);
			RoundSnapshot idle = doing(Activity.IDLE, 8, 16, 0);
			assertFalse(step + " interrupted", at(step, idle, true));
			for (int i = 0; i < 3; i++)
				assertFalse(step + " quiet " + i, at(step, idle, false));

			assertTrue(step + " still there", at(step, idle, false));
		}
	}

	@Test
	public void fletchingForNothingMoreIsNotCutShortByTheBrazierGoingOut()
	{
		at(Step.FLETCH, doing(Activity.FLETCHING, 9, 15, 0), false);
		at(Step.WAIT_BRAZIER, doing(Activity.FLETCHING, 8, 16, 0), false);
		assertFalse(at(Step.WAIT_BRAZIER, doing(Activity.IDLE, 8, 16, 0), true));
		assertTrue("it can be used again", at(Step.FEED, doing(Activity.IDLE, 8, 16, 0), false));
	}

	/** A warmth step on top changes nothing about the fletching underneath. */
	@Test
	public void interruptedFletchingUnderAWarmthStepStillFiresAtOnce()
	{
		at(Step.FLETCH, doing(Activity.FLETCHING, 9, 15, 0), false);
		assertTrue(at(Step.DRINK, doing(Activity.IDLE, 9, 15, 0), true));
	}

	@Test
	public void interruptedFeedingWithALingeringAnimationIsOneStop()
	{
		tick(doing(Activity.FEEDING, 5, 0, 20));
		assertTrue(interrupted(doing(Activity.FEEDING, 5, 0, 20)));
		assertFalse(tick(doing(Activity.FEEDING, 5, 0, 20)));
		assertTrue(watch.isStopped());
		assertEquals(0, firedOver(doing(Activity.IDLE, 5, 0, 20), 20));
	}

	@Test
	public void goingAgainClearsTheStopAndTheNextOneCounts()
	{
		tick(doing(Activity.FEEDING, 5, 0, 20));
		interrupted(doing(Activity.IDLE, 5, 0, 20));
		assertFalse(tick(doing(Activity.FEEDING, 5, 0, 20)));
		assertFalse(watch.isStopped());
		assertTrue(interrupted(doing(Activity.IDLE, 5, 0, 20)));
	}

	@Test
	public void fullBagWhileChoppingFiresAtOnce()
	{
		tick(doing(Activity.CHOPPING, 24, 0, 1));
		assertTrue(tick(doing(Activity.CHOPPING, 25, 0, 0)));
		assertFalse(tick(doing(Activity.CHOPPING, 25, 0, 0)));
		assertTrue(watch.isStopped());
	}

	@Test
	public void lastRootFletchedFiresAtOnce()
	{
		tick(doing(Activity.FLETCHING, 1, 9, 0));
		assertTrue(tick(doing(Activity.IDLE, 0, 10, 0)));
	}

	@Test
	public void lastItemFedFiresAtOnce()
	{
		tick(doing(Activity.FEEDING, 0, 1, 24));
		assertTrue(tick(doing(Activity.IDLE, 0, 0, 25)));
	}

	@Test
	public void silentBetweenRoundsAndWhileWaitingOnPurpose()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 0, 0, 10);
		assertEquals(0, firedOver(FaceFixtures.waiting(30), 30));
		for (Step step : new Step[] {Step.WAIT, Step.WAIT_BRAZIER, Step.UNREADABLE, Step.OUTSIDE})
			for (int i = 0; i < 20; i++)
				assertFalse(watch.update(idle, FaceFixtures.advice(step), false, 5));

		assertFalse(watch.isStopped());
	}

	@Test
	public void anUnreadableTickNeitherCountsNorRearms()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 0, 0, 10);
		assertEquals(1, firedOver(idle, 6));
		assertFalse(tick(idle.toBuilder()
			.phase(RoundPhase.UNKNOWN)
			.build()));
		assertTrue(watch.isStopped());
		assertEquals(0, firedOver(idle, 20));
	}

	private boolean at(Step step, RoundSnapshot s, boolean interrupted)
	{
		return watch.update(s, FaceFixtures.advice(step), interrupted, 5);
	}

	/** The brazier going out ends the feeding: one sound then, one when it can be used again. */
	@Test
	public void waitingForTheBrazierBeginsAndEndsWithASound()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 0, 9, 10);
		assertFalse(at(Step.FEED, doing(Activity.FEEDING, 0, 9, 10), false));
		assertFalse("out a tick before the message", at(Step.WAIT_BRAZIER, doing(Activity.FEEDING, 0, 9, 10), false));
		assertTrue(at(Step.WAIT_BRAZIER, idle, true));
		for (int i = 0; i < 20; i++)
			assertFalse(at(Step.WAIT_BRAZIER, idle, false));

		assertFalse(watch.isStopped());
		assertTrue(at(Step.FEED, idle, false));
		assertTrue(watch.isStopped());
		assertFalse(at(Step.FEED, idle, false));
	}

	/** With fuel in the bag there is always a next click after lighting, so the sound comes sooner. */
	@Test
	public void lightingIsFollowedByAShortDelay()
	{
		at(Step.RELIGHT, doing(Activity.LIGHTING, 0, 9, 10), false);
		for (int i = 0; i < 3; i++)
			assertFalse(at(Step.FEED, doing(Activity.IDLE, 0, 9, 10), false));

		assertTrue(at(Step.FEED, doing(Activity.IDLE, 0, 9, 10), false));
	}

	/** As logged: the fixed brazier was out for a while, then lit, and feeding went on a tick or two later. */
	@Test
	public void theWaitForALitBrazierIsNotHeldAgainstThePlayer()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 2, 7, 15);
		at(Step.REPAIR, doing(Activity.REPAIRING, 2, 7, 15), false);
		at(Step.RELIGHT, doing(Activity.REPAIRING, 2, 7, 15), false);
		for (int i = 0; i < 3; i++)
			assertFalse(at(Step.RELIGHT, idle, false));

		for (int i = 0; i < 3; i++)
			assertFalse("lit", at(Step.FEED, idle, false));

		assertTrue(at(Step.FEED, idle, false));
	}

	/** Being told to light it and doing nothing is still a stop. */
	@Test
	public void leavingTheBrazierOutStillSounds()
	{
		RoundSnapshot idle = doing(Activity.IDLE, 2, 7, 15);
		at(Step.REPAIR, doing(Activity.REPAIRING, 2, 7, 15), false);
		at(Step.RELIGHT, doing(Activity.REPAIRING, 2, 7, 15), false);
		for (int i = 0; i < 3; i++)
			assertFalse(at(Step.RELIGHT, idle, false));

		assertTrue(at(Step.RELIGHT, idle, false));
	}

	/**
	 * Plays an action whose animation is seen for five ticks and then ends by itself, and gives the ticks from its last
	 * sign to the sound.
	 */
	private int soundAfter(Activity action, int delay)
	{
		ActivityModel model = new ActivityModel();
		for (int i = 1; i <= 30; i++)
		{
			model.tick(i <= 5 ? action : null, false, 9, 3, 5, 0, 4);
			RoundSnapshot s = doing(model.activity(), 9, 3, 5)
				.toBuilder()
				.lapsedTicks(model.lapsedTicks())
				.build();
			if (watch.update(s, FaceFixtures.advice(Step.FEED), model.isInterrupted(), delay))
				return i - 5;
		}

		return -1;
	}

	@Test
	public void theDelayCountsFromTheLastSignOfTheAction()
	{
		for (int delay : new int[] {4, 5, 6, 12})
		{
			watch.reset();
			assertEquals("delay " + delay, delay, soundAfter(Activity.FEEDING, delay));
		}

		watch.reset();
		assertEquals("lit, with something to feed", 4, soundAfter(Activity.LIGHTING, 9));
	}

	/** Fletching shows itself once in three ticks, so the gaps are no stop. */
	@Test
	public void thePausesBetweenFletchesStaySilent()
	{
		ActivityModel model = new ActivityModel();
		for (int i = 0; i < 60; i++)
		{
			model.tick(i % 3 == 0 ? Activity.FLETCHING : null, false, 30 - i / 3, i / 3, 0, 0, 4);
			RoundSnapshot s = doing(model.activity(), 30 - i / 3, i / 3, 0)
				.toBuilder()
				.lapsedTicks(model.lapsedTicks())
				.build();
			assertFalse("tick " + i, watch.update(s, FaceFixtures.advice(Step.FLETCH), model.isInterrupted(), 4));
		}
	}

	/** A bag change while the action is still held counts as a sign of its own. */
	@Test
	public void aBagChangeDuringTheGraceStartsTheDelayAgain()
	{
		RoundSnapshot held = doing(Activity.CHOPPING, 3, 0, 10);
		for (int i = 0; i < 3; i++)
			assertFalse(tick(held));

		RoundSnapshot changed = doing(Activity.CHOPPING, 4, 0, 9);
		assertFalse(tick(changed));
		assertFalse(tick(changed));
		assertFalse(tick(doing(Activity.IDLE, 4, 0, 9)
			.toBuilder()
			.lapsedTicks(4)
			.build()));
		assertFalse(tick(doing(Activity.IDLE, 4, 0, 9)));
		assertFalse(tick(doing(Activity.IDLE, 4, 0, 9)));
		assertTrue(tick(doing(Activity.IDLE, 4, 0, 9)));
	}
}
