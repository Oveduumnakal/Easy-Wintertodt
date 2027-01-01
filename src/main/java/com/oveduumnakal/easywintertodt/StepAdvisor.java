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
import java.util.EnumSet;
import java.util.Set;

/**
 * Turns one tick's facts into what to show. Call {@link #advise} once per game tick. It remembers whether the bag is
 * being filled or emptied and a few facts about the round, all of which are forgotten between rounds and outside the
 * area.
 */
final class StepAdvisor
{
	/** Ticks (5 seconds) to wait at a brazier that cannot be fixed before pointing to another. */
	private static final int STUCK_TICKS = 9;

	/** Extra seconds the estimate must gain before "Feed now" is taken back, so that jitter cannot flip it. */
	private static final double FINISH_RELEASE = 20;

	/** Extra seconds the estimate must gain before "Round ending" is taken back. */
	private static final double WAIT_RELEASE = 10;

	/** Seconds left from which a shortfall is pointed out. */
	private static final int NEAR_END = 30;

	/** How much longer the round may last than assumed while the seconds left are not measured. */
	private static final double UNMEASURED_SLACK = 1.5;

	/** How much longer the round may last than measured: measured times came out up to 24 percent short. */
	private static final double MEASURED_SLACK = 1.25;

	/** Ticks the game's numbers may be missing, as when its display reloads, before the player is told. */
	private static final int UNREADABLE_TICKS = 5;

	/** The same before anything was read: after logging in the game took 12 ticks to fill its display. */
	static final int LOADING_TICKS = 30;

	/** Spare seconds above which a full bag is safe, so that no smaller load is suggested. */
	private static final double SMALL_LOAD_SPARE = 30;

	/** Extra fletches the estimate must gain before the number of them goes up again, so that jitter cannot. */
	private static final int FLETCH_RELEASE = 3;

	/** How much energy must come back before the goal can be in reach again. */
	private static final int ENERGY_RISE = 5;

	private static final int HEAL_POINTS = 75;
	static final int FIX_POINTS = 25;

	private boolean processing;
	private boolean finishing;
	private boolean fletchClosed;

	/** The fletches last found to fit near the end of a round; -1 when not near it. */
	private int fitting = -1;

	private boolean xpOnly;

	/** "XP only" was settled without counting on fletching, so it opens again once fletching can be counted on. */
	private boolean xpOnlyWithoutFletching;
	private boolean scored;
	private boolean waiting;
	private boolean lowWarmth;

	/** Feeding on was chosen over warming up, and stays chosen while there is a reason and warmth lasts. */
	private boolean feedingCold;

	/** The player was sent for a potion to heal the pyromancer with, having no other brazier to use. */
	private boolean healTrip;
	/** The lowest the energy has been since "XP only" was settled; -1 when not known. */
	private int xpOnlyEnergy = -1;
	private int knownPoints = -1;
	private int lastWarmth = -1;
	private int stuckSince = -1;
	private int lastRoots = -1;
	private int unreadableSince = -1;
	private Goal goal = Goal.REWARD_THEN_BURN;
	private Advice last;

	/** Forgets everything. */
	void reset()
	{
		processing = false;
		finishing = false;
		fletchClosed = false;
		fitting = -1;
		xpOnly = false;
		xpOnlyWithoutFletching = false;
		xpOnlyEnergy = -1;
		scored = false;
		waiting = false;
		lowWarmth = false;
		feedingCold = false;
		healTrip = false;
		knownPoints = -1;
		lastWarmth = -1;
		stuckSince = -1;
		lastRoots = -1;
		unreadableSince = -1;
		last = null;
	}

	/**
	 * Returns what to show this tick. While the game's numbers cannot be read the last answer is repeated for a few
	 * ticks, or nothing is shown if there is none; after that the player is told so.
	 */
	Advice advise(RoundSnapshot s, AdvisorSettings settings)
	{
		int level = WarmthLevel.effective(settings.getLowWarmthOverride(), s.getFiremakingLevel(), s.getWarmItems(),
				s.getLitBraziers());
		RoundPhase phase = s.getPhase() == null ? RoundPhase.UNKNOWN : s.getPhase();
		goal = settings.getGoal();
		if (phase == RoundPhase.OUTSIDE)
		{
			reset();
			return nothing(level);
		}

		if (phase == RoundPhase.WAITING)
		{
			reset();
			last = lobby(s, settings, level).toBuilder()
					.lowWarmthLevel(level)
					.build();
			return last;
		}

		if (phase == RoundPhase.UNKNOWN || s.getPoints() < 0)
		{
			if (unreadableSince < 0)
				unreadableSince = s.getTick();

			if (s.getTick() - unreadableSince >= (last == null ? LOADING_TICKS : UNREADABLE_TICKS))
				return unreadable(s, settings, level);

			if (phase == RoundPhase.UNKNOWN)
				return last == null ? nothing(level) : last;
		}
		else
		{
			unreadableSince = -1;
		}

		last = active(s, settings, level);
		return last;
	}

