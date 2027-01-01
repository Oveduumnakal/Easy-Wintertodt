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

import java.awt.Color;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * What the two highlight overlays draw, settled once a game tick from the advice, so drawing decides nothing. Client
 * thread only.
 */
@Singleton
final class HighlightState
{
	/** The colour of a heal. */
	static final Color HEAL = new Color(96, 168, 255);

	/** The colour of low warmth, unless the player picks another. */
	static final Color DANGER = new Color(255, 76, 76);

	private Set<Target> targets = Collections.emptySet();
	private Set<Target> outlines = Collections.emptySet();
	private Color color = DANGER;
	private Color danger = DANGER;
	private boolean noPotion;
	private boolean urgent;
	private boolean busy;

	@Inject
	HighlightState()
	{
	}

	/**
	 * Takes in one tick's advice.
	 *
	 * @param advice   what the player is being told
	 * @param activity what the player is doing
	 * @param normal   the chosen highlight colour
	 * @param cold     the chosen colour of low warmth and of a missing potion
	 * @param nextStep whether the next step is highlighted
	 * @param supplies whether missing supplies are highlighted
	 */
	void update(Advice advice, Activity activity, Color normal, Color cold, boolean nextStep, boolean supplies)
	{
		if (advice.getStep() == Step.OUTSIDE)
		{
			clear();
			return;
		}

		danger = cold;
		noPotion = advice.isNoPotion();
		targets = shown(advice.getTargets(), advice.getSupplies(), nextStep, supplies);
		if (advice.getStep() == Step.MAKE_SPACE && nextStep)
			targets.add(Target.BAG_DROP);

		outlines = shown(advice.getOutlines(), advice.getOutlines(), nextStep, supplies);
		outlines.removeAll(targets);
		color = colorOf(advice.getTone(), normal, cold);
		urgent = advice.getTone() == Tone.DANGER;
		busy = doing(advice.getStep(), activity);
	}

	/** Highlights nothing. */
	void clear()
	{
		targets = Collections.emptySet();
		outlines = Collections.emptySet();
		urgent = false;
		busy = false;
	}

	/** The next clicks, outlined with a glow. */
	Set<Target> targets()
	{
		return targets;
	}

	/** The second cues. */
	Set<Target> outlines()
	{
		return outlines;
	}

	/** The colour of the next click. */
	Color color()
	{
		return color;
	}

	/**
	 * The colour of one of the next clicks. What makes the potion that is missing keeps the danger colour.
	 *
	 * @param target the target
	 * @return its colour
	 */
	Color color(Target target)
	{
		return noPotion && isPotionPart(target) ? danger : color;
	}

	/**
	 * Whether a target fades out while the player does the step. Supplies do not: they are still missing.
	 *
	 * @param target the target
	 * @return true when it fades
	 */
	static boolean isFading(Target target)
	{
		return !isSupply(target);
	}

	/** The next click in the bag, or {@code null} when there is none or the player is already doing it. */
	Target bagTarget()
	{
		if (busy)
			return null;

		for (Target target : targets)
		{
			if (target == Target.BAG_POTION || target == Target.BAG_FOOD || target == Target.BAG_FLETCH
					|| target == Target.BAG_MIX || target == Target.BAG_DROP)
				return target;
		}

		return null;
	}

	/** Whether the glow should hurry. */
	boolean isUrgent()
	{
		return urgent;
	}

	/** Whether the player is already doing the step, so its highlight fades out. */
	boolean isBusy()
	{
		return busy;
	}

	/**
	 * Whether an activity is the one a step asks for.
	 *
	 * @param step     the step
	 * @param activity what the player is doing
	 * @return true when there is nothing left to click
	 */
	static boolean doing(Step step, Activity activity)
	{
		if (activity == null)
			return false;

		switch (step)
		{
			case CHOP:
			case BURN:
				return activity == Activity.CHOPPING;
			case FLETCH:
				return activity == Activity.FLETCHING;
			case FEED:
			case FINISH:
				return activity == Activity.FEEDING;
			case LIGHT:
			case RELIGHT:
				return activity == Activity.LIGHTING;
			case REPAIR:
				return activity == Activity.REPAIRING;
			default:
				return false;
		}
	}

	/**
	 * Whether a target is something still to be collected or made, which has its own setting.
	 *
	 * @param target the target
	 * @return true for a crate, the sprouting roots or the two items to combine
	 */
	static boolean isSupply(Target target)
	{
		switch (target)
		{
			case CRATE_AXE:
			case CRATE_KNIFE:
			case CRATE_HAMMER:
			case CRATE_TINDERBOX:
			case CRATE_POTION:
			case HERB_ROOTS:
			case BAG_MIX:
				return true;
			default:
				return false;
		}
	}

	/**
	 * The colour of a second cue: the danger colour for what makes the missing potion, like the potion on the panel,
	 * else the chosen one.
	 *
	 * @param target the target
	 * @param normal the chosen highlight colour
	 * @return the colour
	 */
	Color outlineColor(Target target, Color normal)
	{
		return isPotionPart(target) ? danger : normal;
	}

	private static boolean isPotionPart(Target target)
	{
		return target == Target.CRATE_POTION || target == Target.HERB_ROOTS || target == Target.BAG_MIX;
	}

	/**
	 * Whether a target is one of the crates, which also get a light fill.
	 *
	 * @param target the target
	 * @return true for a crate
	 */
	static boolean isCrate(Target target)
	{
		return isSupply(target) && target != Target.HERB_ROOTS && target != Target.BAG_MIX;
	}

	/**
	 * The colour of a highlight.
	 *
	 * @param tone   the meaning of the advice, may be {@code null}
	 * @param normal the chosen highlight colour
	 * @param cold   the chosen colour of low warmth
	 * @return blue for a heal, the low warmth colour for danger, else the highlight colour
	 */
	static Color colorOf(Tone tone, Color normal, Color cold)
	{
		if (tone == Tone.HEAL)
			return HEAL;

		return tone == Tone.DANGER ? cold : normal;
	}

	/** A crate that is itself the next click follows the next step's setting, not the one for missing supplies. */
	private static Set<Target> shown(Set<Target> wanted, Set<Target> missing, boolean nextStep, boolean supplies)
	{
		Set<Target> shown = EnumSet.noneOf(Target.class);
		for (Target target : wanted)
		{
			if (isSupply(target) && missing.contains(target) ? supplies : nextStep)
				shown.add(target);
		}

		return shown;
	}
}
