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

/**
 * Works out which tools and potion steps are still missing. A tinderbox and a hammer are only for the braziers, so
 * neither is wanted while relighting and repairing are not suggested.
 */
final class SupplyCheck
{
	/** Doses in one full rejuvenation potion. */
	private static final int DOSES_PER_POTION = 4;

	private SupplyCheck()
	{
	}

	/** Returns whether the player wants a tinderbox. */
	static boolean wantsTinderbox(AdvisorSettings settings)
	{
		return settings.isBrazierCues();
	}

	/** Returns whether the player wants a hammer. */
	static boolean wantsHammer(AdvisorSettings settings)
	{
		return settings.isBrazierCues() && settings.isNeedHammer();
	}

	/** Returns the crates to visit, the sprouting roots to pick and the potions to mix. */
	static Set<Target> missing(RoundSnapshot s, AdvisorSettings settings)
	{
		Set<Target> missing = EnumSet.noneOf(Target.class);
		if (!s.isAxe())
			missing.add(Target.CRATE_AXE);

		if (settings.isNeedKnife() && !s.isKnife())
			missing.add(Target.CRATE_KNIFE);

		if (wantsHammer(settings) && !s.isHammer())
			missing.add(Target.CRATE_HAMMER);

		if (wantsTinderbox(settings) && !s.isTinderbox())
			missing.add(Target.CRATE_TINDERBOX);

		missing.addAll(potionSteps(s, potionsToMake(s, settings)));
		return missing;
	}

	/** Returns how many new potions are needed to reach the wanted doses. */
	static int potionsToMake(RoundSnapshot s, AdvisorSettings settings)
	{
		int doses = settings.getDosesWanted() - Math.max(0, s.getDoses());
		if (doses <= 0)
			return 0;

		return (doses + DOSES_PER_POTION - 1) / DOSES_PER_POTION;
	}

	/** Returns the potion crate, sprouting roots and mixing steps for making {@code potions} potions. */
	static Set<Target> potionSteps(RoundSnapshot s, int potions)
	{
		Set<Target> steps = EnumSet.noneOf(Target.class);
		if (potions <= 0)
			return steps;

		if (s.getUnfinishedPotions() < potions)
			steps.add(Target.CRATE_POTION);

		if (s.getHerbs() < potions)
			steps.add(Target.HERB_ROOTS);

		if (s.getUnfinishedPotions() > 0 && s.getHerbs() > 0)
			steps.add(Target.BAG_MIX);

		return steps;
	}
}
