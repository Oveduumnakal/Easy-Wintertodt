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

import net.runelite.client.ui.FontManager;

/**
 * RuneScape's fonts. Their letters are made of whole pixels and only stay sharp at {@link #SIZE} or a multiple of it,
 * so a text's wanted size only picks the nearest face and multiple.
 */
final class GameFont
{
	/** The size at which one dot of a letter is one pixel. */
	private static final int SIZE = 16;

	/** The wanted size in pixels from which the larger plain face is used. */
	private static final double PLAIN_FROM = 14;

	/** The wanted size in pixels from which the bold face is used; below it there is only room for the small one. */
	private static final double BOLD_FROM = 13;

	/** The wanted size in pixels from which the small face is doubled. */
	private static final double DOUBLE_SMALL_FROM = 20;

	/** The wanted size in pixels from which the larger faces are doubled. */
	private static final double DOUBLE_FROM = 24;

	/** The wanted size in pixels for each further multiple. */
	private static final double STEP = 16;

	private GameFont()
	{
	}

	/**
	 * The face and size that come nearest to a wanted size.
	 *
	 * @param bold whether a bold text is wanted
	 * @param pixels the size it would have in the plugin's own font, in pixels on the canvas
	 * @return the font, at a size its letters are sharp at
	 */
	static Font nearest(boolean bold, double pixels)
	{
		if (pixels >= DOUBLE_FROM)
			return large(bold).deriveFont((float) SIZE * (2 + (int) ((pixels - DOUBLE_FROM) / STEP)));

		if (!bold && pixels >= DOUBLE_SMALL_FROM)
			return FontManager.getRunescapeSmallFont()
					.deriveFont(2f * SIZE);

		boolean small = pixels < (bold ? BOLD_FROM : PLAIN_FROM);
		return small ? FontManager.getRunescapeSmallFont() : large(bold);
	}

	private static Font large(boolean bold)
	{
		return bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeFont();
	}
}
