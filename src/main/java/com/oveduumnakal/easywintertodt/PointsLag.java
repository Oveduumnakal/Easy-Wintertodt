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

/**
 * Evens out feeding: on some ticks an item leaves the bag one tick before its points arrive, which for that tick makes
 * the goal look further away than it is. The points on their way are added until they arrive, for one tick at most.
 */
final class PointsLag
{
	private int lastPoints = -1;
	private int lastRoots;
	private int lastKindling;
	private Activity lastActivity;
	private int due;
	private int dueTick;

	/**
	 * Takes one tick. Call once a game tick.
	 *
	 * @param s the tick's facts
	 * @return the same facts, with points that are on their way already counted
	 */
	RoundSnapshot settle(RoundSnapshot s)
	{
		if (s.getPhase() != RoundPhase.ACTIVE || s.getPoints() < 0)
		{
			reset();
			return s;
		}

		if (lastPoints >= 0)
		{
			due = s.getTick() - dueTick > 1 ? 0 : due;
			int fed = fed(s);
			if (fed > 0)
				dueTick = s.getTick();

			due = Math.max(0, due + fed - Math.max(0, s.getPoints() - lastPoints));
		}

		lastPoints = s.getPoints();
		lastRoots = s.getRoots();
		lastKindling = s.getKindling();
		lastActivity = s.getActivity();
		if (due == 0)
			return s;

		return s.toBuilder()
				.points(s.getPoints() + due)
				.pointsOnTheWay(due)
				.build();
	}

	/** Forgets everything. */
	void reset()
	{
		lastPoints = -1;
		lastActivity = null;
		due = 0;
	}

	/**
	 * What the items that left the bag on this tick are worth; fletching and dropping do not count. A cold hit can
	 * end the feeding on the very tick an item leaves, so the tick after feeding counts too.
	 */
	private int fed(RoundSnapshot s)
	{
		int roots = lastRoots - s.getRoots();
		int kindling = lastKindling - s.getKindling();
		boolean feeding = s.getActivity() == Activity.FEEDING || lastActivity == Activity.FEEDING;
		if (!feeding || roots < 0 || kindling < 0)
			return 0;

		return FletchPlan.bagPoints(roots, kindling);
	}
}
