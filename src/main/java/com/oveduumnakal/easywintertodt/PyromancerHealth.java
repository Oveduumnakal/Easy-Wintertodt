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
import java.util.Set;

/**
 * Remembers how healthy each pyromancer is. The game only tells for a few seconds after a hit or a heal, so the last
 * health it told holds until it tells another. One it has told nothing about counts as healthy.
 * <p>
 * That health is up to date for one who has been in view since the wait before the round. For one who was out of view,
 * or is first seen in mid-round, it is old until the game tells it again.
 */
final class PyromancerHealth
{
	/** The ticks in a row one must be missing to be out of view, so the one tick a scene reload takes is not. */
	private static final int GONE_TICKS = 2;

	private final Map<Integer, Double> shares = new HashMap<>();

	/** Those whose health is up to date, with the ticks in a row each has been missing. */
	private final Map<Integer, Integer> upToDate = new HashMap<>();

	/**
	 * Takes who is in view. Call once every game tick in the arena, also when the round cannot be read.
	 *
	 * @param inView the pyromancers' numbers in the world
	 */
	void watch(Set<Integer> inView)
	{
		upToDate.replaceAll((index, missing) -> inView.contains(index) ? 0 : missing + 1);
		upToDate.values()
				.removeIf(missing -> missing >= GONE_TICKS);
	}

	/**
	 * Forgets everyone's health, as they are all healthy between rounds. What is known of those in view is up to date.
	 *
	 * @param inView the pyromancers' numbers in the world
	 */
	void heal(Set<Integer> inView)
	{
		shares.clear();
		inView.forEach(index -> upToDate.put(index, 0));
	}

	/**
	 * Takes what the game tells about a pyromancer. Call once a game tick for each in view.
	 *
	 * @param index the pyromancer's number in the world
	 * @param down  she is down, which is no health at all
	 * @param ratio her health in parts of the scale, or -1 when the game does not tell
	 * @param scale the parts a full health bar has
	 */
	void update(int index, boolean down, int ratio, int scale)
	{
		boolean told = down || ratio > 0 && scale > 0;
		if (told)
		{
			shares.put(index, down ? 0 : Math.min(1, (double) ratio / scale));
			upToDate.put(index, 0);
		}
		else if (share(index) == 0)
		{
			shares.remove(index);
		}
	}

	/**
	 * How healthy a pyromancer is.
	 *
	 * @param index the pyromancer's number in the world
	 * @return 0 when she is down, to 1 for full health
	 */
	double share(int index)
	{
		return shares.getOrDefault(index, 1.0);
	}

	/**
	 * Whether what {@link #share} gives may no longer be true.
	 *
	 * @param index the pyromancer's number in the world
	 * @return true when she has not been watched and the game has told nothing since
	 */
	boolean isOld(int index)
	{
		return !upToDate.containsKey(index);
	}

	/** Forgets everything, for a new visit. */
	void reset()
	{
		shares.clear();
		upToDate.clear();
	}
}
