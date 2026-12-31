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

import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

/**
 * Hides the orange warmth bar that the game shows over a player who gets cold, by swapping its two pictures for empty
 * ones. Hits and words over the player stay. Only used in the Wintertodt area, as other bars in the game share the
 * pictures. Another plugin may take the pictures back while they are hidden, so they are checked on every call.
 * Client thread only.
 */
@Singleton
final class WarmthBarHider
{
	private static final int[] PICTURES = {SpriteID.StandardArmour30.FRONT, SpriteID.StandardShield30.BACK};

	private static final int WIDTH = 30;
	private static final int HEIGHT = 5;

	private final Client client;

	/** The pictures another plugin had last put in their place, to give back. */
	private final Map<Integer, SpritePixels> before = new HashMap<>();

	private SpritePixels empty;

	@Inject
	WarmthBarHider(Client client)
	{
		this.client = client;
	}

	/**
	 * Turns hiding on or off. While it stays on, a picture that another plugin has taken back is hidden again; while
	 * it stays off, nothing happens.
	 *
	 * @param hide true to hide the bar
	 */
	void setHiding(boolean hide)
	{
		if (!hide && empty == null)
			return;

		Map<Integer, SpritePixels> pictures = client.getSpriteOverrides();
		if (hide)
		{
			if (!cover(pictures))
				return;
		}
		else
		{
			for (int id : PICTURES)
				giveBack(pictures, id);

			empty = null;
			before.clear();
		}

		client.resetHealthBarCaches();
	}

	/** Puts an empty picture wherever there is none, and says whether anything changed. */
	private boolean cover(Map<Integer, SpritePixels> pictures)
	{
		if (empty == null)
			empty = client.createSpritePixels(new int[WIDTH * HEIGHT], WIDTH, HEIGHT);

		boolean changed = false;
		for (int id : PICTURES)
		{
			SpritePixels there = pictures.get(id);
			if (there == empty)
				continue;

			before.put(id, there);
			pictures.put(id, empty);
			changed = true;
		}

		return changed;
	}

	/** Leaves a picture alone that another plugin has changed since. */
	private void giveBack(Map<Integer, SpritePixels> pictures, int id)
	{
		if (pictures.get(id) != empty)
			return;

		if (before.get(id) == null)
			pictures.remove(id);
		else
			pictures.put(id, before.get(id));
	}
}
