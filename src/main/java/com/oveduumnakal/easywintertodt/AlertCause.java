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

/** Why a sound is played. Each has its sound and the text of the optional notification. */
enum AlertCause
{
	/** Warmth fell below the low-warmth level. */
	LOW_WARMTH(Alert.DANGER, "Wintertodt: your warmth is low"),

	/** A round began and there is nothing to warm up with. */
	NO_POTION(Alert.DANGER, "Wintertodt: you have no potion"),

	/** The points goal was just scored. */
	GOAL_REACHED(Alert.GOAL, "Wintertodt: 500 points reached"),

	/** The fletch count is reached, so feeding starts. */
	FLETCHED_ENOUGH(Alert.STEP_DONE, "Wintertodt: fletched enough, feed the brazier"),

	/** The bag is full or the time for chopping is over. */
	CHOPPED_ENOUGH(Alert.STEP_DONE, "Wintertodt: stop chopping"),

	/** Everything in the bag was fed, and there is time for more. */
	BAG_EMPTY(Alert.STEP_DONE, "Wintertodt: bag empty, chop more roots"),

	/** The next round is about to start. */
	ROUND_START(Alert.CLICK_AGAIN, "Wintertodt: the round is about to start"),

	/** The player stopped. */
	IDLE(Alert.CLICK_AGAIN, "Wintertodt: you stopped, click again");

	private final Alert alert;

	private final String message;

	AlertCause(Alert alert, String message)
	{
		this.alert = alert;
		this.message = message;
	}

	/** The sound this cause plays. */
	Alert alert()
	{
		return alert;
	}

	/** The notification's text. */
	String message()
	{
		return message;
	}
}
