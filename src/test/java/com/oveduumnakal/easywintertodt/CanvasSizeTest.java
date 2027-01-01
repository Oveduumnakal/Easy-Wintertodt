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

import org.junit.Test;

import net.runelite.api.Client;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** How large the cards are by default on canvases of different sizes. */
public class CanvasSizeTest
{
	@Test
	public void cardsKeepTheirSizeUpToA1080pCanvas()
	{
		assertEquals(1, CanvasSize.factor(0, 0), 0);
		assertEquals(1, CanvasSize.factor(765, 503), 0);
		assertEquals(1, CanvasSize.factor(1670, 1010), 0);
		assertEquals(1, CanvasSize.factor(1920, 1080), 0);
	}

	@Test
	public void cardsGrowWithALargerCanvasUpToTwice()
	{
		assertEquals(4 / 3.0, CanvasSize.factor(2560, 1440), 1e-9);
		assertEquals(2, CanvasSize.factor(3840, 2160), 1e-9);
		assertEquals(2, CanvasSize.factor(7680, 4320), 1e-9);
	}

	@Test
	public void aHighAndNarrowCanvasDoesNotEnlargeThem()
	{
		assertEquals(1, CanvasSize.factor(1440, 2560), 1e-9);
	}

	/** The game's zoom grows with the canvas, so a card keeps its share of the screen with Stretched Mode on or off. */
	@Test
	public void floatingCardsTakeUpTheSameShareOfAnyCanvas()
	{
		for (int zoom : new int[] {200, 512, 900, 3000})
		{
			double usual = FloatOverlay.scale(game(1920, 1080, zoom));
			assertEquals(FloatOverlay.scale((double) zoom), usual, 1e-9);
			assertEquals(2 * usual, FloatOverlay.scale(game(3840, 2160, 2 * zoom)), 1e-9);
		}
	}

	private static Client game(int width, int height, int zoom)
	{
		Client client = mock(Client.class);
		when(client.getCanvasWidth()).thenReturn(width);
		when(client.getCanvasHeight()).thenReturn(height);
		when(client.getScale()).thenReturn(zoom);

		return client;
	}
}
