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
 * Finds how many rewards a round paid, from the rewards owed before and after it, and shows them for as long as the
 * round's result.
 */
final class RewardsEarned
{
	private boolean active;

	/** The fewest rewards owed during the round, so that taking some from the cart does not hide the round's pay. */
	private int before;

	private int earned;
	private int left;

	/**
	 * Takes in one tick.
	 *
	 * @param phase the round's phase
	 * @param owed  the rewards owed
	 * @return the rewards the last round paid while they are to be shown, else 0
	 */
	int update(RoundPhase phase, int owed)
	{
		if (phase == RoundPhase.OUTSIDE)
		{
			reset();
			return 0;
		}

		if (phase == RoundPhase.ACTIVE)
		{
			before = active ? Math.min(before, owed) : owed;
			active = true;
			earned = 0;
			left = 0;
			return 0;
		}

		if (phase == RoundPhase.WAITING && active)
		{
			active = false;
			left = ResultTimer.SHOWN_TICKS;
		}

		if (left <= 0)
			return 0;

		left--;
		earned = Math.max(earned, owed - before);

		return earned;
	}

	/** Forgets everything. */
	void reset()
	{
		active = false;
		before = 0;
		earned = 0;
		left = 0;
	}
}
