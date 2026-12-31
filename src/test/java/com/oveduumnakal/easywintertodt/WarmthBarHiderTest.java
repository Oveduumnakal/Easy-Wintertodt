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

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.Before;
import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.SpriteID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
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

	/** Interface Styles takes its pictures out or puts them in again after a change of one of its settings. */
	@Test
	public void aPictureTakenAwayWhileHidingIsHiddenAgain()
	{
		SpritePixels early = mock(SpritePixels.class);
		pictures.put(FRONT, early);
		hider.setHiding(true);
		pictures.remove(FRONT);
		pictures.remove(BACK);
		hider.setHiding(true);
		assertSame(empty, pictures.get(FRONT));
		assertSame(empty, pictures.get(BACK));
		verify(client, times(2)).resetHealthBarCaches();

		hider.setHiding(true);
		verify(client, times(2)).resetHealthBarCaches();

		hider.setHiding(false);
		assertTrue("the other plugin has nothing there any more", pictures.isEmpty());
	}

	@Test
	public void aPictureChangedWhileHidingIsGivenBack()
	{
		SpritePixels early = mock(SpritePixels.class);
		SpritePixels late = mock(SpritePixels.class);
		pictures.put(FRONT, early);
		hider.setHiding(true);
		pictures.put(FRONT, late);
		pictures.put(BACK, late);
		hider.setHiding(true);
		assertSame(empty, pictures.get(FRONT));
		assertSame(empty, pictures.get(BACK));

		hider.setHiding(false);
		assertSame(late, pictures.get(FRONT));
		assertSame(late, pictures.get(BACK));
	}

	@Test
	public void everyWayOutGivesBackWhatCameWhileHiding() throws Exception
	{
		List<Consumer<DrawnArena>> ways = Arrays.asList(
				game -> doReturn(BarsPosition.UI).when(game.config)
						.barsPosition(),
				game -> game.state(GameState.HOPPING),
				game -> game.state(GameState.LOGIN_SCREEN),
				game -> game.at = new WorldPoint(3200, 3200, 0),
				game -> restart(game));
		for (int way = 0; way < ways.size(); way++)
		{
			DrawnArena game = new DrawnArena();
			doReturn(BarsPosition.OVERHEAD).when(game.config)
					.barsPosition();
			game.round(80, 200);
			game.ticks(2);
			SpritePixels late = mock(SpritePixels.class);
			game.pictures.put(FRONT, late);
			game.ticks(1);
			assertNotSame("way " + way, late, game.pictures.get(FRONT));

			ways.get(way)
					.accept(game);
			if (way == 0 || way == 3)
				game.ticks(1);

			assertSame("way " + way, late, game.pictures.get(FRONT));
			assertNull("way " + way, game.pictures.get(BACK));
		}
	}

	private static void restart(DrawnArena game)
	{
		try
		{
			game.restart();
		}
		catch (Exception e)
		{
			throw new IllegalStateException(e);
		}
	}
}
