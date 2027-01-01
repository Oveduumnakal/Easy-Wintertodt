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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.runelite.api.CollisionDataFlag;

/**
 * Finds the tile to stand on where the least can hit the player, from the scene's collision map. By the OSRS wiki,
 * snow falls on three by three tiles around a player and needs all nine to be free, and a breaking brazier hits
 * whoever stands directly next to it. All tiles are scene tiles.
 */
final class SafeTiles
{
	/** The most tiles walked when looking for tiles that can be reached. */
	private static final int REACH = 30;

	private final int[][] flags;
	private final List<Rectangle> filled;
	private final Set<Point> reachable = new HashSet<>();

	/**
	 * The tiles around a player.
	 *
	 * @param flags the scene's collision flags, by x and then y
	 * @param from  where the player stands
	 * @param filled objects nobody can stand in. A brazier is not solid on the map, only fenced in by walls, across
	 *               which it can still be used
	 */
	SafeTiles(int[][] flags, Point from, List<Rectangle> filled)
	{
		this.flags = flags;
		this.filled = filled;
		walk(from);
	}

	/**
	 * The safest tile directly beside an object, from which it can be used.
	 *
	 * @param object  the tiles the object covers
	 * @param towards where the player goes next; the closer of two equally safe tiles wins
	 * @param stay    where the player stands still, kept when no other tile is safer; or {@code null}
	 * @return the tile, or {@code null} when none can be reached
	 */
	Point beside(Rectangle object, Rectangle towards, Point stay)
	{
		List<Point> tiles = new ArrayList<>();
		for (int x = object.x; x < object.x + object.width; x++)
		{
			add(tiles, x, object.y - 1);
			add(tiles, x, object.y + object.height);
		}

		for (int y = object.y; y < object.y + object.height; y++)
		{
			add(tiles, object.x - 1, y);
			add(tiles, object.x + object.width, y);
		}

		return safest(tiles, towards, stay);
	}

	/**
	 * The safest tile near an object but not next to it.
	 *
	 * @param object  the tiles the object covers
	 * @param most    the most tiles away
	 * @param stay    where the player stands still, kept when no other tile is safer; or {@code null}
	 * @return the tile, or {@code null} when none can be reached
	 */
	Point near(Rectangle object, int most, Point stay)
	{
		List<Point> tiles = new ArrayList<>();
		for (int x = object.x - most; x < object.x + object.width + most; x++)
			for (int y = object.y - most; y < object.y + object.height + most; y++)
				if (distance(new Point(x, y), object) >= 2)
					add(tiles, x, y);

		return safest(tiles, object, stay);
	}

	/**
	 * How many of the snowfalls there is room for would hit a tile.
	 *
	 * @param x the scene x
	 * @param y the scene y
	 * @return 0 for a tile no snow can reach, up to 9 in the open
	 */
	int exposure(int x, int y)
	{
		int hits = 0;
		for (int centreX = x - 1; centreX <= x + 1; centreX++)
			for (int centreY = y - 1; centreY <= y + 1; centreY++)
				if (hasRoom(centreX, centreY))
					hits++;

		return hits;
	}

	private Point safest(List<Point> tiles, Rectangle towards, Point stay)
	{
		Point best = null;
		for (Point tile : tiles)
		{
			if (best == null || isBetter(tile, best, towards))
				best = tile;
		}

		if (stay != null && tiles.contains(stay) && exposure(stay.x, stay.y) <= exposure(best.x, best.y))
			return stay;

		return best;
	}

	private boolean isBetter(Point tile, Point best, Rectangle towards)
	{
		int exposure = exposure(tile.x, tile.y);
		int least = exposure(best.x, best.y);
		if (exposure != least)
			return exposure < least;

		return distance(tile, towards) < distance(best, towards);
	}

	private boolean hasRoom(int centreX, int centreY)
	{
		for (int x = centreX - 1; x <= centreX + 1; x++)
			for (int y = centreY - 1; y <= centreY + 1; y++)
				if (!isFree(x, y))
					return false;

		return true;
	}

	private void add(List<Point> tiles, int x, int y)
	{
		Point tile = new Point(x, y);
		if (reachable.contains(tile))
			tiles.add(tile);
	}

	private boolean isFree(int x, int y)
	{
		for (Rectangle object : filled)
			if (object.contains(x, y))
				return false;

		return x >= 0 && y >= 0 && x < flags.length && y < flags[x].length
				&& (flags[x][y] & CollisionDataFlag.BLOCK_MOVEMENT_FULL) == 0;
	}

	/** Finds every tile the player can walk to, one straight step at a time. */
	private void walk(Point from)
	{
		Deque<Point> open = new ArrayDeque<>();
		open.add(from);
		reachable.add(from);
		while (!open.isEmpty())
		{
			Point at = open.remove();
			step(open, from, at, 0, 1, CollisionDataFlag.BLOCK_MOVEMENT_NORTH);
			step(open, from, at, 1, 0, CollisionDataFlag.BLOCK_MOVEMENT_EAST);
			step(open, from, at, 0, -1, CollisionDataFlag.BLOCK_MOVEMENT_SOUTH);
			step(open, from, at, -1, 0, CollisionDataFlag.BLOCK_MOVEMENT_WEST);
		}
	}

	private void step(Deque<Point> open, Point from, Point at, int dx, int dy, int wall)
	{
		Point next = new Point(at.x + dx, at.y + dy);
		boolean inReach = Math.abs(next.x - from.x) <= REACH && Math.abs(next.y - from.y) <= REACH;
		if (inReach && (flags[at.x][at.y] & wall) == 0 && isFree(next.x, next.y) && reachable.add(next))
			open.add(next);
	}

	/** The tiles between a tile and an object: 1 when next to it, corners included. */
	static int distance(Point tile, Rectangle object)
	{
		int x = Math.max(object.x - tile.x, tile.x - (object.x + object.width - 1));
		int y = Math.max(object.y - tile.y, tile.y - (object.y + object.height - 1));
		return Math.max(0, Math.max(x, y));
	}
}
