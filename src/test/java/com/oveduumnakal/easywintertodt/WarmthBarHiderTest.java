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

import org.junit.Before;
import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.SpritePixels;
import net.runelite.api.gameval.SpriteID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** That the game's warmth bar is hidden and given back as it was. */
public class WarmthBarHiderTest
{
	private static final int FRONT = SpriteID.StandardArmour30.FRONT;
	private static final int BACK = SpriteID.StandardShield30.BACK;

	private final Client client = mock(Client.class);
	private final Map<Integer, SpritePixels> pictures = new HashMap<>();
	private final SpritePixels empty = mock(SpritePixels.class);
	private final WarmthBarHider hider = new WarmthBarHider(client);

	@Before
	public void game()
	{
		when(client.getSpriteOverrides()).thenReturn(pictures);
		when(client.createSpritePixels(any(), anyInt(), anyInt())).thenReturn(empty);
	}

	@Test
	public void bothPicturesAreSwappedOnceAndGoneAfter()
	{
		hider.setHiding(false);
		hider.setHiding(true);
		hider.setHiding(true);
		assertSame(empty, pictures.get(FRONT));
		assertSame(empty, pictures.get(BACK));
		assertEquals(2, pictures.size());
		verify(client, times(1)).resetHealthBarCaches();

		hider.setHiding(false);
		assertTrue(pictures.isEmpty());
		verify(client, times(2)).resetHealthBarCaches();
	}

	/** The Interface Styles plugin swaps the same pictures. */
	@Test
	public void anotherPluginsPicturesComeBack()
	{
		SpritePixels early = mock(SpritePixels.class);
		SpritePixels late = mock(SpritePixels.class);
		pictures.put(FRONT, early);
		hider.setHiding(true);
		pictures.put(BACK, late);
		hider.setHiding(false);
		assertSame(early, pictures.get(FRONT));
		assertSame(late, pictures.get(BACK));
	}
}
