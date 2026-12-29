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
package com.oveduumnakal.wintertodtmass;

/** Works out how many roots have to be fletched to reach the points goal. */
final class FletchPlan
{
	/** The points that earn a round's reward. */
	static final int GOAL = 500;

	/** Points for feeding one bruma root. */
	static final int ROOT = 10;

	/** Points for feeding one bruma kindling. */
	static final int KINDLING = 25;

	private FletchPlan()
	{
	}

	/**
	 * Returns how many fletches are still needed so that the score plus the bag reaches the goal. The answer can be
	 * more than the roots held, which means more must be chopped. Unknown points (-1) give 0, so that nothing is
	 * fletched on a guess.
	 */
	static int needed(int points, int roots, int kindling)
	{
		if (points < 0)
			return 0;

		int missing = GOAL - points - bagPoints(roots, kindling);
		if (missing <= 0)
			return 0;

		int gain = KINDLING - ROOT;
		return (missing + gain - 1) / gain;
	}

	/** Returns how many of the roots held should be fletched now. */
	static int toFletch(int points, int roots, int kindling)
	{
		return Math.min(needed(points, roots, kindling), Math.max(0, roots));
	}

	/** Returns the points the fuel in the bag is worth if it is fed as it is. */
	static int bagPoints(int roots, int kindling)
	{
		return ROOT * Math.max(0, roots) + KINDLING * Math.max(0, kindling);
	}
}
