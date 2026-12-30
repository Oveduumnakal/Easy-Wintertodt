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

import java.awt.geom.Point2D;

import org.junit.Test;

import net.runelite.client.ui.overlay.OverlayPosition;

import static org.junit.Assert.assertEquals;

/** Where the rewards box goes next to the card. */
public class RewardsPlaceTest
{
	private static final double RIGHT = PanelPainter.W + PanelPainter.REWARDS_GAP;
	private static final double LEFT = -PanelPainter.REWARDS_W - PanelPainter.REWARDS_GAP;
	private static final double ABOVE = -PanelPainter.H - PanelPainter.REWARDS_GAP;

	private static void check(double x, double y, OverlayPosition corner, int cardX, int viewRight, double scale)
	{
		assertEquals(new Point2D.Double(x, y), RewardsPlace.of(corner, cardX, viewRight, scale, PanelPainter.H));
	}

	@Test
	public void rightOfTheCardWhereThereIsRoom()
	{
		check(RIGHT, 0, OverlayPosition.TOP_LEFT, 5, 800, 1);
		check(2 * RIGHT, 0, OverlayPosition.TOP_LEFT, 5, 800, 2);
		check(RIGHT, 0, OverlayPosition.TOP_CENTER, 305, 800, 1);
		check(RIGHT, 0, null, 300, 800, 1);
	}

	@Test
	public void leftOfTheCardAtTheRightEdge()
	{
		check(LEFT, 0, null, 800 - PanelPainter.W, 800, 1);
		check(LEFT, 0, OverlayPosition.TOP_RIGHT, 300, 800, 1);
		check(LEFT, 0, OverlayPosition.CANVAS_TOP_RIGHT, 610, 800, 1);
		check(0, -ABOVE, null, 0, PanelPainter.W, 1);
		check(0, -2 * ABOVE, OverlayPosition.TOP_CENTER, 60, 512, 2);
	}

	/** Overlays in the bottom corners stand side by side, so both sides of the card are taken. */
	@Test
	public void aboveTheCardInTheBottomCorners()
	{
		check(0, ABOVE, OverlayPosition.BOTTOM_LEFT, 5, 800, 1);
		check(0, ABOVE, OverlayPosition.BOTTOM_RIGHT, 600, 800, 1);
	}
}
