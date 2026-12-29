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

/** Sensible starting facts for the logic tests. */
final class Snapshots
{
	private Snapshots()
	{
	}

	/** Mid-round at Firemaking 81: lit brazier, every tool, four doses, an empty 25-slot bag and lots of time. */
	static RoundSnapshot active()
	{
		return RoundSnapshot.builder()
				.tick(100)
				.phase(RoundPhase.ACTIVE)
				.points(25)
				.energy(80)
				.warmth(100)
				.freeSlots(25)
				.doses(4)
				.axe(true)
				.knife(true)
				.hammer(true)
				.tinderbox(true)
				.warmItems(1)
				.firemakingLevel(81)
				.myBrazier(BrazierState.LIT)
				.litBraziers(4)
				.otherBrazierLit(true)
				.brazierDistance(2)
				.inCorner(true)
				.activity(Activity.IDLE)
				.secondsLeft(200)
				.forecastMeasured(true)
				.build();
	}

	/** A 25-slot bag holding this much fuel. */
	static RoundSnapshot holding(int points, int roots, int kindling)
	{
		return active()
				.toBuilder()
				.points(points)
				.roots(roots)
				.kindling(kindling)
				.freeSlots(25 - roots - kindling)
				.build();
	}

	/** The default settings. */
	static AdvisorSettings settings()
	{
		return AdvisorSettings.builder()
				.dosesWanted(4)
				.needHammer(true)
				.brazierCues(true)
				.healCue(true)
				.build();
	}
}
