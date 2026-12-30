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

import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Finds the spot for the rewards box next to the card, where it stays on the screen and other overlays stay off it.
 * The bottom corners line their overlays up sideways, so there it goes on top of the card.
 */
final class RewardsPlace
{
	private RewardsPlace()
	{
	}

	/**
	 * The box's top left corner, measured from the card's.
	 *
	 * @param corner    the screen corner the card is snapped to, or {@code null} when it was put somewhere freely
	 * @param cardX     the card's left edge on the screen
	 * @param viewRight the right edge of the game view
	 * @param scale     the card's size
	 * @param height    the card's height at scale 1, which the box shares
	 * @return the spot
	 */
	static Point2D of(OverlayPosition corner, int cardX, int viewRight, double scale, int height)
	{
		if (corner == OverlayPosition.BOTTOM_LEFT || corner == OverlayPosition.BOTTOM_RIGHT)
			return new Point2D.Double(0, -(height + PanelPainter.REWARDS_GAP) * scale);

		double right = (PanelPainter.W + PanelPainter.REWARDS_GAP) * scale;
		double left = -(PanelPainter.REWARDS_W + PanelPainter.REWARDS_GAP) * scale;
		if (!isRight(corner) && cardX + right + PanelPainter.REWARDS_W * scale <= viewRight)
			return new Point2D.Double(right, 0);

		if (cardX + left >= 0)
			return new Point2D.Double(left, 0);

		return new Point2D.Double(0, (height + PanelPainter.REWARDS_GAP) * scale);
	}

	/** Whether a corner is on the right, where the minimap or the bag is beside the card. */
	private static boolean isRight(OverlayPosition corner)
	{
		return corner == OverlayPosition.TOP_RIGHT || corner == OverlayPosition.CANVAS_TOP_RIGHT
				|| corner == OverlayPosition.ABOVE_CHATBOX_RIGHT;
	}
}
