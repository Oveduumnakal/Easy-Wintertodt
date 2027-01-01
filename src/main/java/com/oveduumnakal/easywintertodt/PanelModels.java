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

/** Turns one tick's facts and advice into what the card shows. */
final class PanelModels
{
	/** Shown in place of a number that cannot be read. */
	static final String UNKNOWN = "\u2013";

	private PanelModels()
	{
	}

	/**
	 * Builds the card for a tick.
	 *
	 * @param s the tick's facts
	 * @param a what the player is being told to do
	 * @param settings the doses wanted and which tools are
	 * @param stopped the player is stopped, so the edge flashes
	 * @param result the last round's result while it is to be shown, else empty or null
	 * @return what to draw
	 */
	static PanelModel of(RoundSnapshot s, Advice a, AdvisorSettings settings, boolean stopped, String result)
	{
		boolean lobby = s.getPhase() == RoundPhase.WAITING || a.getStep() == Step.PREP || a.getStep() == Step.READY;
		int points = s.getPoints();
		boolean known = points >= 0;
		int warmth = percent(s.getWarmth());
		int mark = Math.max(0, percent(a.getLowWarmthLevel()));
		int bagPoints = FletchPlan.bagPoints(s.getRoots(), s.getKindling());

		return PanelModel.builder()
			.lobby(lobby)
			.title(a.getTitle())
			.line(lobby ? a.getHint() : line(a, points))
			.shortLine(lobby ? "" : shortLine(a, points))
			.number(a.getNumber())
			.tone(a.getTone() == null ? Tone.NEUTRAL : a.getTone())
			.icon(a.getIcon() == null ? PanelIcon.NONE : a.getIcon())
			.solid(known ? share(points, points) : 0)
			.faint(known ? share(points + bagPoints, points) : 0)
			.secured(points >= FletchPlan.GOAL)
			.warmth(warmth)
			.warmthMark(mark)
			.warmthLow(warmth >= 0 && warmth < mark)
			.energy(percent(s.getEnergy()))
			.countdown(lobby && s.getSecondsToStart() > 0 ? s.getSecondsToStart() * 1000L : -1)
			.axe(s.isAxe())
			.knife(s.isKnife())
			.tinderbox(s.isTinderbox())
			.hammer(s.isHammer())
			.showHammer(SupplyCheck.wantsHammer(settings))
			.showTinderbox(SupplyCheck.wantsTinderbox(settings))
			.showKnife(settings.isNeedKnife())
			.secondsLeft(s.isForecastMeasured() ? s.getSecondsLeft() : -1)
			.doses(s.getDoses())
			.dosesWanted(settings.getDosesWanted())
			.noPotion(a.isNoPotion())
			.warmItems(s.getWarmItems())
			.flashing(stopped)
			.result(result == null ? "" : result)
			.build();
	}

	private static String line(Advice a, int points)
	{
		if (!a.getHint()
			.isEmpty())
			return a.getHint();

		if (points < 0)
			return UNKNOWN + " / " + FletchPlan.GOAL;

		if (points >= FletchPlan.GOAL)
			return points + " \u00b7 " + RoundResult.rewards(points);

		return points + " / " + FletchPlan.GOAL;
	}

	/** The line with the points and rewards without the word "rewards"; empty for every other line. */
	private static String shortLine(Advice a, int points)
	{
		if (!a.getHint()
			.isEmpty() || points < FletchPlan.GOAL)
			return "";

		return points + " \u00b7 " + RoundResult.shortRewards(points);
	}

	/**
	 * How far points are on the way to the next reward, 0 to 1. Each reward takes as many points as the goal, and the
	 * way starts again at every one already scored.
	 *
	 * @param points the points to place on the way
	 * @param scored the points scored, which tell the reward
	 */
	private static double share(int points, int scored)
	{
		int start = scored / FletchPlan.GOAL * FletchPlan.GOAL;

		return Math.min(1, (double) (points - start) / FletchPlan.GOAL);
	}

	private static int percent(int value)
	{
		return value < 0 ? -1 : Math.min(100, value);
	}
}
