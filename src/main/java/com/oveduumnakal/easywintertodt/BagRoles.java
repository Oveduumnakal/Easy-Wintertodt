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

import java.util.EnumSet;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Picks which bag slots are outlined: one item for each part a target needs, so a bag full of roots lights only one.
 * The first matching item drawn takes the part, but of the roots it is the last: kindling fills the bag from the front,
 * so the first root is in another slot after every fletch. Of two items to combine, the one already clicked is left
 * out.
 */
final class BagRoles
{
	/** A part an item can play in a bag target. */
	enum Part
	{
		/** The potion to drink. */
		POTION,

		/** The food to eat. */
		FOOD,

		/** The knife to fletch with. */
		KNIFE,

		/** The root to fletch or to drop. */
		ROOT,

		/** The unfinished potion to combine. */
		UNFINISHED,

		/** The herb to combine. */
		HERB
	}

	private final Set<Part> taken = EnumSet.noneOf(Part.class);
	private final IntPredicate food;
	private int rootsToSkip;
	private int held = -1;

	/**
	 * Roles for the bag.
	 *
	 * @param food whether an item ID is food that restores warmth
	 */
	BagRoles(IntPredicate food)
	{
		this.food = food;
	}

	/**
	 * Starts a new frame.
	 *
	 * @param roots the roots in the bag
	 * @param heldItem the item picked to be used on another; -1 for none
	 */
	void start(int roots, int heldItem)
	{
		taken.clear();
		rootsToSkip = Math.max(0, roots - 1);
		held = heldItem;
	}

	/**
	 * Whether this item should be outlined for a target, taking its part if so.
	 *
	 * @param target the target
	 * @param itemId the item
	 * @return true when the item plays a part nothing else has taken this frame
	 */
	boolean take(Target target, int itemId)
	{
		boolean eaten = target == Target.BAG_FOOD && food.test(itemId);
		Part part = eaten ? Part.FOOD : partOf(target, itemId);
		if (part == null || isCombining(target) && part == partOf(target, held))
			return false;

		if (part == Part.ROOT && rootsToSkip > 0)
		{
			rootsToSkip--;
			return false;
		}

		return taken.add(part);
	}

	/** Whether a target is two items to use on each other. */
	private static boolean isCombining(Target target)
	{
		return target == Target.BAG_FLETCH || target == Target.BAG_MIX;
	}

	/**
	 * The part an item plays in a target.
	 *
	 * @param target the target
	 * @param itemId the item
	 * @return the part, or {@code null} when the item has none
	 */
	static Part partOf(Target target, int itemId)
	{
		if (target == Target.BAG_POTION && WintertodtIds.doses(itemId) > 0)
			return Part.POTION;

		if (target == Target.BAG_FLETCH && WintertodtIds.isKnife(itemId))
			return Part.KNIFE;

		if ((target == Target.BAG_FLETCH || target == Target.BAG_DROP) && itemId == WintertodtIds.ROOT)
			return Part.ROOT;

		if (target == Target.BAG_MIX && itemId == WintertodtIds.UNFINISHED_POTION)
			return Part.UNFINISHED;

		return target == Target.BAG_MIX && itemId == WintertodtIds.HERB ? Part.HERB : null;
	}
}