	/** With the energy or points missing only the warmth can still be watched. */
	private Advice unreadable(RoundSnapshot s, AdvisorSettings settings, int level)
	{
		updateLowWarmth(s, level);
		Advice advice = lowWarmth && s.getWarmth() >= 0
				? warmUp(s, settings)
				: card(Step.UNREADABLE, "Can't read round", "", Tone.NEUTRAL, PanelIcon.NONE, noTargets())
						.toBuilder()
						.hint("Needs an update")
						.build();

		return advice.toBuilder()
				.lowWarmthLevel(level)
				.build();
	}

	private Advice active(RoundSnapshot raw, AdvisorSettings settings, int level)
	{
		if (raw.getPoints() >= 0)
			knownPoints = raw.getPoints();

		scored = knownPoints > 0;

		RoundSnapshot s = raw.toBuilder()
				.points(knownPoints)
				.build();
		updateLowWarmth(s, level);
		updateStuck(s, settings);
		updateXpOnly(s, settings);
		updateProcessing(s);
		updateWaiting(s);
		updateHealTrip(s, settings);
		Advice advice = choose(s, settings);
		String hint = advice.getHint().isEmpty() ? pointsHint(s) : advice.getHint();
		return advice.toBuilder()
				.hint(hint)
				.outlines(secondCues(s, settings, advice))
				.noPotion(hasNoPotion(s, settings))
				.xpOnly(xpOnly)
				.processing(processing)
				.bagStep(bagAdvice(s, settings).getStep())
				.lowWarmthLevel(level)
				.build();
	}

	private Advice choose(RoundSnapshot s, AdvisorSettings settings)
	{
		feedingCold = lowWarmth && isWorthFeeding(s);
		if (lowWarmth && !feedingCold)
			return warmUp(s, settings);

		if (settings.isHealCue() && (s.isInCorner() || healTrip) && s.isMyPyromancerDown() && s.getDoses() > 0)
			return card(Step.HEAL, "Heal pyromancer", "+" + HEAL_POINTS, Tone.HEAL, PanelIcon.POTION,
					EnumSet.of(s.isMyPyromancerUnseen() ? Target.MY_BRAZIER : Target.PYROMANCER));

		if (healTrip && s.getDoses() == 0)
			return potionForHeal(s);

		if (processing && canRepair(s, settings))
			return card(Step.REPAIR, "Fix brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.HAMMER,
					EnumSet.of(Target.MY_BRAZIER));

		if (processing && offersRelight(s, settings))
			return card(Step.RELIGHT, "Relight brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.TINDERBOX,
					EnumSet.of(Target.MY_BRAZIER));

		Advice step = bagAdvice(s, settings);
		return scored ? step : withMissingSupplies(s, settings, step);
	}

	private Advice bagAdvice(RoundSnapshot s, AdvisorSettings settings)
	{
		return processing ? emptyBag(s, settings) : fillBag(s, settings);
	}

	/**
	 * With no potion or food, whether to feed on in spite of low warmth: what is in the bag gets the reward, a trip
	 * for a potion would lose it, and no standard hit can bring warmth to 0 before what the reward needs is fed. The
	 * times only decide the start: they change with every step, and once chosen it is kept while warmth lasts.
	 */
	private boolean isWorthFeeding(RoundSnapshot s)
	{
		boolean canWarmUp = s.getDoses() > 0 || s.getFood() > 0
				|| s.getUnfinishedPotions() > 0 && s.getHerbs() > 0;
		int seconds = s.getSecondsLeft();
		if (canWarmUp || !processing || xpOnly || s.getPoints() < 0 || s.getPoints() >= FletchPlan.GOAL)
			return false;

		int fletches = fittingFletches(s);
		int bag = FletchPlan.bagPoints(s.getRoots() - fletches, s.getKindling() + fletches);
		if (s.getPoints() + bag < FletchPlan.GOAL)
			return false;

		double needed = Timings.walk(s.getBrazierDistance()) + Timings.feed(itemsToGoal(s, fletches))
				+ Timings.fletch(fletches, s.isFletchingKnife());
		if (!WarmthLevel.survives(s.getWarmth(), needed, s.getFiremakingLevel(), s.getWarmItems(), s.getLitBraziers()))
			return false;

		return feedingCold || seconds >= needed && seconds < needed + Timings.POTION_TRIP;
	}

