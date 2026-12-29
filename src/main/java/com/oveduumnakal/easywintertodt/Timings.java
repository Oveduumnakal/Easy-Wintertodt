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
 * How long things take, in seconds. Chopping, fletching with a fletching knife and feeding were timed in game at three
 * game ticks each; the rest are the wiki's or our own choice.
 */
final class Timings
{
	/** Chopping one root, at full speed; a low level with a poor axe is slower. */
	static final double CHOP = 1.8;

	/** Fletching one root with a knife, and the first root with a fletching knife. Unconfirmed in game. */
	static final double FLETCH_KNIFE = 2.4;

	/** Fletching one root with a fletching knife, from the second on. */
	static final double FLETCH_FAST = 1.8;

	/** Feeding one item into a brazier. */
	static final double FEED = 1.8;

	/** Walking or running one tile, counted as one tick. Unconfirmed in game. */
	static final double WALK_TILE = 0.6;

	/** Running one tile, for trips with an empty bag, where the spare time covers a player who walks. */
	static final double RUN_TILE = 0.3;

	/** Lighting a brazier once beside it, with the click. */
	static final double LIGHT = 2.4;

	/** Fetching a tool from the crates and coming back, about 16 tiles each way. */
	static final double TOOL_TRIP = 12;

	/** Making a potion at the crates and coming back. Two potions took 13 seconds without the way back. */
	static final double POTION_TRIP = 15;

	/** Game time between two standard hits, from the wiki's 10 ticks. */
	static final double STANDARD_HIT = 6;

	/** Spare time kept at the end of a round. */
	static final double MARGIN = 3;

	/** The distance assumed when the real one is unknown. */
	private static final int UNKNOWN_TILES = 10;

	private Timings()
	{
	}

	/** Returns the time to fletch {@code count} roots in one go. */
	static double fletch(int count, boolean fletchingKnife)
	{
		if (count <= 0)
			return 0;

		return FLETCH_KNIFE + (count - 1) * (fletchingKnife ? FLETCH_FAST : FLETCH_KNIFE);
	}

	/** Returns the time to feed {@code items} items. */
	static double feed(int items)
	{
		return Math.max(0, items) * FEED;
	}

	/** Returns the time to run {@code tiles} tiles; an unknown distance (-1) counts as 10 tiles. */
	static double run(int tiles)
	{
		return (tiles < 0 ? UNKNOWN_TILES : tiles) * RUN_TILE;
	}

	/** Returns the time to move {@code tiles} tiles; an unknown distance (-1) counts as 10 tiles. */
	static double walk(int tiles)
	{
		return (tiles < 0 ? UNKNOWN_TILES : tiles) * WALK_TILE;
	}
}
