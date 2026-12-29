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

import lombok.extern.slf4j.Slf4j;

/**
 * Writes a debug line whenever one of the round's main facts, the advised step or the interrupted flag changes, so the
 * timings can be measured in game and a wrong step can be traced to what caused it.
 */
@Slf4j
final class RoundLog
{
	private String last;

	/**
	 * Takes one tick.
	 *
	 * @param snapshot    the tick's facts
	 * @param step        the step advised on that tick
	 * @param interrupted whether an action was cut short on that tick
	 */
	void log(RoundSnapshot snapshot, Step step, boolean interrupted)
	{
		String line = changed(snapshot, step, interrupted);
		if (line != null)
			log.debug("tick={} {}", snapshot.getTick(), line);
	}

	/**
	 * The facts to write for a tick.
	 *
	 * @param snapshot    the tick's facts
	 * @param step        the step advised on that tick
	 * @param interrupted whether an action was cut short on that tick
	 * @return them as text, or {@code null} when nothing changed or the player is outside
	 */
	String changed(RoundSnapshot snapshot, Step step, boolean interrupted)
	{
		if (snapshot.getPhase() == RoundPhase.OUTSIDE)
		{
			last = null;
			return null;
		}

		String line = "phase=" + snapshot.getPhase() + " step=" + step
				+ " activity=" + snapshot.getActivity() + " interrupted=" + interrupted
				+ " points=" + snapshot.getPoints() + " roots=" + snapshot.getRoots()
				+ " kindling=" + snapshot.getKindling() + " doses=" + snapshot.getDoses()
				+ " energy=" + snapshot.getEnergy() + " warmth=" + snapshot.getWarmth()
				+ " brazier=" + snapshot.getMyBrazier() + " pyromancerDown=" + snapshot.isMyPyromancerDown()
				+ " free=" + snapshot.getFreeSlots() + " distance=" + snapshot.getBrazierDistance()
				+ " lit=" + snapshot.getLitBraziers();
		if (line.equals(last))
			return null;

		last = line;
		return line;
	}

	/** Forgets the last line. */
	void reset()
	{
		last = null;
	}
}