	/**
	 * The items to feed before the goal is reached, for a bag that reaches it. Kindling goes into the brazier before
	 * roots, as in every logged round.
	 */
	private static int itemsToGoal(RoundSnapshot s, int fletches)
	{
		int missing = FletchPlan.GOAL - s.getPoints();
		int kindling = s.getKindling() + fletches;
		int items = Math.min(kindling, (missing + FletchPlan.KINDLING - 1) / FletchPlan.KINDLING);
		int rest = Math.max(0, missing - kindling * FletchPlan.KINDLING);
		return items + (rest + FletchPlan.ROOT - 1) / FletchPlan.ROOT;
	}

	private void updateLowWarmth(RoundSnapshot s, int level)
	{
		int warmth = s.getWarmth();
		if (warmth < 0)
			return;

		if (warmth < level)
			lowWarmth = true;
		else if (WarmthLevel.recovered(lastWarmth, warmth, level))
			lowWarmth = false;

		lastWarmth = warmth;
	}

	private void updateStuck(RoundSnapshot s, AdvisorSettings settings)
	{
		BrazierState brazier = s.getMyBrazier();
		boolean unusable = brazier == BrazierState.UNLIT && !canRelight(s, settings)
				|| brazier == BrazierState.BROKEN && !canRepair(s, settings);
		if (!unusable)
			stuckSince = -1;
		else if (stuckSince < 0)
			stuckSince = s.getTick();
	}

	/**
	 * Waiting cannot end when the brazier is out, its pyromancer down and no other brazier lit: after the usual wait
	 * the player is sent for a potion to heal her with, while there is time for the trip. A full bag makes way for it.
	 */
	private void updateHealTrip(RoundSnapshot s, AdvisorSettings settings)
	{
		BrazierState brazier = s.getMyBrazier();
		boolean stranded = settings.isHealCue()
				&& processing
				&& (brazier == BrazierState.UNLIT || brazier == BrazierState.UNKNOWN)
				&& s.isMyPyromancerDown()
				&& !s.isOtherBrazierLit();
		if (!stranded)
			healTrip = false;
		else if (s.getDoses() == 0 && fletchesNow(s) == 0 && stuckSince >= 0
				&& s.getTick() - stuckSince >= STUCK_TICKS
				&& hasTime(s, Timings.POTION_TRIP + Timings.LIGHT + Timings.FEED))
			healTrip = true;
	}

	private void updateXpOnly(RoundSnapshot s, AdvisorSettings settings)
	{
		boolean fletching = s.isKnife() && settings.getGoal() != Goal.NEVER_FLETCH;
		if (xpOnlyWithoutFletching && fletching)
		{
			xpOnly = false;
			xpOnlyWithoutFletching = false;
		}

		int points = s.getPoints();
		if (points < 0 || points >= FletchPlan.GOAL || s.getSecondsLeft() < 0)
			return;

		if (xpOnly)
		{
			takeBackXpOnly(s, fletching);
			return;
		}

		double slack = s.isForecastMeasured() ? MEASURED_SLACK : UNMEASURED_SLACK;
		if (!reaches(s, s.getSecondsLeft() * slack, fletching))
		{
			xpOnly = true;
			xpOnlyWithoutFletching = !fletching;
			xpOnlyEnergy = s.getEnergy();
		}
	}

