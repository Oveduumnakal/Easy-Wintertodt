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

import java.awt.Dimension;

/**
 * Turns the free-form size RuneLite hands out while an edge is dragged into the card's scale, so the card keeps its
 * shape. While a side is dragged, RuneLite sets it to where the mouse is and leaves the other as it was when the drag
 * began; while a corner is dragged, both follow the mouse. RuneLite does not say when a drag begins, so a request that
 * still shares a side with what is drawn is taken as the start of one. Once a request shares no side with the start,
 * the drag is a corner drag until the next one begins, also while it passes the start height or width.
 */
final class PanelResize
{
	/** The card until the player resizes it, 244 pixels wide on a canvas of the usual size. */
	static final double DEFAULT_SCALE = 244.0 / PanelPainter.W;

	/** The smallest card, where the text is still readable. */
	static final double MIN_SCALE = 0.75;

	/** The largest card. */
	static final double MAX_SCALE = 3;

	private Dimension drawn;

	/** The size drawn when the current drag began. */
	private Dimension start;

	/** Whether the current drag has moved both sides. */
	private boolean corner;

	private double scale = DEFAULT_SCALE;

	/** The scale until the player resizes the card. */
	private double usual = DEFAULT_SCALE;

	/** The card's height at scale 1. */
	private int height = PanelPainter.H;

	/**
	 * Sets how much larger than {@link #DEFAULT_SCALE} the card is until the player resizes it. Their own size stays.
	 *
	 * @param factor how many times larger
	 */
	void setUsual(double factor)
	{
		usual = Math.min(MAX_SCALE, DEFAULT_SCALE * factor);
	}

	/**
	 * Sets how high the card is at scale 1, which changes with its bars. The scale stays.
	 *
	 * @param wanted the height
	 * @return the new size to draw at when that changed it, else null
	 */
	Dimension setHeight(int wanted)
	{
		if (wanted == height)
			return null;

		height = wanted;
		if (drawn == null)
			return null;

		apply(scale);
		begin();

		return drawn;
	}

	/**
	 * Takes this frame's preferred size.
	 *
	 * @param preferred the overlay's preferred size, or null when the player never resized it or reset it
	 * @return the size to draw at; the same object for as long as nothing changes
	 */
	Dimension update(Dimension preferred)
	{
		if (preferred == null)
		{
			if (drawn == null || scale != usual)
				apply(usual);

			begin();

			return drawn;
		}

		if (preferred.equals(drawn))
			return drawn;

		double byWidth = (double) preferred.width / PanelPainter.W;
		double byHeight = (double) preferred.height / height;
		if (drawn == null)
		{
			apply(Math.min(byWidth, (double) preferred.height / PanelPainter.SHORT_H));
			begin();
		}
		else
		{
			follow(preferred, byWidth, byHeight);
		}

		return drawn;
	}

	/** The card's scale for the size last returned. */
	double scale()
	{
		return scale;
	}

	private void follow(Dimension preferred, double byWidth, double byHeight)
	{
		if (sharesSide(preferred, drawn) && (!sharesSide(preferred, start) || drawn.equals(start)))
			begin();

		corner |= !sharesSide(preferred, start);
		if (corner)
			apply((byWidth + byHeight) / 2);
		else if (preferred.height == start.height)
			apply(byWidth);
		else
			apply(byHeight);
	}

	private void begin()
	{
		start = drawn;
		corner = false;
	}

	private static boolean sharesSide(Dimension one, Dimension other)
	{
		return one.width == other.width || one.height == other.height;
	}

	private void apply(double wanted)
	{
		scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, wanted));
		drawn = new Dimension((int) Math.round(PanelPainter.W * scale), (int) Math.round(height * scale));
	}
}
