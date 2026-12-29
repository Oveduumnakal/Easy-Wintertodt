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

/** How fast the highlights glow, or {@link #SOLID} for no glow at all. */
public enum GlowSpeed
{
	/** One glow every 2.4 seconds. */
	SLOW("Slow", 2400),

	/** One glow every 1.6 seconds. */
	MEDIUM("Medium", 1600),

	/** One glow every second. */
	FAST("Fast", 1000),

	/** Highlights stay at full strength. */
	SOLID("Solid", 0);

	private final String label;
	private final int periodMillis;

	GlowSpeed(String label, int periodMillis)
	{
		this.label = label;
		this.periodMillis = periodMillis;
	}

	/**
	 * The length of one glow.
	 *
	 * @return the period in milliseconds, or 0 for {@link #SOLID}
	 */
	int getPeriodMillis()
	{
		return periodMillis;
	}

	@Override
	public String toString()
	{
		return label;
	}
}
