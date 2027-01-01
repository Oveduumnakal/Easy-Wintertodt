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
 * Which brazier is the player's: the one they stop beside between rounds or are next to when a round starts, else last
 * round's, else the nearest. It changes when the player lights, repairs or feeds another, chops at another corner's
 * roots, or arrives at a lit one they were sent to. A player who is elsewhere at their first round's start, such as at
 * the crates, has not chosen yet, so the choice follows them. Only the spot is kept, since the object is replaced
 * whenever the brazier changes.
 */
final class BrazierChoice
{
	/** The most tiles from a brazier's centre at which an action counts as being done to it. Unconfirmed in game. */
	static final int WORKING_RANGE = 5;

	/** The most tiles from a brazier at which roots belong to its corner. The next corner is about 17 tiles away. */
	static final int CORNER_RANGE = 12;

	/** Ticks of chopping that show the player means to work in a corner. */
	static final int CHOP_TICKS = 3;

	private WorldPoint point;
	private boolean locked;

	/** Ticks in a row spent chopping. */
	private int chopTicks;

	/**
	 * Takes in one tick.
	 *
	 * @param player     where the player stands
	 * @param braziers   the spots of every brazier seen
	 * @param activity   what the player is doing
	 * @param roundStart whether a round started on this tick with the player here; joining a running round is
	 *                   not a start, so the choice follows the player until they use a brazier
	 * @param waiting    whether this is the wait between rounds, in which stopping beside a brazier picks it; walking
	 *                   past one does not
	 */
	void update(WorldPoint player, Collection<WorldPoint> braziers, Activity activity, boolean roundStart,
			boolean waiting)
	{
		WorldPoint nearest = nearest(player, braziers);
		int away = nearest == null ? Integer.MAX_VALUE : player.distanceTo2D(nearest);
		boolean working = activity == Activity.LIGHTING || activity == Activity.REPAIRING
				|| activity == Activity.FEEDING;
		chopTicks = activity == Activity.CHOPPING ? chopTicks + 1 : 0;
		boolean stopped = waiting && activity != Activity.MOVING;
		boolean here = away <= WORKING_RANGE && (working || roundStart || stopped);
		if (here || away <= CORNER_RANGE && chopTicks >= CHOP_TICKS)
		{
			point = nearest;
			locked = true;
		}
		else if (nearest != null && (point == null || !locked))
		{
			point = nearest;
		}
	}

	/**
	 * Takes a brazier as the player's.
	 *
	 * @param brazier its spot
	 */
	void choose(WorldPoint brazier)
	{
		point = brazier;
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
		chopTicks = 0;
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
