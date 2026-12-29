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
 * Follows the round cycle from tick to tick: which phase it is, when a round starts, and whether the points on screen
 * are still the last round's.
 */
final class PhaseTracker
{
	/** The last phase that was not {@link RoundPhase#UNKNOWN}. */
	private RoundPhase known = RoundPhase.OUTSIDE;

	private boolean roundStarted;

	/** The round start was seen from the wait before it. */
	private boolean sawStart;

	/** The last round's points, ignored until the label changes; 0 when there is nothing to ignore. */
	private int stalePoints;

	/** The last points that could be read, in any phase. */
	private int lastPoints;

	/**
	 * The phase of one tick.
	 *
	 * @param respawnDelay the game's wait before the next round, above 0 between rounds
	 * @param energy       the energy percentage, -1 when unreadable
	 * @return the phase inside the area
	 */
	static RoundPhase phaseOf(int respawnDelay, int energy)
	{
		if (respawnDelay > 0 || energy == 0)
			return RoundPhase.WAITING;

		return energy > 0 ? RoundPhase.ACTIVE : RoundPhase.UNKNOWN;
	}

	/**
	 * Takes in one tick and gives the points to use.
	 *
	 * @param phase  this tick's phase
	 * @param points the points on screen, -1 when unreadable
	 * @return the points, with a number left over from the last round turned into 0
	 */
	int update(RoundPhase phase, int points)
	{
		roundStarted = phase == RoundPhase.ACTIVE && known != RoundPhase.ACTIVE;
		sawStart = roundStarted && known == RoundPhase.WAITING;
		if (roundStarted)
			stalePoints = known == RoundPhase.WAITING ? lastPoints : 0;

		if (phase != RoundPhase.UNKNOWN)
			known = phase;

		if (points >= 0)
			lastPoints = points;

		if (phase != RoundPhase.ACTIVE || points < 0 || stalePoints <= 0)
			return points;

		if (points == stalePoints)
			return 0;

		stalePoints = 0;
		return points;
	}

	/**
	 * Whether the last update was the first tick of a round, which includes joining one.
	 *
	 * @return true on that tick
	 */
	boolean isRoundStart()
	{
		return roundStarted;
	}

	/**
	 * Whether the round began on the last update with the player already here, as opposed to joining one that was
	 * running.
	 *
	 * @return true on that tick
	 */
	boolean sawStart()
	{
		return sawStart;
	}

	/** Forgets everything, for a new visit. */
	void reset()
	{
		known = RoundPhase.OUTSIDE;
		roundStarted = false;
		sawStart = false;
		stalePoints = 0;
		lastPoints = 0;
	}
}
