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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Knows which worn items count as warm clothing, from a list taken from the OSRS wiki's Warmth page. */
final class WarmClothing
{
	/** The class resource that holds one item name per line. */
	private static final String RESOURCE = "warm-clothing.txt";

	/** What a cape made safe with a Trouver parchment has after its name. */
	private static final String LOCKED = " (l)";

	/** The warm item names, in lower case. */
	private static final Set<String> NAMES = load();

	private WarmClothing()
	{
	}

	/** Returns whether the item with this name counts as warm; case and surrounding spaces do not matter. */
	static boolean isWarm(String itemName)
	{
		if (itemName == null)
			return false;

		String name = normalise(itemName);
		return NAMES.contains(name)
				|| name.endsWith(LOCKED) && NAMES.contains(name.substring(0, name.length() - LOCKED.length()));
	}

	private static String normalise(String name)
	{
		return name.replace('\u00a0', ' ')
				.trim()
				.toLowerCase(Locale.ROOT);
	}

	private static Set<String> load()
	{
		Set<String> names = new HashSet<>();
		try (InputStream in = WarmClothing.class.getResourceAsStream(RESOURCE))
		{
			if (in == null)
				return names;

			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			for (String line = reader.readLine(); line != null; line = reader.readLine())
			{
				String name = normalise(line);
				if (!name.isEmpty() && !name.startsWith("#"))
					names.add(name);
			}
		}
		catch (IOException e)
		{
			throw new UncheckedIOException(e);
		}

		return names;
	}
}