	/**
	 * Energy that comes back makes the round longer. The goal is then in reach again if it fits in the time as it is,
	 * without the slack that gave it up, so that the two cannot take turns.
	 */
	private void takeBackXpOnly(RoundSnapshot s, boolean fletching)
	{
		int energy = s.getEnergy();
		if (energy < 0)
			return;

		if (xpOnlyEnergy < 0 || energy < xpOnlyEnergy)
			xpOnlyEnergy = energy;

		if (energy >= xpOnlyEnergy + ENERGY_RISE && reaches(s, s.getSecondsLeft(), fletching))
		{
			xpOnly = false;
			xpOnlyWithoutFletching = false;
		}
	}

	/** Whether the goal can still be reached in a time, with a repair and, with a dose, a heal on the way. */
	private static boolean reaches(RoundSnapshot s, double time, boolean fletching)
	{
		int extras = FIX_POINTS + (s.getDoses() > 0 ? HEAL_POINTS : 0);
		return s.getPoints() + bestCase(s, time, fletching) + extras >= FletchPlan.GOAL;
	}

	/** The most points the bag and new roots can give in a time, with no walking and every hit avoided. */
	private static int bestCase(RoundSnapshot s, double time, boolean fletching)
	{
		int kindling = (int) Math.min(s.getKindling(), time / Timings.FEED);
		double left = time - kindling * Timings.FEED;
		if (!fletching)
		{
			int held = (int) Math.min(s.getRoots(), left / Timings.FEED);
			int chopped = (int) ((left - held * Timings.FEED) / (Timings.CHOP + Timings.FEED));

			return FletchPlan.KINDLING * kindling + FletchPlan.ROOT * (held + Math.max(0, chopped));
		}

		int fletched = (int) Math.min(s.getRoots(), left / (Timings.FLETCH_FAST + Timings.FEED));
		left -= fletched * (Timings.FLETCH_FAST + Timings.FEED);
		int plain = (int) Math.min(s.getRoots() - fletched, left / Timings.FEED);
		left -= plain * Timings.FEED;
		int more = (int) (left / (Timings.CHOP + Timings.FLETCH_FAST + Timings.FEED));

		return FletchPlan.KINDLING * (kindling + fletched + Math.max(0, more)) + FletchPlan.ROOT * plain;
	}

	/** Chopping a new root with time left means the player has left the brazier for another load. */
	private void updateProcessing(RoundSnapshot s)
	{
		boolean choppedAgain = lastRoots >= 0 && s.getRoots() > lastRoots && s.getActivity() == Activity.CHOPPING;
		lastRoots = s.getRoots();
		if (fuel(s) == 0)
		{
			processing = false;
			finishing = false;
			fletchClosed = false;
			fitting = -1;
			return;
		}

		int seconds = s.getSecondsLeft();
		if (seconds >= 0)
		{
			double needed = finishSeconds(s);
			if (seconds <= needed)
			{
				finishing = true;
			}
			else if (seconds > needed + FINISH_RELEASE)
			{
				finishing = false;
				fletchClosed = false;
			}
		}

		if (!processing && noRootFits(s))
			finishing = true;

		if (s.getFreeSlots() == 0 || finishing || smallLoad(s) == 0)
			processing = true;
		else if (choppedAgain)
			processing = false;

		if (finishing && wantedFletches(s) > 0 && fittingFletches(s) == 0)
			fletchClosed = true;
	}

	/** Whether not one more root can be chopped and fed in the measured time. */
	private boolean noRootFits(RoundSnapshot s)
	{
		return s.getFreeSlots() > 0 && s.isForecastMeasured() && rootsThatFit(s) == 0;
	}

	private int rootsThatFit(RoundSnapshot s)
	{
		return RoundForecast.rootsThatFit(s, roots -> wantedFletches(s, roots));
	}

	/**
	 * When there is no time to deal with a full bag, how many more roots are enough for the goal once everything is
	 * fletched.
	 *
	 * @return the roots still to chop; -1 when a full bag is fine or the goal needs one
	 */
	private int smallLoad(RoundSnapshot s)
	{
		int points = s.getPoints();
		if (goal != Goal.REWARD_THEN_BURN || xpOnly || !s.isKnife() || points < 0 || points >= FletchPlan.GOAL
				|| s.getSecondsLeft() < 0)
			return -1;

		int items = (FletchPlan.GOAL - points + FletchPlan.KINDLING - 1) / FletchPlan.KINDLING;
		int more = Math.max(0, items - fuel(s));
		if (more >= s.getFreeSlots())
			return -1;

		int roots = s.getRoots() + more;
		double work = more * Timings.CHOP
				+ Timings.fletch(wantedFletches(s, roots), s.isFletchingKnife())
				+ Timings.feed(fuel(s) + more)
				+ RoundForecast.loadTrip(s)
				+ Timings.MARGIN;

		return s.getSecondsLeft() <= work + SMALL_LOAD_SPARE ? more : -1;
	}

