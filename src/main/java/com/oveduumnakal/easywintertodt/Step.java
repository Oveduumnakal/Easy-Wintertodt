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

/** What the player should be doing. */
enum Step
{
	/** Not in the Wintertodt area; nothing to show. */
	OUTSIDE,

	/** The game's own numbers cannot be read, so nothing can be advised. */
	UNREADABLE,

	/** Between rounds, with something still to collect. */
	PREP,

	/** Between rounds, with nothing missing. */
	READY,

	/** Fetch the one item the current step needs. */
	GET,

	/** Light the brazier. */
	LIGHT,

	/** Chop roots, below the points goal. */
	CHOP,

	/** Fletch roots into kindling. */
	FLETCH,

	/** Feed the brazier. */
	FEED,

	/** Chop and burn roots after the points goal is reached. */
	BURN,

	/** Feed now, before the round ends. */
	FINISH,

	/** Walk to the brazier. */
	GO_BRAZIER,

	/** Wait for the brazier to become usable. */
	WAIT_BRAZIER,

	/** Switch to a brazier that is burning. */
	MOVE_BRAZIER,

	/** Free a slot in the bag. */
	MAKE_SPACE,

	/** The round is ending and nothing useful is left. */
	WAIT,

	/** Drink a rejuvenation potion. */
	DRINK,

	/** Warmth is low with no doses; go to the safe area. */
	GO_SAFE,

	/** Heal the downed pyromancer. */
	HEAL,

	/** Repair the brazier. */
	REPAIR,

	/** Relight the brazier. */
	RELIGHT
}
