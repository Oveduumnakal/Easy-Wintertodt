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

/** The line shown for a few seconds after a round. */
final class RoundResult
{
	/** Points for each percent of an extra reward roll. */
	private static final int POINTS_PER_PERCENT = 5;

	private RoundResult()
	{
	}

	/** Returns a line such as "612 points, 2 rewards +22%", which is empty when the points are unknown (-1). */
	static String line(int points)
	{
		return points < 0 ? "" : points + " points, " + rewards(points);
	}

	/**
	 * Returns a line such as "612 points, 3 rewards" with the rewards the game has paid, or the one with the chance of
	 * them while that is not known.
	 *
	 * @param points the points scored; -1 when unknown
	 * @param paid the rewards the round paid; 0 when none are known
	 */
	static String line(int points, int paid)
	{
		if (points < 0 || paid <= 0)
			return line(points);

		return points + " points, " + paid + (paid == 1 ? " reward" : " rewards");
	}

	/**
	 * Returns the rewards a score earns, such as "2 rewards +22%", where the percentage is the chance of one more. The
	 * wiki gives two at 500 points and one more for every further 500.
	 *
	 * @param points the points scored
	 */
	static String rewards(int points)
	{
		if (points < FletchPlan.GOAL)
			return "no reward";

		return count(points) + " rewards" + chance(points);
	}

	/**
	 * Returns the same as {@link #rewards} without the word, such as "2 +22%", for where that does not fit.
	 *
	 * @param points the points scored, the goal or more
	 */
	static String shortRewards(int points)
	{
		return count(points) + chance(points);
	}

	private static int count(int points)
	{
		return points / FletchPlan.GOAL + 1;
	}

	private static String chance(int points)
	{
		int percent = points % FletchPlan.GOAL / POINTS_PER_PERCENT;

		return percent == 0 ? "" : " +" + percent + "%";
	}
}
