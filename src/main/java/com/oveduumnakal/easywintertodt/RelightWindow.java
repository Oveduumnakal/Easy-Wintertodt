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
 * Counts down the time to relight a brazier that went out. Lighting takes 4 ticks and somebody nearly always starts at
 * once, and everyone who starts before the brazier burns again is paid. Runs on the real clock, so it counts smoothly.
 */
@Singleton
final class RelightWindow
{
	/** Four game ticks: 30 of 32 braziers in the logged rounds burned again after exactly this long. */
	static final long MILLIS = 2400;

	/** For how many ticks a brazier may be missing between burning and being out. */
	private static final int GAP_TICKS = 2;

	private WorldPoint place;
	private int upTick = -1;
	private long end = -1;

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
		if (s.getPhase() != RoundPhase.ACTIVE || point != null && !point.equals(place))
			reset();

		if (point != null)
			place = point;

		BrazierState state = s.getMyBrazier();
		if (state == BrazierState.LIT || state == BrazierState.BROKEN)
		{
			upTick = s.getTick();
			end = -1;
		}
		else if (state == BrazierState.UNLIT && upTick >= 0)
		{
			if (s.getTick() - upTick <= GAP_TICKS)
				end = now + MILLIS;

			upTick = -1;
		}
	}

	/** Stops counting. */
	void reset()
	{
		place = null;
		upTick = -1;
		end = -1;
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
}
