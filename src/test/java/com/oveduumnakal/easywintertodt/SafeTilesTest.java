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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import net.runelite.api.CollisionDataFlag;
import net.runelite.api.coords.WorldPoint;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
		return StandTile.choose(tiles(from), StandTile.placeOf(step), from, false, ROOTS, BRAZIER);
	}

	/** The south-western map as it is, mirrored east to west, north to south and both: the four corners. */
	private static final class Corner
	{
		private final boolean east;
		private final boolean north;
		private final int[][] flags = new int[MAP[0].length()][MAP.length];
		private final Rectangle roots;
		private final Rectangle brazier;

		private Corner(boolean east, boolean north)
		{
			this.east = east;
			this.north = north;
			for (int x = 0; x < flags.length; x++)
				for (int y = 0; y < MAP.length; y++)
					if (MAP[MAP.length - 1 - y].charAt(x) == '#')
						flags[mirrorX(x)][mirrorY(y)] = CollisionDataFlag.BLOCK_MOVEMENT_OBJECT;

			roots = mirror(ROOTS);
			brazier = mirror(BRAZIER);
		}

		private int mirrorX(int x)
		{
			return east ? flags.length - 1 - x : x;
		}

		private int mirrorY(int y)
		{
			return north ? MAP.length - 1 - y : y;
		}

		private Rectangle mirror(Rectangle area)
		{
			return new Rectangle(east ? flags.length - area.x - area.width : area.x,
					north ? MAP.length - area.y - area.height : area.y, area.width, area.height);
		}

		private SafeTiles tiles(Point from)
		{
			return new SafeTiles(flags, from, Collections.singletonList(brazier));
		}

		private Point choose(Step step, Point from, boolean standing)
		{
			return StandTile.choose(tiles(from), StandTile.placeOf(step), from, standing, roots, brazier);
		}

		/** The tiles from which an object can be used: beside it, not at its corners, and not solid. */
		private List<Point> working(Rectangle object)
		{
			List<Point> tiles = new ArrayList<>();
			for (int x = object.x - 1; x <= object.x + object.width; x++)
			{
				for (int y = object.y - 1; y <= object.y + object.height; y++)
				{
					boolean beside = x >= object.x && x < object.x + object.width;
					boolean level = y >= object.y && y < object.y + object.height;
					if (beside != level && flags[x][y] == 0)
						tiles.add(new Point(x, y));
				}
			}

			return tiles;
		}
	}

	private static List<Corner> corners()
	{
		return Arrays.asList(new Corner(false, false), new Corner(true, false), new Corner(false, true),
				new Corner(true, true));
	}

	@Test
	public void anEquallySafeTileIsNotLeftInAnyCorner()
	{
		for (Corner corner : corners())
		{
			int kept = 0;
			for (Step step : new Step[] {Step.CHOP, Step.FEED})
			{
				for (Point from : corner.working(step == Step.CHOP ? corner.roots : corner.brazier))
				{
					Point elsewhere = corner.choose(step, from, false);
					Point chosen = corner.choose(step, from, true);
					SafeTiles tiles = corner.tiles(from);
					if (tiles.exposure(from.x, from.y) <= tiles.exposure(elsewhere.x, elsewhere.y))
					{
						assertEquals(step + " " + from, from, chosen);
						kept += from.equals(elsewhere) ? 0 : 1;
					}
					else
					{
						assertEquals("a less safe tile is left", elsewhere, chosen);
					}
				}
			}

			assertTrue("some tile is kept that was left before", kept > 0);
		}
	}

	/** A tile that is safe but out of reach of the target is left. */
	@Test
	public void aSafeTileThatCannotBeUsedIsLeft()
	{
		Point from = at(1617, 3989);
		Point tile = StandTile.choose(tiles(from), StandTile.placeOf(Step.CHOP), from, true, ROOTS, BRAZIER);
		assertEquals(at(1619, 3989), tile);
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

		assertNull(new SafeTiles(flags, alone, Collections.emptyList()).beside(ROOTS, BRAZIER, alone));
	}

	@Test
	public void otherStepsHaveNoTile()
	{
		assertNull(StandTile.placeOf(Step.HEAL));
		assertNull(StandTile.placeOf(Step.DRINK));
		assertNull(StandTile.placeOf(Step.READY));
	}

	/** While the player walks past tiles that would do, the outline stays where it was; it moves once they stop. */
	@Test
	public void theTileDoesNotFlipWhileThePlayerWalks()
	{
		DrawnArena game = new DrawnArena();
		game.object(WintertodtIds.BRAZIER_LIT, DrawnArena.MINE);
		game.object(WintertodtIds.ROOTS, DrawnArena.ROOTS);
		game.tools(0, 0);
		game.round(80, 200);
		game.ticks(2);
		StandTile stand = game.injector.getInstance(StandTile.class);
		WorldPoint roots = DrawnArena.ROOTS;
		WorldPoint outlined = stand.get();
		assertNotNull(outlined);

		List<WorldPoint> beside = Arrays.asList(roots.dx(-1), roots.dy(1), roots.dx(1), roots.dy(-1));
		for (WorldPoint step : beside)
		{
			game.at = step;
			game.ticks(1);
			assertEquals("walking over " + step, outlined, stand.get());
		}

		WorldPoint other = beside.get(outlined.equals(beside.get(3)) ? 2 : 3);
		game.at = other;
		game.ticks(2);
		assertEquals("standing on a tile just as safe", other, stand.get());
		game.ticks(3);
		assertEquals(other, stand.get());

		game.at = other.dx(-6);
		game.ticks(1);
		assertEquals("walking away", outlined, stand.get());
	}
}
