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

/** Works out the warmth percentage below which it is time to drink. */
final class WarmthLevel
{
	/** The highest automatic level, since one dose restores 30 percent. */
	static final int MAX = 70;

	/** The most warm items that count. */
	private static final int MAX_WARM_ITEMS = 4;

	/** The most that lit braziers can take off a standard hit, in the game's formula. */
	private static final int MAX_BRAZIER_HELP = 6;

	/** How far above the level warmth must climb by itself before a warning ends, so that it cannot flicker. */
	private static final int RECOVERY = 5;

	/** A rise in one tick that only a dose gives. */
	private static final int DOSE_JUMP = 20;

	private WarmthLevel()
	{
	}

	/**
	 * Returns the lowest level that one snowfall hit plus one standard hit cannot bring to 0, at most {@link #MAX}.
	 * Numbers of warm items or lit braziers below 0 (unknown) count as none, which is the careful choice, and an
	 * unknown Firemaking level gives {@link #MAX}. The hit formulas are the OSRS wiki's, in tenths of a percent: hits
	 * of 21.9 and 7.3 percent fit the ones logged at Firemaking 82 with four warm items.
	 */
	static int automatic(int firemakingLevel, int warmItems, int litBraziers)
	{
		if (firemakingLevel <= 0)
			return MAX;

		int warm = Math.max(0, Math.min(MAX_WARM_ITEMS, warmItems));
		int help = Math.min(MAX_BRAZIER_HELP, 2 * Math.max(0, litBraziers));
		int snowfall = 3 * ((10 - warm) * 1000 / firemakingLevel);
		int standard = (16 - warm - help) * 1000 / firemakingLevel;
		return Math.min(MAX, (snowfall + standard) / 10 + 1);
	}

	/**
	 * Returns whether warmth stays above 0 through every standard hit that can still land in a time. Snowfall is left
	 * out: it is announced and can be stepped away from. Shrapnel from a shattering brazier is left out too. It is
	 * announced the same way, but it hits a player standing right by the brazier, so true does not promise living
	 * through every hit.
	 *
	 * @param warmth the warmth now
	 * @param seconds the time to get through
	 * @param firemakingLevel the player's level; 0 or less when unknown, which is never safe
	 * @param warmItems the warm items worn
	 * @param litBraziers the braziers burning
	 */
	static boolean survives(int warmth, double seconds, int firemakingLevel, int warmItems, int litBraziers)
	{
		if (warmth < 0 || firemakingLevel <= 0)
			return false;

		int warm = Math.max(0, Math.min(MAX_WARM_ITEMS, warmItems));
		int help = Math.min(MAX_BRAZIER_HELP, 2 * Math.max(0, litBraziers));
		int standard = (16 - warm - help) * 1000 / firemakingLevel;
		int hits = (int) (seconds / Timings.STANDARD_HIT) + 1;
		return warmth * 10 > hits * standard;
	}

	/**
	 * Returns whether a low-warmth warning is over: warmth is well above the level, or a dose just lifted it to the
	 * level or above.
	 *
	 * @param before the last known warmth, -1 when there is none
	 * @param now the warmth now
	 * @param level the low-warmth level
	 */
	static boolean recovered(int before, int now, int level)
	{
		if (now >= Math.min(100, level + RECOVERY))
			return true;

		return before >= 0 && now >= level && now - before >= DOSE_JUMP;
	}

	/** Returns {@code override} when it is above 0, else the automatic level. */
	static int effective(int override, int firemakingLevel, int warmItems, int litBraziers)
	{
		if (override > 0)
			return override;

		return automatic(firemakingLevel, warmItems, litBraziers);
	}
}
