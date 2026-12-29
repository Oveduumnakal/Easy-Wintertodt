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

import java.util.Collections;
import java.util.Set;

import lombok.Builder;
import lombok.Value;

/** What to show this tick. The builder starts with empty texts and empty sets. */
@Value
@Builder(toBuilder = true)
class Advice
{
	/** What the player should be doing. */
	Step step;

	/**
	 * What the bag calls for, also while a step such as drinking or healing goes before it; {@code null} when that is
	 * not known.
	 */
	Step bagStep;

	/** The step's name, at most 16 characters. */
	@Builder.Default
	String title = "";

	/** The short text at the right, such as "9 left" or "+75"; empty when there is none. */
	@Builder.Default
	String number = "";

	/** When not empty, replaces the points line, such as "40 short: heal +75". */
	@Builder.Default
	String hint = "";

	/** The meaning of the card's colour. */
	Tone tone;

	/** The item picture on the card. */
	PanelIcon icon;

	/** The next clicks, outlined with a glow. */
	@Builder.Default
	Set<Target> targets = Collections.emptySet();

	/** The targets that are only missing supplies, shown along with the step's own next click. */
	@Builder.Default
	Set<Target> supplies = Collections.emptySet();

	/** Second cues while gathering, outlined with no glow. */
	@Builder.Default
	Set<Target> outlines = Collections.emptySet();

	/** A round is on and there is nothing in the bag to warm up with, though the player wants potions. */
	boolean noPotion;

	/** The points goal is out of reach this round, so plain roots are burned. */
	boolean xpOnly;

	/** The bag is being emptied, as opposed to filled. */
	boolean processing;

	/** The warmth percentage that counts as low. */
	int lowWarmthLevel;
}
