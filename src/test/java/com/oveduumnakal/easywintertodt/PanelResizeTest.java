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

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** The card keeps its shape while RuneLite resizes it side by side. */
public class PanelResizeTest
{
	private final PanelResize resize = new PanelResize();

	private Dimension update(int width, int height)
	{
		return resize.update(new Dimension(width, height));
	}

	@Test
	public void startsAtTheDefaultSize()
	{
		assertEquals(new Dimension(244, 112), resize.update(null));
		assertEquals(PanelResize.DEFAULT_SCALE, resize.scale(), 0);
	}

	@Test
	public void aStoredSizeComesBack()
	{
		assertEquals(new Dimension(380, 174), update(380, 174));
		assertEquals(2, resize.scale(), 0);
		assertSame(resize.update(new Dimension(380, 174)), resize.update(new Dimension(380, 174)));
	}

	/** Moving the bars off the card makes it lower at the same scale, and a size stored either way fits both. */
	@Test
	public void aLowerCardKeepsItsScale()
	{
		update(380, 174);
		assertNull(resize.setHeight(PanelPainter.H));
		assertEquals(new Dimension(380, 100), resize.setHeight(PanelPainter.SHORT_H));
		assertEquals(new Dimension(380, 100), update(380, 100));
		assertEquals(2, resize.scale(), 0);
		assertEquals(new Dimension(285, 75), update(285, 100));
		assertEquals(new Dimension(285, 131), resize.setHeight(PanelPainter.H));

		PanelResize later = new PanelResize();
		assertNull(later.setHeight(PanelPainter.SHORT_H));
		assertEquals(new Dimension(380, 100), later.update(new Dimension(380, 174)));
		assertEquals(new Dimension(380, 174), new PanelResize().update(new Dimension(380, 100)));
	}

	@Test
	public void draggingTheSideScalesBothWaysWhileRuneLiteHoldsTheHeight()
	{
		update(190, 87);
		assertEquals(new Dimension(285, 131), update(285, 87));
		assertEquals(new Dimension(380, 174), update(380, 87));
		assertEquals(new Dimension(380, 174), update(380, 174));
		assertEquals(new Dimension(228, 104), update(228, 87));
		assertEquals(new Dimension(190, 87), update(190, 87));
	}

	@Test
	public void draggingTheBottomScalesBothWays()
	{
		update(190, 87);
		assertEquals(new Dimension(380, 174), update(190, 174));
		assertEquals(new Dimension(286, 131), update(190, 131));
	}

	@Test
	public void aSecondDragStartsFromTheNewSize()
	{
		update(190, 87);
		update(380, 87);
		update(380, 174);
		assertEquals(new Dimension(285, 131), update(285, 174));
	}

	@Test
	public void draggingACornerTakesTheMiddle()
	{
		update(190, 87);
		update(380, 87 * 3);
		assertEquals(2.5, resize.scale(), 1e-9);
	}

	@Test
	public void staysBetweenTheSmallestAndLargest()
	{
		update(190, 87);
		update(70, 87);
		assertEquals(PanelResize.MIN_SCALE, resize.scale(), 0);
		update(5000, 65);
		assertEquals(PanelResize.MAX_SCALE, resize.scale(), 0);
	}

	@Test
	public void aResetGoesBackToTheDefaultSize()
	{
		update(380, 174);
		assertEquals(new Dimension(244, 112), resize.update(null));
	}

	@Test
	public void aCornerDragMovesSmoothlyWhenOnlyOneAxisChanges()
	{
		update(190, 87);
		update(200, 90);
		int[][] mouse = {{300, 100}, {300, 101}, {301, 101}, {301, 102}, {302, 102}, {302, 103}};
		int last = update(299, 100).width;
		for (int[] at : mouse)
		{
			int width = update(at[0], at[1]).width;
			assertEquals(last, width, 3);
			last = width;
		}
	}

	@Test
	public void aSideCanBeDraggedAfterACorner()
	{
		update(190, 87);
		update(380, 87 * 3);
		Dimension drawn = resize.update(new Dimension(475, 218));
		assertEquals(new Dimension(285, 131), update(285, drawn.height));
		assertEquals(new Dimension(380, 174), update(380, drawn.height));
	}

	/** Drags one side of the request a pixel at a time and says how far the width ever jumped. */
	private int widestJump(int width, int fromHeight, int toHeight)
	{
		int last = update(width, fromHeight).width;
		int jump = 0;
		int by = toHeight < fromHeight ? -1 : 1;
		for (int height = fromHeight; height != toHeight + by; height += by)
		{
			int now = update(width, height).width;
			jump = Math.max(jump, Math.abs(now - last));
			last = now;
		}

		return jump;
	}

	@Test
	public void aCornerDragAcrossTheStartHeightDoesNotJump()
	{
		resize.update(null);
		update(400, 140);
		assertTrue(widestJump(400, 140, 90) <= 3);
		assertTrue(widestJump(400, 90, 140) <= 3);
	}

	@Test
	public void aCornerDragAcrossTheStartWidthDoesNotJump()
	{
		resize.update(null);
		update(270, 180);
		int last = update(270, 180).height;
		for (int width = 270; width >= 220; width--)
		{
			int now = update(width, 180).height;
			assertEquals(last, now, 2);
			last = now;
		}
	}

	@Test
	public void aSideCanBeDraggedAfterACornerEndedWhereItBegan()
	{
		Dimension start = resize.update(null);
		update(300, 140);
		assertEquals(start, update(start.width, start.height));
		assertEquals(new Dimension(380, 174), update(380, start.height));
	}

	@Test
	public void aLargerCanvasEnlargesTheCardUntilThePlayerResizesIt()
	{
		assertEquals(new Dimension(244, 112), resize.update(null));
		resize.setUsual(1.5);
		Dimension larger = resize.update(null);
		assertEquals(new Dimension(366, 168), larger);
		assertSame(larger, resize.update(null));

		Dimension own = resize.update(new Dimension(380, 174));
		resize.setUsual(1);
		assertSame("their own size stays", own, resize.update(own));
		assertEquals(new Dimension(244, 112), resize.update(null));
	}
}
