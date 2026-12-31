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

/**
 * Shows the estimated time left in a round as a clock that runs down evenly. The estimate itself jumps by many seconds
 * whenever the Wintertodt's energy falls, so the clock never copies it: it runs a little faster or slower until both
 * agree, and never goes back up unless the estimate is far off or the clock ran out too soon.
 */
final class TimeLeft
{
	/** How far the clock may be off, in milliseconds, before it jumps to the estimate. */
	private static final double JUMP_MILLIS = 45_000;

	/** The estimate at which a clock that ran out starts again; below it, 0:00 is as good as right. */
	private static final double RESTART_MILLIS = 10_000;

	/** The time in which the clock aims to make up a difference, in milliseconds. */
	private static final double SETTLE_MILLIS = 15_000;

	private static final double SLOWEST = 0.5;
	private static final double FASTEST = 1.5;

	/** The clock's time left when it was last set, or -1 when not counting. */
	private double from = -1;

	/** When the clock was last set. */
	private long since;

	/** How many milliseconds the clock loses for each one that passes. */
	private double speed = 1;

	/**
	 * Takes the estimate. Call once a game tick.
	 *
	 * @param seconds the estimated seconds left, or -1 when unknown, which stops the clock
	 * @param now     the time in milliseconds
	 */
	void update(int seconds, long now)
	{
		if (seconds < 0)
		{
			from = -1;
			return;
		}

		double wanted = seconds * 1000.0;
		double shown = left(now);
		double ahead = shown - wanted;
		boolean ranOut = shown == 0 && wanted >= RESTART_MILLIS;
		boolean jumping = shown < 0 || ranOut || Math.abs(ahead) > JUMP_MILLIS;
		from = jumping ? wanted : shown;
		speed = jumping ? 1 : Math.max(SLOWEST, Math.min(FASTEST, 1 + ahead / SETTLE_MILLIS));
		since = now;
	}

	/**
	 * The seconds left, rounded up.
	 *
	 * @param now the time in milliseconds
	 * @return the seconds, or -1 when not counting
	 */
	int seconds(long now)
	{
		return (int) Math.ceil(left(now) / 1000);
	}

	private double left(long now)
	{
		return from < 0 ? -1000 : Math.max(0, from - speed * (now - since));
	}
}
