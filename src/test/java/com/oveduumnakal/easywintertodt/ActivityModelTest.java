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

/** How chat, animations, movement and the bag become an activity. */
public class ActivityModelTest
{
	private static final String COLD = "The cold of the Wintertodt seeps into your bones.";

	private final ActivityModel model = new ActivityModel();

	private int roots = 10;
	private int kindling;
	private int free = 10;
	private int unfinished;
	private int doses;

	private Activity tick(Activity current, boolean moved)
	{
		model.tick(current, moved, roots, kindling, free, unfinished, doses);
		return model.activity();
	}

	private Activity quiet()
	{
		return tick(null, false);
	}

	@Test
	public void startsIdle()
	{
		assertEquals(Activity.IDLE, quiet());
		assertFalse(model.isInterrupted());
	}

	@Test
	public void gapBetweenTwoFeedsIsNotIdle()
	{
		tick(Activity.FEEDING, false);

		for (int i = 0; i < ActivityModel.GRACE_TICKS; i++)
			assertEquals(Activity.FEEDING, quiet());

		assertEquals(Activity.IDLE, quiet());
		assertFalse(model.isInterrupted());
	}

	@Test
	public void walkingReplacesTheAction()
	{
		tick(Activity.CHOPPING, false);

		assertEquals(Activity.MOVING, tick(null, true));
		assertEquals(Activity.IDLE, quiet());
	}

	@Test
	public void startingAnAnimationCounts()
	{
		model.animation(Activity.LIGHTING);

		assertEquals(Activity.LIGHTING, quiet());
	}

	@Test
	public void coldInterruptsFeedingAndIgnoresTheLeftoverAnimation()
	{
		tick(Activity.FEEDING, false);
		model.message(COLD);

		assertEquals(Activity.IDLE, tick(Activity.FEEDING, false));
		assertTrue(model.isInterrupted());
		assertEquals(Activity.IDLE, tick(Activity.FEEDING, false));
		assertFalse(model.isInterrupted());
		assertEquals(Activity.FEEDING, tick(Activity.FEEDING, false));
	}

	@Test
	public void clickingAgainRightAfterAnInterruptionCounts()
	{
		tick(Activity.FLETCHING, false);
		model.message(COLD);
		quiet();

		model.animation(Activity.FLETCHING);

		assertEquals(Activity.FLETCHING, quiet());
	}

	@Test
	public void coldDoesNotInterruptChopping()
	{
		tick(Activity.CHOPPING, false);
		model.message(COLD);

		assertEquals(Activity.CHOPPING, tick(Activity.CHOPPING, false));
		assertFalse(model.isInterrupted());
	}

	@Test
	public void coldWhileIdleIsNoInterruption()
	{
		quiet();
		model.message("The freezing cold attack of the Wintertodt's magic hits you.");
		quiet();

		assertFalse(model.isInterrupted());
	}

	@Test
	public void brazierGoingOutInterruptsOnlyFeeding()
	{
		tick(Activity.CHOPPING, false);
		model.message("The brazier has gone out.");
		tick(Activity.CHOPPING, false);
		assertFalse(model.isInterrupted());

		tick(Activity.FEEDING, false);
		model.message("The brazier has gone out.");
		quiet();
		assertTrue(model.isInterrupted());
	}

	@Test
	public void lightingEndsWithoutAnInterruption()
	{
		tick(Activity.LIGHTING, false);
		model.message("You light the brazier.");

		assertEquals(Activity.IDLE, tick(Activity.LIGHTING, false));
		assertFalse(model.isInterrupted());
	}

	@Test
	public void fletchMessageMeansFletching()
	{
		model.message("You carefully fletch the root into a bundle of kindling.");

		assertEquals(Activity.FLETCHING, quiet());
	}

	private void fletchWithoutKindling(int ticks)
	{
		for (int i = 0; i < ticks; i++)
		{
			assertEquals("tick " + i, Activity.FLETCHING, tick(Activity.FLETCHING, false));
			assertFalse(model.isInterrupted());
		}
	}

