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

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

import net.runelite.api.CollisionDataFlag;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The tiles to stand on, on the game's own map of the south-western corner. */
public class SafeTilesTest
{
	/** Solid tiles from the north-west at 1610, 4002 to the south-east at 1626, 3984. */
	private static final String[] MAP = {
		"........######...",
		"........#####...#",
		"........####...##",
		"..#...........###",
		".#...........####",
		".#...........####",
		".###.........####",
		"..#.#........####",
		"...#.............",
		"....#............",
		".....#...........",
		"......#..........",
		".......#.........",
		"........#.##.....",
		".........###.##..",
		"..........##..##.",
		".................",
		".................",
		"................#"
	};

	private static final int WEST = 1610;
	private static final int SOUTH = 3984;
	private static final Rectangle ROOTS = area(1620, 3988, 2);
	private static final Rectangle BRAZIER = area(1620, 3997, 3);

	private static Rectangle area(int x, int y, int size)
	{
		return new Rectangle(x - WEST, y - SOUTH, size, size);
	}

	private static Point at(int x, int y)
	{
		return new Point(x - WEST, y - SOUTH);
	}

	private static SafeTiles tiles(Point from)
	{
		int[][] flags = new int[MAP[0].length()][MAP.length];
		for (int x = 0; x < flags.length; x++)
			for (int y = 0; y < MAP.length; y++)
				if (MAP[MAP.length - 1 - y].charAt(x) == '#')
					flags[x][y] = CollisionDataFlag.BLOCK_MOVEMENT_OBJECT;

		return new SafeTiles(flags, from, Collections.singletonList(BRAZIER));
	}

	private static Point choose(Step step, Point from)
	{
		return StandTile.choose(tiles(from), StandTile.placeOf(step), from, ROOTS, BRAZIER);
	}

	/** The wiki: no snow can fall next to the roots, for want of three by three free tiles. */
	@Test
	public void noSnowReachesTheChoppingTile()
	{
		Point tile = choose(Step.CHOP, at(1622, 3992));
		assertEquals(at(1619, 3989), tile);
		assertEquals(0, tiles(tile).exposure(tile.x, tile.y));

		Point open = at(1619, 3993);
		assertEquals(9, tiles(tile).exposure(open.x, open.y));
	}

	@Test
	public void feedingIsDoneBesideTheBrazier()
	{
		Point tile = choose(Step.FEED, at(1619, 3989));
		assertEquals(1, SafeTiles.distance(tile, BRAZIER));
		assertEquals(1, tiles(tile).exposure(tile.x, tile.y));
	}

	/** Fletching stays at the roots, or keeps out of reach of a breaking brazier once the player has walked there. */
	@Test
	public void fletchingIsDoneWhereThePlayerIs()
	{
		assertEquals(at(1619, 3989), choose(Step.FLETCH, at(1620, 3990)));

		Point tile = choose(Step.FLETCH, at(1621, 3996));
		int away = SafeTiles.distance(tile, BRAZIER);
		assertTrue(away >= 2 && away <= 3);
	}

	/** Moving onto the tile does not make another one the best. */
	@Test
	public void theTileDoesNotMoveWithThePlayer()
	{
		for (Step step : new Step[] {Step.CHOP, Step.FEED, Step.FLETCH, Step.WAIT_BRAZIER})
		{
			Point tile = choose(step, at(1619, 3995));
			assertEquals(step.name(), tile, choose(step, tile));
		}
	}

	@Test
	public void nothingWithinReachGivesNoTile()
	{
		Point alone = at(1612, 4001);
		int[][] flags = new int[MAP[0].length()][MAP.length];
		for (int[] column : flags)
			Arrays.fill(column, CollisionDataFlag.BLOCK_MOVEMENT_OBJECT);

		assertNull(new SafeTiles(flags, alone, Collections.emptyList()).beside(ROOTS, BRAZIER));
	}

	@Test
	public void otherStepsHaveNoTile()
	{
		assertNull(StandTile.placeOf(Step.HEAL));
		assertNull(StandTile.placeOf(Step.DRINK));
		assertNull(StandTile.placeOf(Step.READY));
	}
}
