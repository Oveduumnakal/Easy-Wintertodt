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

import java.awt.geom.Rectangle2D;
import java.util.List;

/** Moves a floating card sideways off what it would cover, gliding there so that it never jumps. */
final class CardPlace
{
	/** The gap kept to what is not to be covered. */
	private static final double GAP = 6;

	/** The furthest a large card moves, in card widths. Further away it would no longer belong to its spot. */
	static final double REACH = 1.2;

	/** The time in which most of the way is covered. */
	private static final double GLIDE_MILLIS = 200;

	/** How much the best place must change before a card that covers nothing moves again. */
	private static final double HOLD = 14;

	/** How much shorter the way to the other side must be before the card changes sides. */
	private static final double STAY = 40;

	private final double reach;

	private double aside;

	private double wanted;

	private long last;

	/** For a large card. */
	CardPlace()
	{
		this(REACH);
	}

	/**
	 * For a card of any size.
	 *
	 * @param reach the furthest it moves, in card widths
	 */
	CardPlace(double reach)
	{
		this.reach = reach;
	}

	/**
	 * The card's shift for this frame.
	 *
	 * @param card   the card where it would be drawn, unmoved
	 * @param avoid  what must stay in sight
	 * @param left   the left edge of the game view
	 * @param right  the right edge of the game view
	 * @param millis the time in milliseconds
	 * @return how far to move the card to the right
	 */
	double update(Rectangle2D card, List<Rectangle2D> avoid, double left, double right, long millis)
	{
		wanted = settle(card, avoid, shift(card, avoid, left, right, wanted, reach));
		double share = last == 0 ? 1 : 1 - Math.exp(-Math.max(0, millis - last) / GLIDE_MILLIS);
		last = millis;
		aside += (wanted - aside) * share;

		return aside;
	}

	/** Leaves the card where it is for as long as that is good enough, so it rests instead of following every step. */
	private double settle(Rectangle2D card, List<Rectangle2D> avoid, double best)
	{
		if (wanted == 0)
			return best;

		if (best != 0)
			return Math.abs(best - wanted) < HOLD && isFree(card, avoid, wanted) ? wanted : best;

		Rectangle2D wide = new Rectangle2D.Double(card.getX() - GAP, card.getY() - GAP, card.getWidth() + 2 * GAP,
				card.getHeight() + 2 * GAP);
		return isFree(wide, avoid, 0) || !isFree(card, avoid, wanted) ? 0 : wanted;
	}

	/** Starts over, for a card at another spot. */
	void reset()
	{
		aside = 0;
		wanted = 0;
		last = 0;
	}

	/**
	 * The shortest way to the side that covers nothing.
	 *
	 * @param before the last answer, whose side is kept unless the other is clearly nearer
	 * @param reach  the furthest it moves, in card widths
	 * @return the shift; 0 when nothing is covered or there is no free place near
	 */
	static double shift(Rectangle2D card, List<Rectangle2D> avoid, double left, double right, double before,
			double reach)
	{
		if (isFree(card, avoid, 0))
			return 0;

		double best = 0;
		double cost = Double.MAX_VALUE;
		for (Rectangle2D thing : avoid)
		{
			double[] ways = {thing.getMinX() - GAP - card.getMaxX(), thing.getMaxX() + GAP - card.getMinX()};
			for (double way : ways)
			{
				boolean inView = card.getMinX() + way >= left && card.getMaxX() + way <= right;
				double price = Math.abs(way) + (before != 0 && way * before < 0 ? STAY : 0);
				if (inView && Math.abs(way) <= reach * card.getWidth() && price < cost && isFree(card, avoid, way))
				{
					best = way;
					cost = price;
				}
			}
		}

		return best;
	}

	private static boolean isFree(Rectangle2D card, List<Rectangle2D> avoid, double way)
	{
		for (Rectangle2D thing : avoid)
		{
			if (thing.intersects(card.getX() + way, card.getY(), card.getWidth(), card.getHeight()))
				return false;
		}

		return true;
	}
}
