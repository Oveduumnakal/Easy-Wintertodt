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

import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Turns the game's wait for the next round, counted in game ticks of 0.6 seconds, into seconds that pass one by one.
 * Between ticks it runs on the real clock, and each new tick count only nudges it, so no second is skipped.
 * The panel and the floating card share one, so they always show the same second.
 */
@Singleton
final class Countdown
{
	private static final int TICK_MILLIS = 600;

	/** How far the clock may be off before it jumps to the game's count instead of easing towards it. */
	private static final long JUMP_MILLIS = 1500;

	/** With no more than this left when the game stops counting, the clock runs out by itself. */
	private static final long LAST_MILLIS = 2000;

	/** The share of the difference made up on each tick. */
	private static final int EASING = 8;

	private int lastTicks = -1;
	private long end = -1;

	@Inject
	Countdown()
	{
	}

	/**
	 * Takes the game's count. Call once a game tick.
	 *
	 * @param ticks the game ticks until the round starts; 0 or less when not counting
	 * @param now   the time in milliseconds
	 */
	void update(int ticks, long now)
	{
		if (ticks <= 0)
		{
			lastTicks = -1;
			if (end - now > LAST_MILLIS)
				end = -1;

			return;
		}

		if (ticks == lastTicks)
			return;

		lastTicks = ticks;
		long wanted = now + (long) ticks * TICK_MILLIS;
		if (end < 0 || Math.abs(wanted - end) > JUMP_MILLIS)
			end = wanted;
		else
			end += (wanted - end) / EASING;
	}

	/** Stops counting. */
	void reset()
	{
		lastTicks = -1;
		end = -1;
	}

	/**
	 * The seconds left, rounded up.
	 *
	 * @param now the time in milliseconds
	 * @return the seconds, or -1 when not counting
	 */
	int seconds(long now)
	{
		if (end < 0)
			return -1;

		return (int) Math.max(0, (end - now + 999) / 1000);
	}
}
