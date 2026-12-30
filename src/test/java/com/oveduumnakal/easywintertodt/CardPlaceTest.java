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
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Where a floating card goes when it would cover the player. */
public class CardPlaceTest
{
	private static final Rectangle2D CARD = new Rectangle2D.Double(400, 200, 120, 60);

	private static List<Rectangle2D> at(double x, double y)
	{
		return Collections.singletonList(new Rectangle2D.Double(x, y, 40, 90));
	}

	@Test
	public void staysWhereNothingIsCovered()
	{
		assertEquals(0, CardPlace.shift(CARD, at(600, 200), 0, 1000, 0, CardPlace.REACH), 0);
		assertEquals(0, CardPlace.shift(CARD, at(420, 300), 0, 1000, 0, CardPlace.REACH), 0);
	}

	@Test
	public void takesTheShorterWay()
	{
		assertEquals(-26, CardPlace.shift(CARD, at(500, 200), 0, 1000, 0, CardPlace.REACH), 0);
		assertEquals(16, CardPlace.shift(CARD, at(370, 200), 0, 1000, 0, CardPlace.REACH), 0);
	}

	/** Near the edge of the view the free side is used, and with none the card stays. */
	@Test
	public void staysInView()
	{
		assertEquals(-26, CardPlace.shift(CARD, at(500, 200), 374, 1000, 0, CardPlace.REACH), 0);
		assertEquals(0, CardPlace.shift(CARD, at(440, 200), 390, 530, 0, CardPlace.REACH), 0);
	}

	/** A small bar needs more of its own widths to get past the player than a card does. */
	@Test
	public void aSmallBarMayMoveFurther()
	{
		Rectangle2D bar = new Rectangle2D.Double(400, 200, 40, 12);
		assertEquals(0, CardPlace.shift(bar, at(400, 200), 0, 420, 0, 1), 0);
		assertEquals(-46, CardPlace.shift(bar, at(400, 200), 0, 420, 0, 2.5), 0);
	}

	/** A player in the middle does not send the card from side to side. */
	@Test
	public void keepsItsSide()
	{
		double left = CardPlace.shift(CARD, at(445, 200), 0, 1000, 0, CardPlace.REACH);
		assertTrue(left < 0);
		assertTrue(CardPlace.shift(CARD, at(435, 200), 0, 1000, left, CardPlace.REACH) < 0);
	}

	/** Small changes, as when the player shifts a little, leave a card that covers nothing at rest. */
	@Test
	public void restsOnceItIsAside()
	{
		CardPlace place = new CardPlace();
		double aside = place.update(CARD, at(500, 200), 0, 1000, 1000);
		for (int i = 1; i < 20; i++)
			assertEquals(aside, place.update(CARD, at(500 + i % 9, 200), 0, 1000, 1000 + i * 500), 0);
	}

	/** It goes back once there is clearly room, not at the very edge. */
	@Test
	public void goesBackWhenThereIsRoom()
	{
		CardPlace place = new CardPlace();
		double aside = place.update(CARD, at(515, 200), 0, 1000, 1000);
		assertTrue(aside < 0);
		assertEquals(aside, place.update(CARD, at(522, 200), 0, 1000, 5000), 0);
		assertEquals(0, place.update(CARD, at(540, 200), 0, 1000, 9000), 0.01);
	}

	/** The box around the player stands on their tile and is narrower than it. */
	@Test
	public void thePlayersBoxComesFromTheirTile()
	{
		Rectangle2D body = FloatOverlay.body(new Rectangle2D.Double(100, 300, 50, 40), 250);
		assertEquals(new Rectangle2D.Double(107.5, 250, 35, 70), body);
	}

	@Test
	public void glides()
	{
		CardPlace place = new CardPlace();
		assertEquals(0, place.update(CARD, Collections.emptyList(), 0, 1000, 1000), 0);
		double soon = place.update(CARD, at(500, 200), 0, 1000, 1020);
		assertTrue(soon < 0 && soon > -26);
		assertEquals(-26, place.update(CARD, at(500, 200), 0, 1000, 9000), 0.01);
	}
}
