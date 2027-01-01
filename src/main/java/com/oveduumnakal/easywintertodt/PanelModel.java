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

/** Everything the card needs, with no RuneLite types. An int said to be unknown at -1 is shown as a dash. */
@Value
@Builder(toBuilder = true)
class PanelModel
{
	/** The between-rounds card, with the tools and potions, instead of the round card. */
	boolean lobby;

	/** The step's name. */
	@Builder.Default
	String title = "";

	/** The line under the title: the points, or a hint. */
	@Builder.Default
	String line = "";

	/** Shown in place of the line where that one does not fit; empty when the line has no shorter form. */
	@Builder.Default
	String shortLine = "";

	/** The short text at the right; empty when there is none. */
	@Builder.Default
	String number = "";

	/** The meaning of the card's colour. */
	@Builder.Default
	Tone tone = Tone.NEUTRAL;

	/** The item picture inside the ring. */
	@Builder.Default
	PanelIcon icon = PanelIcon.NONE;

	/** How far the points scored are on the way to the next reward, 0 to 1. The first one is the points goal. */
	double solid;

	/** The same once the bag is fed, 0 to 1. */
	double faint;

	/** The points goal is scored. */
	boolean secured;

	/** Warmth, 0 to 100; -1 when unknown. */
	int warmth;

	/** The warmth that counts as low, marked on the bar; 0 for no mark. */
	int warmthMark;

	/** The warmth one click on the hovered potion or food restores, shown ahead of the bar; 0 for none. */
	int warmthGain;

	/** Warmth is below the mark. */
	boolean warmthLow;

	/** The Wintertodt's energy, 0 to 100; -1 when unknown. */
	int energy;

	/** About how many seconds the round will still last; -1 when that has not been measured. */
	@Builder.Default
	int secondsLeft = -1;

	/** The points goal was scored just now, so the ring pulses. */
	boolean cheering;

	/** Milliseconds until the next round; -1 when unknown. */
	long countdown;

	/** An axe is carried. */
	boolean axe;

	/** A knife is carried. */
	boolean knife;

	/** A tinderbox is carried. */
	boolean tinderbox;

	/** A hammer is carried. */
	boolean hammer;

	/** The hammer is one of the tools the player wants. */
	boolean showHammer;

	/** The knife is one of the tools the player wants. */
	@Builder.Default
	boolean showKnife = true;

	/** The tinderbox is one of the tools the player wants. */
	@Builder.Default
	boolean showTinderbox = true;

	/** Rejuvenation doses carried. */
	int doses;

	/** Rejuvenation doses wanted. */
	int dosesWanted;

	/** Warm items worn. */
	int warmItems;

	/** Nothing to warm up with is carried in a round, which puts a red potion on the card. */
	boolean noPotion;

	/** Rewards owed at the reward cart; -1 to leave them out. */
	@Builder.Default
	int rewards = -1;

	/** Rewards the last round paid, for a few seconds after it; 0 otherwise. */
	int rewardsEarned;

	/** The card's edge flashes, because the player has stopped. */
	boolean flashing;

	/** The last round's result, for a few seconds after it; empty otherwise. */
	@Builder.Default
	String result = "";
}
