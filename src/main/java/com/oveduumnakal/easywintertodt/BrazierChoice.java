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

import java.util.Collection;

import net.runelite.api.coords.WorldPoint;

/**
 * Which brazier is the player's: last round's, else the nearest, locked when a round starts with the player next to
 * it, and changed when the player lights, repairs or feeds another. A player who is still elsewhere at the start, such
 * as at the crates, has not chosen yet, so the choice follows them until they use a brazier. Only the spot is kept,
 * since the object is replaced whenever the brazier changes.
 */
final class BrazierChoice
{
	/** The most tiles from a brazier's centre at which an action counts as being done to it. Unconfirmed in game. */
	static final int WORKING_RANGE = 5;

	private WorldPoint point;
	private boolean locked;

	/**
	 * Takes in one tick.
	 *
	 * @param player     where the player stands
	 * @param braziers   the spots of every brazier seen
	 * @param activity   what the player is doing
	 * @param roundStart whether a round started on this tick with the player here; joining a running round is
	 *                   not a start, so the choice follows the player until they use a brazier
	 */
	void update(WorldPoint player, Collection<WorldPoint> braziers, Activity activity, boolean roundStart)
	{
		WorldPoint nearest = nearest(player, braziers);
		boolean working = activity == Activity.LIGHTING || activity == Activity.REPAIRING
				|| activity == Activity.FEEDING;
		if (nearest != null && working && player.distanceTo2D(nearest) <= WORKING_RANGE)
		{
			point = nearest;
			locked = true;
		}
		else if (nearest != null && (point == null || !locked))
		{
			point = nearest;
		}

		if (roundStart && point != null && player != null && player.distanceTo2D(point) <= WORKING_RANGE)
			locked = true;
	}

	/**
	 * The player's brazier.
	 *
	 * @return its spot, or {@code null} before any brazier has been seen
	 */
	WorldPoint point()
	{
		return point;
	}

	/** Forgets the brazier, for a new visit. */
	void reset()
	{
		point = null;
		locked = false;
	}

	/**
	 * The closest of some spots.
	 *
	 * @param from   where to measure from
	 * @param points the spots
	 * @return the closest one, or {@code null} when there are none or {@code from} is {@code null}
	 */
	static WorldPoint nearest(WorldPoint from, Collection<WorldPoint> points)
	{
		if (from == null)
			return null;

		WorldPoint best = null;
		int distance = Integer.MAX_VALUE;
		for (WorldPoint candidate : points)
		{
			int away = from.distanceTo2D(candidate);
			if (away < distance)
			{
				best = candidate;
				distance = away;
			}
		}

		return best;
	}
}
