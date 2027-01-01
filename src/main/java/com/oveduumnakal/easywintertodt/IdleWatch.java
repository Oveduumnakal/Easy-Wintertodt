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

import java.util.Arrays;

/**
 * Decides when a stop is worth a sound, once per stop. It is immediate when fletching or feeding is interrupted, or
 * when the action in hand runs out of roots or bag space. Fletching that is no longer needed has had its own sound, so
 * an interruption ends nothing then. Otherwise it takes a number of ticks with no animation,
 * movement or bag change, counted from the last sign of the action. Nothing counts between rounds, while waiting on
 * purpose, or outside the area.
 *
 * <p>After a stop, a changed bag, walking or a different action means the player is going again. The animation that
 * was still playing when the stop was noticed does not, so one stop is never reported twice.
 */
final class IdleWatch
{
	/** Quiet ticks that count as a stop after lighting or fixing a brazier with something to feed it. */
	private static final int FIXED_TICKS = 4;

	private int[] bag;

	private Activity work = Activity.IDLE;

	private Activity lingering = Activity.IDLE;

	private int quietTicks;

	/** Ticks since the bag last changed or the player last walked. */
	private int stillTicks;

	private boolean stopped;

	/** The last tick was spent waiting for the brazier. */
	private boolean waited;

	/** The last tick's step was to light or fix the brazier. */
	private boolean wasOut;

	/**
	 * Takes one tick's facts.
	 *
	 * @param s the tick's facts
	 * @param a what the player is being told to do
	 * @param interrupted the game reported an interruption this tick
	 * @param idleTicks quiet ticks before an ordinary stop counts
	 * @return true on the tick a stop begins
	 */
	boolean update(RoundSnapshot s, Advice a, boolean interrupted, int idleTicks)
	{
		if (excluded(s, a))
		{
			reset();
			return false;
		}

		if (s.getPhase() != RoundPhase.ACTIVE)
			return false;

		Activity now = s.getActivity() == null ? Activity.IDLE : s.getActivity();
		if (a.getStep() == Step.WAIT_BRAZIER)
			return waitForBrazier(now, a, interrupted);

		if (waited)
		{
			waited = false;
			if (now == Activity.IDLE)
			{
				stopped = true;
				return true;
			}
		}

		int[] previous = bag;
		bag = new int[] {s.getRoots(), s.getKindling(), s.getFreeSlots(), s.getDoses(), s.getUnfinishedPotions(),
			s.getHerbs()};
		boolean bagChanged = previous != null && !Arrays.equals(previous, bag);
		stillTicks = bagChanged || now == Activity.MOVING ? 0 : stillTicks + 1;

		if (isWork(now))
			work = now;

		boolean abrupt = now != Activity.MOVING
			&& (interrupted && isCutShort(work, a) || ranOut(previous, s));
		if (now == Activity.MOVING)
			work = Activity.IDLE;

		restartWhenFixed(a.getStep());
		if (stopped)
		{
			resume(now, bagChanged);
			return false;
		}

		if (!abrupt)
		{
			if (bagChanged || now != Activity.IDLE)
			{
				quietTicks = 0;
				return false;
			}

			quietTicks = Math.max(quietTicks + 1, Math.min(s.getLapsedTicks(), stillTicks));
			boolean afterFixing = (work == Activity.LIGHTING || work == Activity.REPAIRING)
				&& s.getRoots() + s.getKindling() > 0;
			if (quietTicks < Math.max(1, afterFixing ? Math.min(FIXED_TICKS, idleTicks) : idleTicks))
				return false;
		}

		stopped = true;
		lingering = now;

		return true;
	}

	/** Once the brazier is lit or fixed, by anyone, the next click has only just become possible. */
	private void restartWhenFixed(Step step)
	{
		boolean out = step == Step.RELIGHT || step == Step.REPAIR;
		if (wasOut && !out)
		{
			quietTicks = 0;
			stillTicks = 0;
		}

		wasOut = out;
	}

	/** Whether the player is stopped right now. */
	boolean isStopped()
	{
		return stopped;
	}

	/** Forgets everything, so the next stop counts again. */
	void reset()
	{
		bag = null;
		work = Activity.IDLE;
		lingering = Activity.IDLE;
		quietTicks = 0;
		stillTicks = 0;
		stopped = false;
		waited = false;
		wasOut = false;
	}

	/**
	 * Waiting for the brazier is no stop, but the player is told when it is what ended their work. The end of the wait
	 * counts as a stop at once.
	 */
	private boolean waitForBrazier(Activity now, Advice a, boolean interrupted)
	{
		Activity before = isWork(now) ? now : work;
		boolean cut = interrupted && isCutShort(before, a);
		reset();
		waited = true;
		work = cut || now == Activity.MOVING ? Activity.IDLE : before;

		return cut;
	}

	private void resume(Activity now, boolean bagChanged)
	{
		if (now == Activity.IDLE)
			lingering = Activity.IDLE;

		if (bagChanged || now != Activity.IDLE && now != lingering)
		{
			stopped = false;
			quietTicks = 0;
		}
	}

	private boolean ranOut(int[] previous, RoundSnapshot s)
	{
		if (previous == null)
			return false;

		int roots = previous[0];
		int fuel = previous[0] + previous[1];
		int free = previous[2];
		if (work == Activity.CHOPPING)
			return free > 0 && s.getFreeSlots() == 0;

		if (work == Activity.FLETCHING)
			return roots > 0 && s.getRoots() == 0;

		return work == Activity.FEEDING && fuel > 0 && s.getRoots() + s.getKindling() == 0;
	}

	/** Whether an interruption ends work that the player has to click again for. */
	private static boolean isCutShort(Activity work, Advice a)
	{
		return work == Activity.FEEDING
			|| work == Activity.FLETCHING && !AlertCauses.isDoneFletching(AlertCauses.bagStep(a));
	}

	private static boolean isWork(Activity activity)
	{
		return activity != Activity.IDLE && activity != Activity.MOVING;
	}

	private static boolean excluded(RoundSnapshot s, Advice a)
	{
		return s.getPhase() == RoundPhase.OUTSIDE || s.getPhase() == RoundPhase.WAITING || a.getStep() == Step.OUTSIDE
			|| a.getStep() == Step.UNREADABLE
			|| a.getStep() == Step.WAIT;
	}
}
