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

import java.awt.image.BufferedImage;
import java.util.Map;

/** Ordinary ticks for the alert and panel tests to start from. */
final class FaceFixtures
{
	private FaceFixtures()
	{
	}

	/** A running round with everything carried, nothing happening. */
	static RoundSnapshot active()
	{
		return RoundSnapshot.builder()
			.phase(RoundPhase.ACTIVE)
			.activity(Activity.IDLE)
			.myBrazier(BrazierState.LIT)
			.points(25)
			.energy(62)
			.warmth(71)
			.freeSlots(10)
			.doses(4)
			.axe(true)
			.knife(true)
			.hammer(true)
			.tinderbox(true)
			.warmItems(1)
			.firemakingLevel(81)
			.secondsLeft(120)
			.build();
	}

	/** Between rounds. */
	static RoundSnapshot waiting(int secondsToStart)
	{
		return active().toBuilder()
			.phase(RoundPhase.WAITING)
			.secondsToStart(secondsToStart)
			.points(0)
			.energy(0)
			.warmth(100)
			.build();
	}

	/** Advice for a step, with nothing else set. */
	static Advice advice(Step step)
	{
		return Advice.builder()
			.step(step)
			.tone(Tone.ACTION)
			.icon(PanelIcon.ROOT)
			.lowWarmthLevel(45)
			.build();
	}

	/** A painter with these pictures, ready to draw. */
	static PanelPainter painter(Map<PanelIcon, BufferedImage> pictures)
	{
		PanelPainter painter = new PanelPainter();
		painter.prepare(pictures);

		return painter;
	}
}