	private void updateWaiting(RoundSnapshot s)
	{
		if (processing || fuel(s) > 0)
		{
			waiting = false;
			return;
		}

		int seconds = s.getSecondsLeft();
		if (seconds < 0)
			return;

		double needed = Timings.CHOP + RoundForecast.loadTrip(s) + Timings.FEED + Timings.MARGIN;
		if (seconds < needed || noRootFits(s))
			waiting = true;
		else if (seconds > needed + WAIT_RELEASE)
			waiting = false;
	}

	/** The seconds needed to deal with everything held, fletching first while that can still matter. */
	private double finishSeconds(RoundSnapshot s)
	{
		double seconds = Timings.walk(s.getBrazierDistance()) + Timings.feed(fuel(s)) + Timings.MARGIN;
		return seconds + Timings.fletch(wantedFletches(s), s.isFletchingKnife());
	}

	private int wantedFletches(RoundSnapshot s)
	{
		return wantedFletches(s, s.getRoots());
	}

	/** Without a knife there is nothing to fletch: the round is played with plain roots. */
	private int wantedFletches(RoundSnapshot s, int roots)
	{
		if (xpOnly || !s.isKnife() || goal == Goal.NEVER_FLETCH)
			return 0;

		if (goal == Goal.KEEP_FLETCHING)
			return Math.max(0, roots);

		return FletchPlan.toFletch(s.getPoints(), roots, s.getKindling());
	}

	/** How many of the wanted fletches still leave time to feed everything. */
	private int fittingFletches(RoundSnapshot s)
	{
		int wanted = wantedFletches(s);
		if (s.getSecondsLeft() < 0)
			return wanted;

		double spare = s.getSecondsLeft()
				- Timings.walk(s.getBrazierDistance())
				- Timings.feed(fuel(s))
				- Timings.MARGIN;
		int fit = 0;
		while (fit < wanted && Timings.fletch(fit + 1, s.isFletchingKnife()) <= spare)
			fit++;

		return fit;
	}

	private int fletchesNow(RoundSnapshot s)
	{
		if (!finishing)
		{
			fitting = -1;
			return wantedFletches(s);
		}

		if (fletchClosed)
			return 0;

		int fit = fittingFletches(s);
		if (fitting < 0 || fit < fitting || fit >= fitting + FLETCH_RELEASE)
			fitting = fit;

		return fitting;
	}

	private Advice emptyBag(RoundSnapshot s, AdvisorSettings settings)
	{
		int fletches = fletchesNow(s);
		if (fletches > 0)
		{
			if (s.isInSafeArea())
				return card(Step.GO_BRAZIER, "Go to brazier", left(fletches), Tone.ACTION, PanelIcon.KINDLING,
						EnumSet.of(Target.MY_BRAZIER));

			return card(Step.FLETCH, "Fletch", left(fletches), Tone.ACTION, PanelIcon.KINDLING,
					EnumSet.of(Target.BAG_FLETCH));
		}

		String number = left(fuel(s));
		PanelIcon icon = s.getKindling() > 0 ? PanelIcon.KINDLING : PanelIcon.ROOT;
		if (stuckSince >= 0)
		{
			boolean waited = finishing || s.getTick() - stuckSince >= STUCK_TICKS;
			if (waited && s.isOtherBrazierLit())
				return card(Step.MOVE_BRAZIER, "Use lit brazier", number, Tone.ACTION, icon,
						EnumSet.of(Target.LIT_BRAZIER));

			boolean fetching = !s.isOtherBrazierLit() && hasTime(s, Timings.TOOL_TRIP + Timings.FEED);
			if (fetching && needsTinderbox(s, settings))
				return fetchForBrazier(s, Target.CRATE_TINDERBOX, "Get a tinderbox", PanelIcon.TINDERBOX);

			if (fetching && needsHammer(s, settings))
				return fetchForBrazier(s, Target.CRATE_HAMMER, "Get a hammer", PanelIcon.HAMMER);

			return card(Step.WAIT_BRAZIER, "Wait for brazier", number, Tone.NEUTRAL, icon,
					EnumSet.of(Target.MY_BRAZIER));
		}

		if (finishing)
			return card(Step.FINISH, "Feed now", number, Tone.ACTION, icon, EnumSet.of(Target.MY_BRAZIER));

		return card(Step.FEED, "Feed", number, Tone.ACTION, icon, EnumSet.of(Target.MY_BRAZIER));
	}

