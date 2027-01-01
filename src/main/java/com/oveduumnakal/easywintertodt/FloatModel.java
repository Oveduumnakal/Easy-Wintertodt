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

/** What a small card floating over something in the scene shows, with no RuneLite types. */
@Value
@Builder(toBuilder = true)
class FloatModel
{
	/** The seconds before a round that are counted down over the brazier. */
	static final int LAST_SECONDS = 5;

	/** The upper line. */
	@Builder.Default
	String title = "";

	/** The lower, larger line. */
	@Builder.Default
	String number = "";

	/** The meaning of the number's colour. */
	@Builder.Default
	Tone tone = Tone.NEUTRAL;

	/** The item picture inside the ring. */
	@Builder.Default
	PanelIcon icon = PanelIcon.NONE;

	/** Whether the points ring is drawn around the picture. */
	boolean ring;

	/** How far the points scored are on the way to the next reward, 0 to 1. The first one is the points goal. */
	double solid;

	/** The same once the bag is fed, 0 to 1. */
	double faint;

	/** The points goal is scored. */
	boolean secured;

	/** The player has stopped, so the card's edge flashes. */
	boolean flashing;

	/**
	 * The card for a step with something to count, taken from the main card so the two always agree.
	 *
	 * @param card what the main card shows
	 * @param advice what the player is being told to do
	 * @return the card, or {@code null} when the step has nothing to count
	 */
	static FloatModel of(PanelModel card, Advice advice)
	{
		if (anchor(advice) == null || card.getNumber().isEmpty())
			return null;

		return builder()
				.title(card.getTitle())
				.number(card.getNumber())
				.tone(card.getTone())
				.icon(card.getIcon())
				.ring(true)
				.solid(card.getSolid())
				.faint(card.getFaint())
				.secured(card.isSecured())
				.flashing(card.isFlashing())
				.build();
	}

	/**
	 * The card over the brazier just before a round.
	 *
	 * @param millis the milliseconds until the round starts, or -1 when not counting
	 * @return the card, or {@code null} outside the last {@link #LAST_SECONDS} seconds
	 */
	static FloatModel start(long millis)
	{
		if (millis <= 0 || millis > LAST_SECONDS * 1000)
			return null;

		return builder()
				.title("Round starts in")
				.number(Long.toString((millis + 999) / 1000))
				.tone(Tone.ACTION)
				.icon(PanelIcon.TINDERBOX)
				.ring(true)
				.solid(millis / (LAST_SECONDS * 1000.0))
				.build();
	}

	/**
	 * The card over a brazier that just went out, with the time left to start lighting it.
	 *
	 * @param millis the time left in milliseconds
	 * @return the card, or {@code null} when the time is up
	 */
	static FloatModel relight(long millis)
	{
		if (millis <= 0)
			return null;

		long tenths = (millis + 99) / 100;
		return builder()
				.title("Relight +" + StepAdvisor.FIX_POINTS)
				.number(tenths / 10 + "." + tenths % 10 + "s")
				.tone(Tone.ACTION)
				.icon(PanelIcon.TINDERBOX)
				.ring(true)
				.solid((double) millis / RelightWindow.MILLIS)
				.build();
	}

	/**
	 * Whether the time to relight is counted down. Warmth and a downed pyromancer come first, a player already
	 * lighting the brazier is in time, and one who cannot get there in time is not shown it.
	 *
	 * @param s        the tick
	 * @param settings the settings
	 * @param advice   what the player is being told to do
	 * @return true to count down
	 */
	static boolean isRelightCounted(RoundSnapshot s, AdvisorSettings settings, Advice advice)
	{
		Step step = advice.getStep();
		return (step == Step.RELIGHT || step == Step.CHOP || step == Step.BURN)
				&& s.getActivity() != Activity.LIGHTING
				&& StepAdvisor.offersRelight(s, settings);
	}

	/**
	 * The card over the reward cart.
	 *
	 * @param rewards the rewards owed
	 * @return the card
	 */
	static FloatModel rewards(int rewards)
	{
		return builder()
				.title(rewards == 1 ? "Reward" : "Rewards")
				.number(Integer.toString(rewards))
				.tone(rewards > 0 ? Tone.ACTION : Tone.NEUTRAL)
				.icon(PanelIcon.REWARD)
				.build();
	}

	/**
	 * What the card for some advice floats over. Drinking is done where the player works, so its card takes the place
	 * of the one for the bag.
	 *
	 * @param advice what the player is being told to do
	 * @return the target, or {@code null} for no card
	 */
	static Target anchor(Advice advice)
	{
		if (advice.getStep() == Step.DRINK)
			return advice.getBagStep() == null ? null : anchor(advice.getBagStep());

		return anchor(advice.getStep());
	}

	/**
	 * What a step's card floats over. Fletching has no place of its own, so it goes over the brazier the kindling is
	 * for.
	 *
	 * @param step the step
	 * @return the target, or {@code null} for a step with nothing to count
	 */
	static Target anchor(Step step)
	{
		switch (step)
		{
			case CHOP:
			case BURN:
				return Target.ROOTS;
			case FLETCH:
			case FEED:
			case FINISH:
			case WAIT_BRAZIER:
			case LIGHT:
			case RELIGHT:
			case REPAIR:
				return Target.MY_BRAZIER;
			case MOVE_BRAZIER:
				return Target.LIT_BRAZIER;
			default:
				return null;
		}
	}
}
