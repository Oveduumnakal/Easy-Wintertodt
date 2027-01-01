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

import java.awt.Font;

import org.junit.Test;

import net.runelite.client.ui.FontManager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The choice between RuneScape's fonts. */
public class GameFontTest
{
	/** At any other size the dots of the letters do not fill whole pixels. */
	@Test
	public void everySizeIsAMultipleOfTheFontsOwn()
	{
		for (boolean bold : new boolean[] {false, true})
		{
			float before = 0;
			for (double pixels = 4; pixels < 80; pixels += 0.25)
			{
				float size = GameFont.nearest(bold, pixels)
						.getSize2D();
				assertEquals(0, size % 16, 0);
				assertTrue("never smaller for a larger text", size >= before);
				before = size;
			}
		}
	}

	@Test
	public void theFaceFollowsTheWantedSize()
	{
		assertEquals(FontManager.getRunescapeSmallFont(), GameFont.nearest(false, 12));
		assertEquals(FontManager.getRunescapeFont(), GameFont.nearest(false, 15));
		assertEquals(FontManager.getRunescapeSmallFont(), GameFont.nearest(true, 11));
		assertEquals(FontManager.getRunescapeBoldFont(), GameFont.nearest(true, 15));
	}

	@Test
	public void everySpecialCharacterOfTheCardsIsInTheFonts()
	{
		for (Font font : new Font[] {FontManager.getRunescapeSmallFont(), FontManager.getRunescapeFont(),
			FontManager.getRunescapeBoldFont()})
			assertEquals(-1, font.canDisplayUpTo("\u2026\u00b7\u2013\u00a0~%/+,'"));
	}
}