	private Advice fillBag(RoundSnapshot s, AdvisorSettings settings)
	{
		boolean lightFirst = !scored
				&& !waiting
				&& settings.isBrazierCues()
				&& s.getMyBrazier() == BrazierState.UNLIT
				&& !s.isMyPyromancerDown()
				&& !s.isRelightOutOfReach();
		if (lightFirst)
		{
			if (!s.isTinderbox() && hasTime(s, Timings.TOOL_TRIP + Timings.LIGHT))
				return fetch(s, Target.CRATE_TINDERBOX, "Get a tinderbox", PanelIcon.TINDERBOX);

			if (s.isTinderbox() && hasTime(s, Timings.run(s.getBrazierDistance()) + Timings.LIGHT))
				return card(Step.LIGHT, "Light brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.TINDERBOX,
						EnumSet.of(Target.MY_BRAZIER));
		}

		boolean secured = s.getPoints() >= FletchPlan.GOAL;
		int fit = s.isForecastMeasured() ? Math.max(1, rootsThatFit(s)) : s.getFreeSlots();
		boolean axeInTime = s.isAxe() || hasTime(s, Timings.TOOL_TRIP + Timings.CHOP + Timings.FEED);
		if (waiting || !axeInTime)
			return card(Step.WAIT, "Round ending", "", secured ? Tone.SECURED : Tone.NEUTRAL, PanelIcon.NONE,
					noTargets());

		if (!s.isAxe())
			return fetch(s, Target.CRATE_AXE, "Get an axe", PanelIcon.AXE);

		if (s.getFreeSlots() == 0)
			return makeSpace("Bag full, drop 1");

		if (secured)
			return card(Step.BURN, goal == Goal.KEEP_FLETCHING && s.isKnife() ? "Chop" : "Chop and burn", left(fit),
					Tone.SECURED, PanelIcon.ROOT, EnumSet.of(Target.ROOTS));

		int small = smallLoad(s);
		return card(Step.CHOP, "Chop", left(small < 0 ? fit : Math.min(small, fit)),
				xpOnly ? Tone.NEUTRAL : Tone.ACTION, PanelIcon.ROOT, EnumSet.of(Target.ROOTS));
	}

	/** Whether something that takes a while still fits in the round; true while the time left is unknown. */
	private static boolean hasTime(RoundSnapshot s, double needed)
	{
		return s.getSecondsLeft() < 0 || s.getSecondsLeft() >= needed;
	}

	private Advice warmUp(RoundSnapshot s, AdvisorSettings settings)
	{
		String number = s.getWarmth() < 0 ? "" : s.getWarmth() + "%";
		if (s.getDoses() > 0)
			return card(Step.DRINK, "Drink potion", number, Tone.DANGER, PanelIcon.POTION,
					EnumSet.of(Target.BAG_POTION));

		if (s.getFood() > 0)
			return card(Step.DRINK, "Eat food", number, Tone.DANGER, PanelIcon.FOOD, EnumSet.of(Target.BAG_FOOD));

		if (!canMix(s) && !s.isInSafeArea())
			return card(Step.GO_SAFE, "Go to safe area", number, Tone.DANGER, PanelIcon.POTION,
					EnumSet.of(s.getUnfinishedPotions() > 0 ? Target.HERB_ROOTS : Target.CRATE_POTION));

		int slots = slotsForPotion(s);
		if (slots > 0)
		{
			return makeSpace(drop(s, slots)).toBuilder()
					.number(number)
					.tone(Tone.DANGER)
					.icon(PanelIcon.POTION)
					.build();
		}

		return getPotion(s, Math.max(1, SupplyCheck.potionsToMake(s, settings)), number, Tone.DANGER);
	}

