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
import java.util.List;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The bundled pictures. */
public class PanelIconTest
{
	private final Map<PanelIcon, BufferedImage> pictures = PanelIcon.pictures();

	@Test
	public void everyIconHasAPicture()
	{
		for (PanelIcon icon : PanelIcon.values())
			assertEquals(icon.name(), icon != PanelIcon.NONE, pictures.containsKey(icon));
	}

	/** The pictures were cut from a magenta sheet, of which nothing may be left. */
	@Test
	public void thePicturesAreCutOutCleanly()
	{
		pictures.forEach((icon, picture) ->
		{
			assertEquals(144, picture.getWidth());
			assertEquals(128, picture.getHeight());
			assertEquals(0, new Color(picture.getRGB(0, 0), true).getAlpha());
			for (int x = 0; x < picture.getWidth(); x++)
			{
				for (int y = 0; y < picture.getHeight(); y++)
					assertFalse(icon + " at " + x + ", " + y, isMagenta(new Color(picture.getRGB(x, y), true)));
			}
		});
	}

	private static boolean isMagenta(Color color)
	{
		return color.getAlpha() > 40 && Math.min(color.getRed(), color.getBlue()) > color.getGreen() + 40;
	}

	@Test
	public void smallerPicturesAreHalvesOfTheOneBefore()
	{
		List<BufferedImage> halves = PanelPainter.halves(pictures.get(PanelIcon.ROOT));
		assertEquals(4, halves.size());
		assertEquals(18, halves.get(3).getWidth());
		assertEquals(16, halves.get(3).getHeight());
		assertTrue(new Color(halves.get(3).getRGB(5, 9), true).getAlpha() > 0);
	}
}
