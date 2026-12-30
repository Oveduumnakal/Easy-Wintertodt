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

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.IntUnaryOperator;

/**
 * Estimates the seconds left in a round from how fast the Wintertodt's energy falls. Fed one sample per game tick.
 * Until enough falls have been seen it works from the number of lit braziers.
 */
final class RoundForecast
{
	/** Seconds per game tick. */
	private static final double SECONDS_PER_TICK = 0.6;

	/**
	 * Seconds per percent of energy with four braziers lit, assumed with no measurement. By the OSRS wiki each lit
	 * brazier takes 1 percent every 8.4 seconds. Unconfirmed in game.
	 */
	private static final double DEFAULT_SECONDS_PER_PERCENT = 2.1;

	private static final int ALL_BRAZIERS = 4;

	/** Ticks of measuring needed before the measurement is trusted. */
	private static final int MIN_TICKS = 30;

	/** Separate falls of energy needed before the measurement is trusted. */
	private static final int MIN_DROPS = 3;

	/** Ticks without a fall after which the measurement is dropped. */
	private static final int STALE_TICKS = 20;

	/** The most falls kept, so the estimate follows the current speed. */
	private static final int WINDOW = 20;

	/** The falls measured, oldest first, as tick and energy pairs. */
	private final Deque<int[]> drops = new ArrayDeque<>();

	private int startTick = -1;
	private int lastTick = -1;
	private int lastEnergy = -1;
	private boolean unreadable = true;

	/** How many braziers burned at the last sample. */
	private int lit;

	/** A brazier has been seen burning, so that none lit means all out rather than none seen yet. */
	private boolean seenLit;

	/** Forgets everything, for a new round. */
	void reset()
	{
		drops.clear();
		startTick = -1;
		lastTick = -1;
		lastEnergy = -1;
		unreadable = true;
		lit = 0;
		seenLit = false;
	}

	/**
	 * Takes one tick's reading. Unknown energy (-1) is remembered as unknown but does not disturb the measurement.
	 * Rising energy, a long pause between falls and no lit braziers all start the measurement again.
	 */
	void sample(int tick, int energy, int litBraziers)
	{
		if (tick < lastTick)
			reset();

		lastTick = tick;
		lit = litBraziers;
		seenLit |= litBraziers > 0;
		unreadable = energy < 0;
		if (unreadable)
			return;

		if (startTick < 0 || energy > lastEnergy || litBraziers == 0 || isStale())
		{
			restart(tick);
		}
		else if (energy < lastEnergy)
		{
			drops.addLast(new int[] {tick, energy});
			if (drops.size() > WINDOW)
				drops.removeFirst();
		}

		lastEnergy = energy;
	}

	/** Returns the seconds left, measured if possible, else assumed; -1 when the energy is unknown. */
	int secondsLeft()
	{
		if (unreadable)
			return -1;

		if (!isMeasured())
			return (int) Math.round(lastEnergy * assumedSecondsPerPercent());

		int[] first = drops.peekFirst();
		int[] last = drops.peekLast();
		double ticksPerPercent = (double) (last[0] - first[0]) / (first[1] - last[1]);
		double sinceLast = Math.min(ticksPerPercent, lastTick - last[0]);
		return (int) Math.round(Math.max(0, lastEnergy * ticksPerPercent - sinceLast) * SECONDS_PER_TICK);
	}

	/** Returns whether the seconds left come from a measurement. */
	boolean isMeasured()
	{
		return !unreadable
				&& drops.size() >= MIN_DROPS
				&& lastTick - startTick >= MIN_TICKS
				&& !isStale();
	}

	/**
	 * Returns how many more roots can still be chopped and fed before the round ends, on top of the fuel already held
	 * and never more than the free slots. With the seconds left unknown this is the free slots.
	 *
	 * @param s the tick's facts
	 * @param fletches how many fletches a number of roots in the bag calls for
	 */
	static int rootsThatFit(RoundSnapshot s, IntUnaryOperator fletches)
	{
		int free = Math.max(0, s.getFreeSlots());
		if (s.getSecondsLeft() < 0)
			return free;

		int roots = Math.max(0, s.getRoots());
		int held = roots + Math.max(0, s.getKindling());
		double budget = s.getSecondsLeft() - loadTrip(s) - Timings.MARGIN;
		for (int more = free; more > 0; more--)
		{
			double work = more * Timings.CHOP
					+ Timings.fletch(fletches.applyAsInt(roots + more), s.isFletchingKnife())
					+ Timings.feed(held + more);
			if (work <= budget)
				return more;
		}

		return 0;
	}

	/** Returns the time to get to the roots and from there to the brazier. */
	static double loadTrip(RoundSnapshot s)
	{
		double back = Timings.walk(s.getBrazierDistance());
		return s.getLoadDistance() < 0 ? back : Math.max(back, Timings.run(s.getLoadDistance()));
	}

	/**
	 * The pace of the braziers lit, counting at least one. Until one has been seen burning, as at a round's start or
	 * a late join, four are assumed.
	 */
	private double assumedSecondsPerPercent()
	{
		int burning = seenLit ? Math.max(1, lit) : ALL_BRAZIERS;
		return DEFAULT_SECONDS_PER_PERCENT * ALL_BRAZIERS / burning;
	}

	private boolean isStale()
	{
		int[] last = drops.peekLast();
		int since = last == null ? startTick : last[0];
		return since >= 0 && lastTick - since >= STALE_TICKS;
	}

	private void restart(int tick)
	{
		drops.clear();
		startTick = tick;
	}
}