	/** One potion for a heal: the same way to it as when cold, but with nothing urgent about it. */
	private static Advice potionForHeal(RoundSnapshot s)
	{
		int slots = slotsForPotion(s);
		if (slots > 0)
		{
			return makeSpace(drop(s, slots)).toBuilder()
					.icon(PanelIcon.POTION)
					.targets(Collections.unmodifiableSet(SupplyCheck.potionSteps(s, 1)))
					.build();
		}

		return getPotion(s, 1, "", Tone.ACTION);
	}

	/** The slots still to free before what makes a potion fits in the bag; 0 or less when it does. */
	private static int slotsForPotion(RoundSnapshot s)
	{
		if (canMix(s))
			return 0;

		return (s.getUnfinishedPotions() > 0 ? 0 : 1) + (s.getHerbs() > 0 ? 0 : 1) - s.getFreeSlots();
	}

	private static boolean canMix(RoundSnapshot s)
	{
		return s.getUnfinishedPotions() > 0 && s.getHerbs() > 0;
	}

	private static Advice getPotion(RoundSnapshot s, int potions, String number, Tone tone)
	{
		Set<Target> targets = canMix(s) ? EnumSet.of(Target.BAG_MIX) : SupplyCheck.potionSteps(s, potions);
		return card(Step.GET, "Get a potion", number, tone, PanelIcon.POTION, targets);
	}

	private Advice lobby(RoundSnapshot s, AdvisorSettings settings, int level)
	{
		boolean cold = s.getWarmth() >= 0 && s.getWarmth() < level;
		if (cold && (s.getDoses() > 0 || s.getFood() > 0))
			return warmUp(s, settings);

		Set<Target> missing = SupplyCheck.missing(s, settings);
		if (cold && s.getDoses() == 0 && s.getFood() <= 0)
			missing.addAll(SupplyCheck.potionSteps(s, 1));

		if (missing.isEmpty())
			return card(Step.READY, "Ready", "", Tone.NEUTRAL, PanelIcon.NONE, EnumSet.of(Target.MY_BRAZIER));

		if (s.getFreeSlots() == 0)
		{
			if (!missing.contains(Target.BAG_MIX))
				return makeSpace("Drop 1 for " + reason(missing));

			missing = EnumSet.of(Target.BAG_MIX);
		}

		return card(Step.PREP, "Get ready", "", Tone.ACTION, PanelIcon.NONE, missing)
				.toBuilder()
				.supplies(Collections.unmodifiableSet(missing))
				.build();
	}

	/** Before the first points every missing crate is shown, not only the one the step needs. */
	private Advice withMissingSupplies(RoundSnapshot s, AdvisorSettings settings, Advice step)
	{
		Set<Target> missing = SupplyCheck.missing(s, settings);
		if (s.getFreeSlots() == 0)
			missing.retainAll(EnumSet.of(Target.BAG_MIX));

		if (missing.isEmpty())
			return step;

		Set<Target> targets = EnumSet.copyOf(missing);
		targets.addAll(step.getTargets());
		missing.removeAll(step.getTargets());
		return step.toBuilder()
				.targets(Collections.unmodifiableSet(targets))
				.supplies(Collections.unmodifiableSet(missing))
				.build();
	}

	/**
	 * While the bag is filling, a brazier that needs fixing gets a quiet outline. So does what makes a potion, for as
	 * long as there is none.
	 */
	private Set<Target> secondCues(RoundSnapshot s, AdvisorSettings settings, Advice advice)
	{
		Set<Target> cues = EnumSet.noneOf(Target.class);
		if (hasNoPotion(s, settings))
			cues.addAll(SupplyCheck.potionSteps(s, 1));

		if (s.getFreeSlots() == 0)
			cues.retainAll(EnumSet.of(Target.BAG_MIX));

		boolean fixable = canRepair(s, settings) || offersRelight(s, settings);
		if (!processing && fixable && !advice.getTargets().contains(Target.MY_BRAZIER))
			cues.add(Target.MY_BRAZIER);

		return Collections.unmodifiableSet(cues);
	}

	private static boolean hasNoPotion(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.getDosesWanted() > 0 && s.getDoses() == 0 && s.getFood() <= 0;
	}

