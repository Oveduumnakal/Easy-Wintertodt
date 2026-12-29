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

	/** Extra fletches the estimate must gain before the number of them goes up again, so that jitter cannot. */
	private static final int FLETCH_RELEASE = 3;

	private static final int HEAL_POINTS = 75;
	private static final int FIX_POINTS = 25;

	private boolean processing;
	private boolean finishing;
	private boolean fletchClosed;

	/** The fletches last found to fit near the end of a round; -1 when not near it. */
	private int fitting = -1;

	private boolean xpOnly;

	/** "XP only" was settled without a knife, so finding one opens the question again. */
	private boolean xpOnlyWithoutKnife;
	private boolean scored;
	private boolean waiting;
	private boolean lowWarmth;
	private int knownPoints = -1;
	private int lastWarmth = -1;
	private int stuckSince = -1;
	private int lastRoots = -1;
	private Advice last;

	/** Forgets everything. */
	void reset()
	{
		processing = false;
		finishing = false;
		fletchClosed = false;
		fitting = -1;
		xpOnly = false;
		xpOnlyWithoutKnife = false;
		scored = false;
		waiting = false;
		lowWarmth = false;
		knownPoints = -1;
		lastWarmth = -1;
		stuckSince = -1;
		lastRoots = -1;
		last = null;
	}

	/**
	 * Returns what to show this tick. While the phase is unknown the last answer is repeated, or nothing is shown if
	 * there is none.
	 */
	Advice advise(RoundSnapshot s, AdvisorSettings settings)
	{
		int level = WarmthLevel.effective(settings.getLowWarmthOverride(), s.getFiremakingLevel(), s.getWarmItems(),
				s.getLitBraziers());
		RoundPhase phase = s.getPhase() == null ? RoundPhase.UNKNOWN : s.getPhase();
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

		if (phase == RoundPhase.UNKNOWN)
			return last == null ? nothing(level) : last;

		last = active(s, settings, level);
		return last;
	}

	private Advice active(RoundSnapshot raw, AdvisorSettings settings, int level)
	{
		if (raw.getPoints() >= 0)
			knownPoints = raw.getPoints();

		if (knownPoints > 0)
			scored = true;

		RoundSnapshot s = raw.toBuilder()
				.points(knownPoints)
				.build();
		updateLowWarmth(s, level);
		updateStuck(s, settings);
		updateXpOnly(s);
		updateProcessing(s);
		updateWaiting(s);
		Advice advice = choose(s, settings);
		String hint = advice.getHint().isEmpty() ? shortfall(s, settings) : advice.getHint();
		return advice.toBuilder()
				.hint(hint)
				.outlines(secondCues(s, settings, advice))
				.noPotion(hasNoPotion(s, settings))
				.xpOnly(xpOnly)
				.processing(processing)
				.lowWarmthLevel(level)
				.build();
	}

	private Advice choose(RoundSnapshot s, AdvisorSettings settings)
	{
		if (lowWarmth)
			return warmUp(s, settings);

		if (settings.isHealCue() && s.isInCorner() && s.isMyPyromancerDown() && s.getDoses() > 0)
			return card(Step.HEAL, "Heal pyromancer", "+" + HEAL_POINTS, Tone.HEAL, PanelIcon.POTION,
					EnumSet.of(Target.PYROMANCER));

		if (processing && canRepair(s, settings))
			return card(Step.REPAIR, "Fix brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.HAMMER,
					EnumSet.of(Target.MY_BRAZIER));

		if (processing && canRelight(s, settings))
			return card(Step.RELIGHT, "Relight brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.TINDERBOX,
					EnumSet.of(Target.MY_BRAZIER));

		Advice step = processing ? emptyBag(s, settings) : fillBag(s);
		return scored ? step : withMissingSupplies(s, settings, step);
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

	private void updateXpOnly(RoundSnapshot s)
	{
		if (xpOnlyWithoutKnife && s.isKnife())
		{
			xpOnly = false;
			xpOnlyWithoutKnife = false;
		}

		int points = s.getPoints();
		if (xpOnly || points < 0 || points >= FletchPlan.GOAL || s.getSecondsLeft() < 0)
			return;

		double time = s.getSecondsLeft() * (s.isForecastMeasured() ? 1 : UNMEASURED_SLACK);
		int extras = FIX_POINTS + (s.getDoses() > 0 ? HEAL_POINTS : 0);
		if (points + bestCase(s, time) + extras < FletchPlan.GOAL)
		{
			xpOnly = true;
			xpOnlyWithoutKnife = !s.isKnife();
		}
	}

	/** The most points the bag and new roots can give in a time, with no walking and every hit avoided. */
	private static int bestCase(RoundSnapshot s, double time)
	{
		int kindling = (int) Math.min(s.getKindling(), time / Timings.FEED);
		double left = time - kindling * Timings.FEED;
		if (!s.isKnife())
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

		if (s.getFreeSlots() == 0 || finishing)
			processing = true;
		else if (choppedAgain)
			processing = false;

		if (finishing && wantedFletches(s) > 0 && fittingFletches(s) == 0)
			fletchClosed = true;
	}

	/** Whether the goal is reached and not one more root can be chopped and fed in the measured time. */
	private static boolean noRootFits(RoundSnapshot s)
	{
		return s.getPoints() >= FletchPlan.GOAL
				&& s.getFreeSlots() > 0
				&& s.isForecastMeasured()
				&& RoundForecast.rootsThatFit(s, false) == 0;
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

		double needed = Timings.CHOP + Timings.walk(s.getBrazierDistance()) + Timings.FEED + Timings.MARGIN;
		if (seconds < needed)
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

	/** Without a knife there is nothing to fletch: the round is played with plain roots. */
	private int wantedFletches(RoundSnapshot s)
	{
		return xpOnly || !s.isKnife() ? 0 : FletchPlan.toFletch(s.getPoints(), s.getRoots(), s.getKindling());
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

			if (!s.isOtherBrazierLit() && needsTinderbox(s, settings))
				return fetchForBrazier(s, Target.CRATE_TINDERBOX, "Get a tinderbox", PanelIcon.TINDERBOX);

			if (!s.isOtherBrazierLit() && needsHammer(s, settings))
				return fetchForBrazier(s, Target.CRATE_HAMMER, "Get a hammer", PanelIcon.HAMMER);

			return card(Step.WAIT_BRAZIER, "Wait for brazier", number, Tone.NEUTRAL, icon,
					EnumSet.of(Target.MY_BRAZIER));
		}

		if (finishing)
			return card(Step.FINISH, "Feed now", number, Tone.ACTION, icon, EnumSet.of(Target.MY_BRAZIER));

		return card(Step.FEED, "Feed", number, Tone.ACTION, icon, EnumSet.of(Target.MY_BRAZIER));
	}

	private Advice fillBag(RoundSnapshot s)
	{
		if (!scored && s.getMyBrazier() == BrazierState.UNLIT && !s.isMyPyromancerDown())
		{
			if (!s.isTinderbox())
				return fetch(s, Target.CRATE_TINDERBOX, "Get a tinderbox", PanelIcon.TINDERBOX);

			return card(Step.LIGHT, "Light brazier", "+" + FIX_POINTS, Tone.ACTION, PanelIcon.TINDERBOX,
					EnumSet.of(Target.MY_BRAZIER));
		}

		boolean secured = s.getPoints() >= FletchPlan.GOAL;
		if (waiting)
			return card(Step.WAIT, "Round ending", "", secured ? Tone.SECURED : Tone.NEUTRAL, PanelIcon.NONE,
					noTargets());

		if (!s.isAxe())
			return fetch(s, Target.CRATE_AXE, "Get an axe", PanelIcon.AXE);

		if (s.getFreeSlots() == 0)
			return makeSpace("");

		if (secured)
		{
			int fit = s.isForecastMeasured() ? RoundForecast.rootsThatFit(s, false) : s.getFreeSlots();
			return card(Step.BURN, "Chop and burn", left(fit), Tone.SECURED, PanelIcon.ROOT,
					EnumSet.of(Target.ROOTS));
		}

		return card(Step.CHOP, xpOnly ? "XP only" : "Chop", left(s.getFreeSlots()),
				xpOnly ? Tone.NEUTRAL : Tone.ACTION, PanelIcon.ROOT, EnumSet.of(Target.ROOTS));
	}

	private Advice warmUp(RoundSnapshot s, AdvisorSettings settings)
	{
		String number = s.getWarmth() < 0 ? "" : s.getWarmth() + "%";
		if (s.getDoses() > 0)
			return card(Step.DRINK, "Drink potion", number, Tone.DANGER, PanelIcon.POTION,
					EnumSet.of(Target.BAG_POTION));

		if (s.getFood() > 0)
			return card(Step.DRINK, "Eat food", number, Tone.DANGER, PanelIcon.FOOD, EnumSet.of(Target.BAG_FOOD));

		boolean canMix = s.getUnfinishedPotions() > 0 && s.getHerbs() > 0;
		if (!canMix && !s.isInSafeArea())
			return card(Step.GO_SAFE, "Go to safe area", number, Tone.DANGER, PanelIcon.POTION,
					EnumSet.of(Target.DOORS,
							s.getUnfinishedPotions() > 0 ? Target.HERB_ROOTS : Target.CRATE_POTION));

		if (!canMix && s.getFreeSlots() == 0)
		{
			int slots = (s.getUnfinishedPotions() > 0 ? 0 : 1) + (s.getHerbs() > 0 ? 0 : 1);
			return makeSpace(drop(s, slots)).toBuilder()
					.number(number)
					.tone(Tone.DANGER)
					.icon(PanelIcon.POTION)
					.build();
		}

		Set<Target> targets = canMix
				? EnumSet.of(Target.BAG_MIX)
				: SupplyCheck.potionSteps(s, Math.max(1, SupplyCheck.potionsToMake(s, settings)));
		return card(Step.GET, "Get a potion", number, Tone.DANGER, PanelIcon.POTION, targets);
	}

	private Advice lobby(RoundSnapshot s, AdvisorSettings settings, int level)
	{
		boolean cold = s.getWarmth() >= 0 && s.getWarmth() < level;
		if (cold && (s.getDoses() > 0 || s.getFood() > 0))
			return warmUp(s, settings);

		Set<Target> missing = SupplyCheck.missing(s, settings);
		if (missing.isEmpty())
			return card(Step.READY, "Ready", "", Tone.NEUTRAL, PanelIcon.NONE, EnumSet.of(Target.MY_BRAZIER));

		if (s.getFreeSlots() == 0)
		{
			if (!missing.contains(Target.BAG_MIX))
				return makeSpace("");

			missing = EnumSet.of(Target.BAG_MIX);
		}

		return card(Step.PREP, "Get ready", "", Tone.ACTION, PanelIcon.NONE, missing);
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
		return step.toBuilder()
				.targets(Collections.unmodifiableSet(targets))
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

		boolean fixable = canRepair(s, settings) || canRelight(s, settings);
		if (!processing && fixable && !advice.getTargets().contains(Target.MY_BRAZIER))
			cues.add(Target.MY_BRAZIER);

		return Collections.unmodifiableSet(cues);
	}

	private static boolean hasNoPotion(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.getDosesWanted() > 0 && s.getDoses() == 0 && s.getFood() <= 0;
	}

	/** Near the end of a round, what is missing for the goal and the quickest way to get some of it. */
	private String shortfall(RoundSnapshot s, AdvisorSettings settings)
	{
		int seconds = s.getSecondsLeft();
		boolean near = finishing || waiting || seconds >= 0 && seconds <= NEAR_END;
		if (!near || s.getPoints() < 0)
			return "";

		int planned = processing ? fletchesNow(s) : 0;
		int missing = FletchPlan.GOAL - s.getPoints() - FletchPlan.bagPoints(s.getRoots(), s.getKindling())
				- planned * (FletchPlan.KINDLING - FletchPlan.ROOT);
		if (missing <= 0 || xpOnly && missing > HEAL_POINTS + FIX_POINTS)
			return "";

		return missing + " short" + quickFix(s, settings);
	}

	private static String quickFix(RoundSnapshot s, AdvisorSettings settings)
	{
		if (settings.isHealCue() && s.isMyPyromancerDown() && s.getDoses() > 0)
			return ": heal +" + HEAL_POINTS;

		if (canRelight(s, settings))
			return ": relight +" + FIX_POINTS;

		if (canRepair(s, settings))
			return ": repair +" + FIX_POINTS;

		return "";
	}

	/** Unconfirmed in game: whether a broken brazier can be repaired while its pyromancer is down. */
	private static boolean canRepair(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues() && s.getMyBrazier() == BrazierState.BROKEN && s.isHammer();
	}

	private static boolean needsHammer(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues()
				&& settings.isNeedHammer()
				&& s.getMyBrazier() == BrazierState.BROKEN
				&& !s.isHammer();
	}

	private static boolean needsTinderbox(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues()
				&& s.getMyBrazier() == BrazierState.UNLIT
				&& !s.isMyPyromancerDown()
				&& !s.isTinderbox();
	}

	private static boolean canRelight(RoundSnapshot s, AdvisorSettings settings)
	{
		return settings.isBrazierCues()
				&& s.getMyBrazier() == BrazierState.UNLIT
				&& !s.isMyPyromancerDown()
				&& s.isTinderbox();
	}

	private static Advice fetch(RoundSnapshot s, Target crate, String title, PanelIcon icon)
	{
		if (s.getFreeSlots() == 0)
			return makeSpace(fuel(s) > 0 ? "Feed or drop 1" : "");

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
