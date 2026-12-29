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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads numbers out of the text of the game's Wintertodt display. The exact wording is unconfirmed in game: the
 * points label is expected to end with the number, and the energy label to hold a percentage.
 */
final class GameText
{
	private static final Pattern BREAK = Pattern.compile("<br>");
	private static final Pattern TAG = Pattern.compile("<[^>]*>");
	private static final Pattern NUMBER = Pattern.compile("\\d[\\d,]*");
	private static final Pattern PERCENT = Pattern.compile("(\\d{1,3})\\s*%");

	private GameText()
	{
	}

	/**
	 * The points on the points label.
	 *
	 * @param text the label's text, may be {@code null}
	 * @return the number in it, or -1 when there is none or more than one, as in "120 / 500"
	 */
	static int points(String text)
	{
		if (text == null)
			return -1;

		Matcher matcher = NUMBER.matcher(plain(text));
		if (!matcher.find())
			return -1;

		String digits = matcher.group()
				.replace(",", "");
		if (matcher.find())
			return -1;

		return digits.length() > 7 ? -1 : Integer.parseInt(digits);
	}

	/**
	 * The percentage on the energy label. A countdown such as "0:45" has no percentage and so is not energy.
	 *
	 * @param text the label's text, may be {@code null}
	 * @return 0 to 100, or -1 when there is no percentage
	 */
	static int percent(String text)
	{
		if (text == null)
			return -1;

		Matcher matcher = PERCENT.matcher(plain(text));
		if (!matcher.find())
			return -1;

		int value = Integer.parseInt(matcher.group(1));
		return value > 100 ? -1 : value;
	}

	/**
	 * A label's or chat message's text without its tags; a line break becomes a space.
	 *
	 * @param text the raw text
	 * @return the words alone
	 */
	static String plain(String text)
	{
		String spaced = BREAK.matcher(text).replaceAll(" ");
		String bare = TAG.matcher(spaced).replaceAll("");
		return bare.trim();
	}
}
