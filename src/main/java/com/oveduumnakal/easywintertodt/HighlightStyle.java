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

import java.awt.Color;

/** The strength math behind the highlights: how the glow rises and falls, and how a strength scales a colour. */
final class HighlightStyle
{
	/** The weakest the glow ever gets, so a target never looks switched off. */
	static final double FLOOR = 0.4;

	/** The shortest glow used when hurrying, so it never turns into a fast flash. */
	static final int MIN_URGENT_PERIOD = 500;

	/** How far the dark rim reaches past an outline, in pixels. */
	static final int RIM = 2;

	private static final int RIM_ALPHA = 170;

	private HighlightStyle()
	{
	}

	/**
	 * The glow at a moment in time: from {@link #FLOOR} to 1 and back once per period, easing in and out.
	 *
	 * @param millis the current time in milliseconds
	 * @param speed  the chosen speed; {@link GlowSpeed#SOLID} always gives 1
	 * @param urgent whether to glow twice as fast, for low warmth
	 * @return the strength, {@link #FLOOR} to 1
	 */
	static double glow(long millis, GlowSpeed speed, boolean urgent)
	{
		int period = period(speed, urgent);
		if (period <= 0)
			return 1;

		double phase = (double) Math.floorMod(millis, (long) period) / period;
		double wave = 0.5 - 0.5 * Math.cos(2 * Math.PI * phase);
		return FLOOR + (1 - FLOOR) * wave;
	}

	/**
	 * The length of one glow.
	 *
	 * @param speed  the chosen speed
	 * @param urgent whether to hurry
	 * @return the period in milliseconds, or 0 for no glow
	 */
	static int period(GlowSpeed speed, boolean urgent)
	{
		int period = speed.getPeriodMillis();
		if (period <= 0 || !urgent)
			return period;

		return Math.max(MIN_URGENT_PERIOD, period / 2);
	}

	/**
	 * The dark rim around an outline, without which bright colours are lost on the snow.
	 *
	 * @param color the outline's colour, whose strength the rim follows
	 * @return the rim's colour
	 */
	static Color rim(Color color)
	{
		return new Color(12, 14, 18, RIM_ALPHA * color.getAlpha() / 255);
	}

	/**
	 * A colour with its alpha scaled by a strength.
	 *
	 * @param color    the base colour
	 * @param strength the strength, held to 0 to 1
	 * @return the colour at that strength
	 */
	static Color scale(Color color, double strength)
	{
		double clamped = Math.max(0, Math.min(1, strength));
		int alpha = (int) Math.round(color.getAlpha() * clamped);
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}
}
