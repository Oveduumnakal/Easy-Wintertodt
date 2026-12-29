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
	private boolean low;

	private int lastWarmth = -1;

	private int fletchTicks;

	private boolean fletching;

	private boolean chopping;

	private boolean startSounded;

	private boolean potionChecked;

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

		if (fletchingEnded(s, a))
			due.add(AlertCause.FLETCHED_ENOUGH);

		if (choppingEnded(s, a))
			due.add(AlertCause.CHOPPED_ENOUGH);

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
		startSounded = false;
		potionChecked = false;
	}

	/** Looked at once a round, so drinking the last dose later on makes no sound. */
	private boolean beganWithoutPotion(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		boolean first = !potionChecked;
		potionChecked = s.getPhase() == RoundPhase.ACTIVE;

		return potionChecked && first && a.isNoPotion();
	}

	private boolean lowWarmthBegan(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE)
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
		if (low)
		{
			low = !WarmthLevel.recovered(before, warmth, level);
			return false;
		}

		low = warmth < level;

		return low;
	}

	/** Fletching counts from its second tick on, so one tick of points lagging behind the bag makes no sound. */
	private boolean fletchingEnded(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE || s.getRoots() + s.getKindling() == 0)
		{
			fletching = false;
			fletchTicks = 0;
			return false;
		}

		if (a.getStep() == Step.FLETCH)
		{
			fletchTicks++;
			fletching |= fletchTicks > 1;
			return false;
		}

		fletchTicks = 0;
		if (!fletching || !isDoneFletching(a.getStep()))
			return false;

		fletching = false;

		return true;
	}

	/** Chopping is over when the player was chopping as told and the advice moves on to dealing with the bag. */
	private boolean choppingEnded(RoundSnapshot s, Advice a)
	{
		if (s.getPhase() == RoundPhase.UNKNOWN)
			return false;

		if (s.getPhase() != RoundPhase.ACTIVE)
		{
			chopping = false;
			return false;
		}

		if (a.getStep() == Step.CHOP || a.getStep() == Step.BURN)
		{
			if (s.getActivity() == Activity.CHOPPING)
				chopping = true;
			else if (s.getActivity() == Activity.FEEDING || s.getActivity() == Activity.FLETCHING)
				chopping = false;

			return false;
		}

		if (!chopping || !isAfterChopping(a.getStep()))
			return false;

		chopping = false;

		return true;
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
