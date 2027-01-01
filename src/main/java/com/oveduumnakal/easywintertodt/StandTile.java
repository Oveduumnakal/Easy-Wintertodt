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
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameObject;
import net.runelite.api.Player;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;

/** Keeps the tile that is safest for the current step, worked out by {@link SafeTiles}. Client thread only. */
@Singleton
final class StandTile
{
	/** The most tiles from the brazier to fletch or wait at. */
	private static final int NEAR = 3;

	/** Where a step is done. */
	enum Place
	{
		/** Beside the roots. */
		ROOTS,

		/** Beside the brazier. */
		BRAZIER,

		/** Away from the brazier, but close to it. */
		NEAR_BRAZIER,

		/** Beside the roots while the player is still there, else close to the brazier. */
		EITHER
	}

	private final Client client;
	private final ArenaTracker arena;
	private WorldPoint tile;

	/** Where the player was at the last step that had a tile. */
	private WorldPoint last;

	@Inject
	StandTile(Client client, ArenaTracker arena)
	{
		this.client = client;
		this.arena = arena;
	}

	/**
	 * Works out the tile for this tick.
	 *
	 * @param step the step advised
	 */
	void update(Step step)
	{
		tile = null;
		WorldPoint before = last;
		last = null;
		Place place = placeOf(step);
		Player player = client.getLocalPlayer();
		if (place == null || player == null)
			return;

		TileObject roots = arena.object(Target.ROOTS);
		TileObject brazier = arena.object(step == Step.MOVE_BRAZIER ? Target.LIT_BRAZIER : Target.MY_BRAZIER);
		WorldView view = client.getTopLevelWorldView();
		CollisionData[] maps = view.getCollisionMaps();
		if (!(roots instanceof GameObject) || !(brazier instanceof GameObject) || maps == null
				|| maps[view.getPlane()] == null)
			return;

		last = player.getWorldLocation();
		boolean standing = last.equals(before);
		LocalPoint at = player.getLocalLocation();
		Point from = new Point(at.getSceneX(), at.getSceneY());
		SafeTiles tiles = new SafeTiles(maps[view.getPlane()].getFlags(), from, arena.brazierTiles());
		Point best = choose(tiles, place, from, standing, ArenaTracker.tiles((GameObject) roots),
				ArenaTracker.tiles((GameObject) brazier));
		if (best != null)
			tile = WorldPoint.fromScene(view, best.x, best.y, view.getPlane());
	}

	/** The tile, or null when the step has none. */
	WorldPoint get()
	{
		return tile;
	}

	/** Shows no tile. */
	void clear()
	{
		tile = null;
		last = null;
	}

	/**
	 * Picks the tile for a place.
	 *
	 * @param tiles    the tiles around the player
	 * @param place    where the step is done
	 * @param from     where the player is
	 * @param standing whether the player has stood there since the last tick; their tile then wins over one that is no
	 *                 safer. A walking player keeps the outline they are heading for
	 * @param roots    the tiles of the roots
	 * @param brazier the tiles of the brazier
	 * @return the tile, or {@code null} when none can be reached
	 */
	static Point choose(SafeTiles tiles, Place place, Point from, boolean standing, Rectangle roots,
			Rectangle brazier)
	{
		Point stay = standing ? from : null;
		boolean atRoots = SafeTiles.distance(from, roots) <= SafeTiles.distance(from, brazier);
		if (place == Place.ROOTS || place == Place.EITHER && atRoots)
			return tiles.beside(roots, brazier, stay);

		return place == Place.BRAZIER ? tiles.beside(brazier, roots, stay) : tiles.near(brazier, NEAR, stay);
	}

	/**
	 * Where a step is done.
	 *
	 * @param step the step
	 * @return the place, or {@code null} for a step that is done anywhere or is over at once
	 */
	static Place placeOf(Step step)
	{
		switch (step)
		{
			case CHOP:
			case BURN:
				return Place.ROOTS;
			case FLETCH:
				return Place.EITHER;
			case FEED:
			case FINISH:
			case LIGHT:
			case RELIGHT:
			case REPAIR:
			case MOVE_BRAZIER:
				return Place.BRAZIER;
			case WAIT_BRAZIER:
				return Place.NEAR_BRAZIER;
			default:
				return null;
		}
	}
}
