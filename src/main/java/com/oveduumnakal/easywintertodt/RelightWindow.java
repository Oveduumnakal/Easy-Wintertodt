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

import net.runelite.api.coords.WorldPoint;

/**
 * Keeps since when the player's brazier has been out. Lighting takes 4 ticks and somebody nearly always starts at
 * once, and everyone who starts before the brazier burns again is paid. So the time to relight is counted down, on the
 * real clock for it to count smoothly, and a player too far away to run there and click in time is not sent. A brazier
 * that stays out longer has nobody lighting it. One first seen out, as after joining late or coming back to it,
 * counts from that tick.
 */
@Singleton
final class RelightWindow
{
	/** Four game ticks: 30 of 32 braziers in the logged rounds burned again after exactly this long. */
	static final int TICKS = 4;

	private static final int TICK_MILLIS = 600;

	static final long MILLIS = TICKS * TICK_MILLIS;

	/** For how many ticks a brazier may be missing between burning and being out, or while it stays out. */
	private static final int GAP_TICKS = 2;

	private WorldPoint place;
	private int upTick = -1;
	private int outTick = -1;
	private int seenTick = -1;
	private long end = -1;

	/** The player could get there in time at some tick since the brazier went out, or nobody else has lit it. */
	private boolean reachable;

	@Inject
	RelightWindow()
	{
	}

	/**
	 * Takes the state of the player's brazier. Call once a game tick.
	 *
	 * @param s     the tick
	 * @param point where the player's brazier is, or {@code null} when it is not in view
	 * @param now   the time in milliseconds
	 */
	void update(RoundSnapshot s, WorldPoint point, long now)
	{
		boolean between = s.getPhase() == RoundPhase.WAITING || s.getPhase() == RoundPhase.OUTSIDE;
		if (between || point != null && !point.equals(place))
			reset();

		if (between)
			return;

		if (point != null)
			place = point;

		BrazierState state = s.getMyBrazier();
		if (state == BrazierState.LIT || state == BrazierState.BROKEN)
		{
			upTick = s.getTick();
			outTick = -1;
			end = -1;
		}
		else if (state == BrazierState.UNLIT)
		{
			out(s, now);
		}
	}

	/** Stops counting. */
	void reset()
	{
		place = null;
		upTick = -1;
		outTick = -1;
		seenTick = -1;
		end = -1;
		reachable = false;
	}

	/**
	 * The time left to start lighting.
	 *
	 * @param now the time in milliseconds
	 * @return the milliseconds, or 0 when not counting
	 */
	long left(long now)
	{
		return end < 0 ? 0 : Math.max(0, end - now);
	}

	/**
	 * Whether the brazier went out so shortly ago that somebody else will light it before the player can get there.
	 * Once the player could, this stays false until the brazier burns again, breaks or the round ends.
	 */
	boolean isOutOfReach()
	{
		return outTick >= 0 && !reachable;
	}

	private void out(RoundSnapshot s, long now)
	{
		int tick = s.getTick();
		if (outTick < 0 || tick - seenTick > GAP_TICKS)
		{
			boolean sawItGoOut = upTick >= 0 && tick - upTick <= GAP_TICKS;
			outTick = tick;
			end = sawItGoOut ? now + MILLIS : -1;
			reachable = false;
		}

		upTick = -1;
		seenTick = tick;
		int age = tick - outTick;
		long run = Math.round(Timings.run(s.getBrazierDistance()) * 1000) + TICK_MILLIS;
		reachable |= age > TICKS || run <= (long) (TICKS - age) * TICK_MILLIS;
	}
}