	/** Seen in game: a hit one tick before the click took effect, and then 8 ticks of fletching for nothing. */
	@Test
	public void fletchingThatMakesNothingIsAnInterruption()
	{
		quiet();
		model.message(COLD);
		quiet();
		model.animation(Activity.FLETCHING);
		fletchWithoutKindling(ActivityModel.STALL_TICKS + 1);

		assertEquals(Activity.IDLE, tick(Activity.FLETCHING, false));
		assertTrue(model.isInterrupted());
		for (int i = 0; i < 5; i++)
		{
			assertEquals("the animation playing on", Activity.IDLE, tick(Activity.FLETCHING, false));
			assertFalse(model.isInterrupted());
		}

		assertEquals(Activity.IDLE, quiet());
		model.animation(Activity.FLETCHING);
		assertEquals(Activity.FLETCHING, tick(Activity.FLETCHING, false));
	}

	@Test
	public void aKindlingEndsAStallThatWasNone()
	{
		fletchWithoutKindling(ActivityModel.STALL_TICKS + 1);
		assertEquals(Activity.IDLE, tick(Activity.FLETCHING, false));

		roots--;
		kindling++;
		model.message("You carefully fletch the root into a bundle of kindling.");
		assertEquals(Activity.FLETCHING, tick(Activity.FLETCHING, false));
	}

	@Test
	public void clickingAgainHalfwayThroughAFletchIsNoStall()
	{
		for (int i = 0; i < 4; i++)
		{
			fletchWithoutKindling(ActivityModel.STALL_TICKS);
			roots--;
			kindling++;
		}
	}

	/** The animation plays on while the player walks off to the brazier. */
	@Test
	public void walkingAwayFromFletchingIsNoStall()
	{
		fletchWithoutKindling(4);
		for (int i = 0; i < 6; i++)
		{
			tick(Activity.FLETCHING, true);
			assertFalse(model.isInterrupted());
		}

		fletchWithoutKindling(ActivityModel.STALL_TICKS);
	}

	@Test
	public void lastRootFletchedIsAnInterruption()
	{
		tick(Activity.FLETCHING, false);
		roots = 0;
		kindling = 10;

		assertEquals(Activity.IDLE, tick(Activity.FLETCHING, false));
		assertTrue(model.isInterrupted());
	}

	@Test
	public void fillingTheBagWhileChoppingIsAnInterruption()
	{
		tick(Activity.CHOPPING, false);
		free = 0;

		assertEquals(Activity.IDLE, tick(Activity.CHOPPING, false));
		assertTrue(model.isInterrupted());
	}

	@Test
	public void emptyingTheBagWhileFeedingIsAnInterruption()
	{
		roots = 1;
		tick(Activity.FEEDING, false);
		roots = 0;

		tick(Activity.FEEDING, false);

		assertTrue(model.isInterrupted());
	}

	@Test
	public void combiningAPotionIsMixing()
	{
		unfinished = 1;
		quiet();
		unfinished = 0;
		doses = 4;

		assertEquals(Activity.MIXING, quiet());
	}

	@Test
	public void resetForgetsTheBag()
	{
		tick(Activity.CHOPPING, false);
		model.reset();
		free = 0;

		assertEquals(Activity.CHOPPING, tick(Activity.CHOPPING, false));
		assertFalse(model.isInterrupted());
	}

	@Test
	public void drinkingInterruptsFletching()
	{
		doses = 4;
		tick(Activity.FLETCHING, false);
		doses = 3;

		assertEquals(Activity.IDLE, quiet());
		assertTrue(model.isInterrupted());
	}

	@Test
	public void takingAnItemWithNothingToFeedIsNotFeeding()
	{
		roots = 0;
		quiet();
		model.animation(Activity.FEEDING);

		assertEquals(Activity.IDLE, tick(Activity.FEEDING, false));
	}

	/** Seen in game: the chopping animation went on for a few ticks, but no root came until the next click. */
	@Test
	public void drinkingStopsChopping()
	{
		doses = 4;
		tick(Activity.CHOPPING, false);
		doses = 3;

		assertEquals(Activity.IDLE, quiet());
		assertTrue(model.isInterrupted());
	}
}
