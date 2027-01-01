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

/** Keeps the line with a finished round's points on the card for about 5 seconds. */
final class ResultTimer
{
	/** Game ticks the line stays, about 5 seconds. */
	static final int SHOWN_TICKS = 8;

	private int points = -1;
	private int left;
	private boolean active;

	/**
	 * Takes in one tick.
	 *
	 * @param s the tick's facts
	 * @param paid the rewards the round paid; 0 when none are known
	 * @return the last round's result while it is to be shown, else empty
	 */
	String update(RoundSnapshot s, int paid)
	{
		if (s.getPhase() == RoundPhase.OUTSIDE)
		{
			reset();
			return "";
		}

		if (s.getPhase() == RoundPhase.ACTIVE)
		{
			if (!active)
				reset();

			active = true;
			points = Math.max(points, s.getPoints());
			return "";
		}

		if (s.getPhase() == RoundPhase.WAITING && active)
		{
			active = false;
			points = Math.max(points, s.getPoints());
			left = SHOWN_TICKS;
		}

		if (left <= 0)
			return "";

		left--;

		return points > 0 ? RoundResult.line(points, paid) : "";
	}

	/** Forgets everything. */
	void reset()
	{
		points = -1;
		left = 0;
		active = false;
	}
}