	/** What the points line adds: that the goal is out of reach or, near the end, how much is missing. */
	private String pointsHint(RoundSnapshot s)
	{
		if (s.getPoints() < 0 || s.getPoints() >= FletchPlan.GOAL)
			return "";

		if (xpOnly)
			return FletchPlan.GOAL + " out of reach";

		int seconds = s.getSecondsLeft();
		boolean near = finishing || waiting || seconds >= 0 && seconds <= NEAR_END;
		if (!near)
			return "";

		int planned = processing ? fletchesNow(s) : fittingFletches(s);
		int missing = FletchPlan.GOAL - s.getPoints() - FletchPlan.bagPoints(s.getRoots(), s.getKindling())
				- planned * (FletchPlan.KINDLING - FletchPlan.ROOT);

		return missing <= 0 ? "" : s.getPoints() + " / " + FletchPlan.GOAL + ", " + missing + " short";
	}

	/** Unconfirmed in game: whether a broken brazier can be repaired while its pyromancer is down. */
	private static boolean canRepair(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues() && s.getMyBrazier() == BrazierState.BROKEN && s.isHammer();
	}

	private static boolean needsHammer(RoundSnapshot s, AdvisorSettings settings)
	{
		return SupplyCheck.wantsHammer(settings)
				&& s.getMyBrazier() == BrazierState.BROKEN
				&& !s.isHammer();
	}

	private static boolean needsTinderbox(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues()
				&& s.getMyBrazier() == BrazierState.UNLIT
				&& !s.isMyPyromancerDown()
				&& !s.isTinderbox()
				&& !s.isRelightOutOfReach();
	}

	/** Whether the player's brazier is out and the player can light it. */
	static boolean canRelight(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues()
				&& s.getMyBrazier() == BrazierState.UNLIT
				&& !s.isMyPyromancerDown()
				&& s.isTinderbox();
	}

	/** Whether to send the player to relight: they can, and nobody else will have done it before they get there. */
	static boolean offersRelight(RoundSnapshot s, AdvisorSettings settings)
	{
		return canRelight(s, settings) && !s.isRelightOutOfReach();
	}

	private static Advice fetch(RoundSnapshot s, Target crate, String title, PanelIcon icon)
	{
		if (s.getFreeSlots() == 0)
			return makeSpace("Drop 1 for " + reason(EnumSet.of(crate)));

		return card(Step.GET, title, "", Tone.ACTION, icon, EnumSet.of(crate));
	}

	/** Another item for the brazier, fetched with the bag still holding the fuel. */
	private static Advice fetchForBrazier(RoundSnapshot s, Target crate, String title, PanelIcon icon)
	{
		return card(Step.GET, title, "", Tone.ACTION, icon, EnumSet.of(crate))
				.toBuilder()
				.hint(s.getFreeSlots() == 0 ? drop(s, 1) : "")
				.build();
	}

	/** The first missing item, for saying what a free slot is needed for. */
	private static String reason(Set<Target> missing)
	{
		if (missing.contains(Target.CRATE_AXE))
			return "the axe";

		if (missing.contains(Target.CRATE_KNIFE))
			return "the knife";

		if (missing.contains(Target.CRATE_TINDERBOX))
			return "the tinderbox";

		return missing.contains(Target.CRATE_HAMMER) ? "the hammer" : "a potion";
	}

	/** What to drop to free some slots. */
	private static String drop(RoundSnapshot s, int slots)
	{
		String what = s.getRoots() >= slots ? "root" : "item";
		return "Drop " + slots + " " + what + (slots == 1 ? "" : "s");
	}

	private static Advice makeSpace(String hint)
	{
		return card(Step.MAKE_SPACE, "Make space", "", Tone.ACTION, PanelIcon.NONE, noTargets())
				.toBuilder()
				.hint(hint)
				.build();
	}

	private static Advice nothing(int level)
	{
		return card(Step.OUTSIDE, "", "", Tone.NEUTRAL, PanelIcon.NONE, noTargets())
				.toBuilder()
				.lowWarmthLevel(level)
				.build();
	}

	private static Advice card(Step step, String title, String number, Tone tone, PanelIcon icon, Set<Target> targets)
	{
		return Advice.builder()
				.step(step)
				.title(title)
				.number(number)
				.tone(tone)
				.icon(icon)
				.targets(Collections.unmodifiableSet(targets))
				.build();
	}

	private static Set<Target> noTargets()
	{
		return Collections.emptySet();
	}

	private static String left(int count)
	{
		return count + " left";
	}

	private static int fuel(RoundSnapshot s)
	{
		return Math.max(0, s.getRoots()) + Math.max(0, s.getKindling());
	}
}
