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

/** Works out which alert causes are new this tick, so that each is reported once and not for as long as it lasts. */
final class AlertCauses
{
	/** How far warmth must fall below the last warning's, while still low, for another one. */
	private static final int FALL_AGAIN = 15;

	private boolean low;

	/** The warmth at the last warning, lifted by whatever has warmed the player since. */
	private int warnedAt;

	private int lastWarmth = -1;

	private int fletchTicks;

	private boolean fletching;

	private boolean chopping;

	private boolean feeding;

	private int lastFuel;

	private boolean startSounded;

	private boolean potionChecked;

	private int lastPoints = -1;

	/**
	 * Takes one tick's facts.
	 *
	 * @param s the tick's facts
	 * @param a what the player is being told to do
	 * @param idleNow a stop began this tick
	 * @param startSeconds how long before a round to warn; 0 for never
	 * @return the causes that came up this tick
	 */
	Set<AlertCause> due(RoundSnapshot s, Advice a, boolean idleNow, int startSeconds)
	{
		Set<AlertCause> due = EnumSet.noneOf(AlertCause.class);
		if (lowWarmthBegan(s, a))
			due.add(AlertCause.LOW_WARMTH);

		if (beganWithoutPotion(s, a))
			due.add(AlertCause.NO_POTION);

		if (goalReached(s))
			due.add(AlertCause.GOAL_REACHED);

		if (fletchingEnded(s, a))
			due.add(AlertCause.FLETCHED_ENOUGH);

		if (choppingEnded(s, a))
			due.add(AlertCause.CHOPPED_ENOUGH);

		if (bagEmptied(s, a))
			due.add(AlertCause.BAG_EMPTY);

		if (roundNearlyStarting(s, startSeconds))
			due.add(AlertCause.ROUND_START);

		if (idleNow)
			due.add(AlertCause.IDLE);

		return due;
	}

	/** Forgets everything, so each cause can come up again. */
	void reset()
	{
		low = false;
		lastWarmth = -1;
		fletching = false;
		fletchTicks = 0;
		chopping = false;
		feeding = false;
		lastFuel = 0;
		startSounded = false;
		potionChecked = false;
		lastPoints = -1;
	}

	/**
	 * Only the points the game shows count, not those still on their way. Joining a round with the goal already scored
	 * makes no sound.
	 */
	private boolean goalReached(RoundSnapshot s)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE)
		{
			lastPoints = -1;
			return false;
		}

		if (s.getPoints() < 0)
			return false;

		int points = s.getPoints() - s.getPointsOnTheWay();
		boolean reached = lastPoints >= 0 && lastPoints < FletchPlan.GOAL && points >= FletchPlan.GOAL;
		lastPoints = points;

		return reached;
	}

	/** What the bag calls for, whatever goes before it, so a warmth or heal step never holds a sound back. */
	private static Step bagStep(Advice a)
	{
		return a.getBagStep() == null ? a.getStep() : a.getBagStep();
	}

	/**
	 * Looked at once a round, so drinking the last dose later on makes no sound, and neither does walking in as the
	 * round ends.
	 */
	private boolean beganWithoutPotion(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		boolean first = !potionChecked;
		potionChecked = s.getPhase() == RoundPhase.ACTIVE;

		return potionChecked && first && a.isNoPotion() && bagStep(a) != Step.WAIT;
	}

	private boolean lowWarmthBegan(RoundSnapshot s, Advice a)
	{
		boolean unreadable = s.getPhase() == RoundPhase.UNKNOWN;
		if (!unreadable && s.getPhase() != RoundPhase.ACTIVE)
		{
			low = false;
			lastWarmth = -1;
			return false;
		}

		int warmth = s.getWarmth();
		int level = a.getLowWarmthLevel();
		if (warmth < 0 || level <= 0)
			return false;

		int before = lastWarmth;
		lastWarmth = warmth;
		boolean told = !unreadable || a.getTone() == Tone.DANGER;
		if (!low)
		{
			low = told && warmth < level;
			warnedAt = warmth;
			return low;
		}

		low = !WarmthLevel.recovered(before, warmth, level);
		warnedAt = Math.max(warnedAt, warmth);
		if (!low || !told || warnedAt - warmth < FALL_AGAIN)
			return false;

		warnedAt = warmth;

		return true;
	}

	/** Fletching counts from its second tick on, so one tick of points lagging behind the bag makes no sound. */
	private boolean fletchingEnded(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE || s.getRoots() + s.getKindling() == 0
			|| s.getActivity() == Activity.FEEDING)
		{
			fletching = false;
			fletchTicks = 0;
			return false;
		}

		if (bagStep(a) == Step.FLETCH)
		{
			fletchTicks++;
			fletching |= fletchTicks > 1;
			return false;
		}

		fletchTicks = 0;
		if (!fletching || !isDoneFletching(bagStep(a)))
			return false;

		fletching = false;

		return true;
	}

	/** Chopping is over when the player was chopping as told and the advice moves on to dealing with the bag. */
	private boolean choppingEnded(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE || s.getActivity() == Activity.FEEDING)
		{
			chopping = false;
			return false;
		}

		Step step = bagStep(a);
		if (step == Step.CHOP || step == Step.BURN)
		{
			if (s.getActivity() == Activity.CHOPPING)
				chopping = true;
			else if (s.getActivity() == Activity.FLETCHING)
				chopping = false;

			return false;
		}

		if (!chopping || !isAfterChopping(step))
			return false;

		chopping = false;

		return true;
	}

	/** The last root or kindling was fed and the advice is to chop more, unlike at the end of a round. */
	private boolean bagEmptied(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE)
		{
			feeding = false;
			lastFuel = 0;
			return false;
		}

		if (s.getActivity() == Activity.FEEDING)
			feeding = true;
		else if (s.getActivity() != null && s.getActivity() != Activity.IDLE)
			feeding = false;

		int fuel = s.getRoots() + s.getKindling();
		boolean emptied = feeding && lastFuel > 0 && fuel == 0;
		lastFuel = fuel;
		Step step = bagStep(a);

		return emptied && (step == Step.CHOP || step == Step.BURN);
	}

	/** Whether a step follows chopping, unlike a cue that only interrupts it. */
	private static boolean isAfterChopping(Step step)
	{
		return step == Step.FLETCH || step == Step.WAIT || step == Step.REPAIR || step == Step.RELIGHT
			|| isDoneFletching(step);
	}

	/** Whether a step comes only once nothing is left to fletch. */
	private static boolean isDoneFletching(Step step)
	{
		return step == Step.FEED || step == Step.FINISH || step == Step.WAIT_BRAZIER || step == Step.MOVE_BRAZIER;
	}

	private boolean roundNearlyStarting(RoundSnapshot s, int startSeconds)
	{
		if (s.getPhase() == RoundPhase.ACTIVE || s.getPhase() == RoundPhase.OUTSIDE)
		{
			startSounded = false;
			return false;
		}

		if (s.getPhase() != RoundPhase.WAITING)
			return false;

		int seconds = s.getSecondsToStart();
		if (seconds > startSeconds)
		{
			startSounded = false;
			return false;
		}

		if (startSounded || startSeconds <= 0 || seconds <= 0)
			return false;

		startSounded = true;

		return true;
	}
}
