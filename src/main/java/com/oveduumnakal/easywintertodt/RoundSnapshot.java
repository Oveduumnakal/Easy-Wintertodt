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

import lombok.Builder;
import lombok.Value;

/**
 * One tick's facts, with no RuneLite types. An int said to be unknown at -1 holds -1 when it cannot be read; it is
 * never 0 for that reason. The builder does not apply that: every field left unset is 0, false or
 * null, save the ones with a default of their own.
 */
@Value
@Builder(toBuilder = true)
class RoundSnapshot
{
	/** The game tick this was read on. */
	int tick;

	/** Where the player is in the Wintertodt cycle. */
	RoundPhase phase;

	/** Seconds until the next round starts. */
	int secondsToStart;

	/** Game ticks until the next round starts, from which the seconds are worked out. */
	int ticksToStart;

	/** Points scored this round; -1 when unknown. */
	int points;

	/** How many of the points have not arrived on screen yet, from {@code PointsLag}. */
	int pointsOnTheWay;

	/** The Wintertodt's energy as a percentage; -1 when unknown. */
	int energy;

	/** The player's warmth, 0 to 100; -1 when unknown. */
	int warmth;

	/** Bruma roots in the bag. */
	int roots;

	/** Bruma kindling in the bag. */
	int kindling;

	/** Empty slots in the bag. */
	int freeSlots;

	/** Rejuvenation doses in the bag, over all potions. */
	int doses;

	/** Food in the bag that restores warmth. */
	int food;

	/** Unfinished potions in the bag. */
	int unfinishedPotions;

	/** Bruma herbs in the bag. */
	int herbs;

	/** An axe is carried or equipped. */
	boolean axe;

	/** A knife or fletching knife is in the bag. */
	boolean knife;

	/** A hammer, of any kind that can repair, is carried or equipped. */
	boolean hammer;

	/** A tinderbox, or an item that lights like one, is carried or equipped. */
	boolean tinderbox;

	/**
	 * A fletching knife is carried or equipped, which speeds up fletching after the first root. Unconfirmed in game:
	 * whether it can start fletching without a knife in the bag.
	 */
	boolean fletchingKnife;

	/** Warm items worn. */
	int warmItems;

	/** The player's Firemaking level. */
	int firemakingLevel;

	/** The state of the player's brazier. */
	BrazierState myBrazier;

	/** The pyromancer of the player's brazier is down. */
	boolean myPyromancerDown;

	/** The pyromancer of the player's brazier is too far off to be in view, so there is none to outline. */
	boolean myPyromancerUnseen;

	/**
	 * The player's brazier went out so shortly ago that somebody else will light it before the player can get there,
	 * from {@code RelightWindow}.
	 */
	boolean relightOutOfReach;

	/** How many braziers are burning. */
	int litBraziers;

	/** A brazier other than the player's is burning. */
	boolean otherBrazierLit;

	/** Tiles from the player to their brazier; -1 when unknown. */
	int brazierDistance;

	/** Tiles from the player to the roots and from there to the player's brazier; -1 when unknown. */
	@Builder.Default
	int loadDistance = -1;

	/** The player's brazier is the nearest one and the player is not in the safe area. */
	boolean inCorner;

	/** The player is in the safe area by the doors. */
	boolean inSafeArea;

	/** What the player is doing this tick. */
	Activity activity;

	/**
	 * On the tick an action ran out by itself, the ticks since the last sign of it; 0 on every other tick, from
	 * {@code ActivityModel}.
	 */
	int lapsedTicks;

	/** Seconds left in the round, from {@code RoundForecast}; -1 when unknown. */
	int secondsLeft;

	/** The seconds left were measured from how fast the energy falls, not assumed. */
	boolean forecastMeasured;
}
