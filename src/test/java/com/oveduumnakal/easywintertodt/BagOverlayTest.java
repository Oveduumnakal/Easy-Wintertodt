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
import java.awt.image.BufferedImage;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The outline around bag items follows the width setting and leaves the item itself uncovered. */
public class BagOverlayTest
{
	/** A one-pixel item at 10, 10 with its outline around it, widened. */
	private static BufferedImage widen(int width)
	{
		BufferedImage item = new BufferedImage(21, 21, BufferedImage.TYPE_INT_ARGB);
		item.setRGB(10, 10, Color.GREEN.getRGB());
		BufferedImage outline = new BufferedImage(21, 21, BufferedImage.TYPE_INT_ARGB);
		for (int[] at : new int[][] {{9, 10}, {11, 10}, {10, 9}, {10, 11}})
			outline.setRGB(at[0], at[1], Color.RED.getRGB());

		return BagOverlay.widen(outline, item, width);
	}

	/** The strength right of the item, at a distance from it. */
	private static int alpha(int width, int distance)
	{
		return widen(width).getRGB(10 + width - 1 + distance, 10 + width - 1) >>> 24;
	}

	@Test
	public void isAsWideAsTheSetting()
	{
		for (int width = 1; width <= 6; width++)
		{
			assertEquals(255, alpha(width, 1));
			assertTrue(alpha(width, width) > 0);
			assertEquals(0, alpha(width, width + 1));
		}
	}

	@Test
	public void fadesOutLikeTheArenaOutline()
	{
		assertEquals(255, alpha(3, 1));
		assertEquals(170, alpha(3, 2));
		assertEquals(85, alpha(3, 3));
		assertEquals(0, alpha(3, 4));
		assertEquals(255, alpha(6, 4));
	}

	@Test
	public void leavesTheItemUncovered()
	{
		for (int width = 1; width <= 6; width++)
			assertEquals(0, alpha(width, 0));
	}
}
