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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Plays rounds from the debug log of real games through the advice, tick by tick. The log has a line only when
 * something changed, so each line holds until the next. It lacks the distance to the brazier and the braziers lit,
 * which are assumed here.
 */
public class RoundReplayTest
{
	private static final String[] ROUNDS = {"first-round", "leftover-root", "late-join", "wrong-brazier", "cold-hits"};

	/** The most roots and kindling the player had room for, which was one less in the cold round. */
	private static int room(String round)
	{
		return round.equals("cold-hits") ? 24 : 25;
	}

	/** One tick of a round as replayed. */
	private static final class Played
	{
		private RoundSnapshot facts;
		private Advice advice;
		private Set<AlertCause> alerts;

		private boolean isChopping()
		{
			return facts.getActivity() == Activity.CHOPPING;
		}
	}

	private static TreeMap<Integer, String[]> read(String round) throws IOException
	{
		TreeMap<Integer, String[]> lines = new TreeMap<>();
		try (BufferedReader in = new BufferedReader(new InputStreamReader(
				RoundReplayTest.class.getResourceAsStream("/rounds/" + round + ".csv"), StandardCharsets.UTF_8)))
		{
			in.readLine();
			for (String line = in.readLine(); line != null; line = in.readLine())
			{
				String[] fields = line.split(",");
				lines.put(Integer.parseInt(fields[0]), fields);
			}
		}

		return lines;
	}

	private static RoundSnapshot facts(int tick, String[] f, int room, RoundForecast forecast)
	{
		int roots = Integer.parseInt(f[5]);
		int kindling = Integer.parseInt(f[6]);
		Activity activity = Activity.valueOf(f[2]);
		boolean active = f[1].equals("ACTIVE");
		return RoundSnapshot.builder()
				.tick(tick)
				.phase(RoundPhase.valueOf(f[1]))
				.activity(activity)
				.points(Integer.parseInt(f[4]))
				.roots(roots)
				.kindling(kindling)
				.freeSlots(room - roots - kindling)
				.doses(Integer.parseInt(f[7]))
				.energy(Integer.parseInt(f[8]))
				.warmth(Integer.parseInt(f[9]))
				.myBrazier(BrazierState.valueOf(f[10]))
				.myPyromancerDown(Boolean.parseBoolean(f[11]))
				.axe(true)
				.knife(true)
				.fletchingKnife(true)
				.hammer(true)
				.tinderbox(true)
				.warmItems(4)
				.firemakingLevel(82)
				.litBraziers(3)
				.otherBrazierLit(true)
				.inCorner(true)
				.brazierDistance(activity == Activity.CHOPPING ? 8 : 1)
				.secondsLeft(active ? forecast.secondsLeft() : -1)
				.forecastMeasured(active && forecast.isMeasured())
				.build();
	}

	private static List<Played> play(String round) throws IOException
	{
		TreeMap<Integer, String[]> lines = read(round);
		StepAdvisor advisor = new StepAdvisor();
		PointsLag lag = new PointsLag();
		RoundForecast forecast = new RoundForecast();
		AlertCauses causes = new AlertCauses();
		List<Played> played = new ArrayList<>();
		for (int tick = lines.firstKey(); tick <= lines.lastKey(); tick++)
		{
			String[] line = lines.floorEntry(tick)
					.getValue();
			forecast.sample(tick, Integer.parseInt(line[8]), 3);
			Played now = new Played();
			now.facts = lag.settle(facts(tick, line, room(round), forecast));
			now.advice = advisor.advise(now.facts, Snapshots.settings());
			now.alerts = causes.due(now.facts, now.advice, false, 0);
			played.add(now);
		}

		return played;
	}

	/** Fletching and feeding never swap places for a single tick. */
	@Test
	public void theStepNeverFlickers() throws IOException
	{
		for (String round : ROUNDS)
		{
			List<Played> ticks = play(round);
			for (int i = 2; i < ticks.size(); i++)
			{
				Step before = ticks.get(i - 2).advice.getStep();
				Step between = ticks.get(i - 1).advice.getStep();
				boolean swap = before != between && before == ticks.get(i).advice.getStep();
				boolean ownWork = isBagWork(before) && isBagWork(between);
				assertFalse(round + " tick " + ticks.get(i).facts.getTick() + " " + between, swap && ownWork);
			}
		}
	}

	private static boolean isBagWork(Step step)
	{
		return step == Step.CHOP || step == Step.BURN || step == Step.FLETCH || step == Step.FEED
				|| step == Step.FINISH;
	}

	/** Once the goal is given up, it stays so for the round. */
	@Test
	public void xpOnlyIsNeverTakenBack() throws IOException
	{
		for (String round : ROUNDS)
		{
			boolean given = false;
			for (Played tick : play(round))
			{
				if (tick.facts.getPhase() != RoundPhase.ACTIVE)
					break;

				assertTrue(round, !given || tick.advice.isXpOnly());
				given = tick.advice.isXpOnly();
			}
		}
	}

	/** The player walked off with one root and chopped a full load: that is chopping, with a sound at the end. */
	@Test
	public void aLeftoverRootDoesNotHideTheNextLoad() throws IOException
	{
		int sounds = 0;
		for (Played tick : play("leftover-root"))
		{
			int at = tick.facts.getTick();
			if (at >= 1295 && at <= 1355 && tick.isChopping() && tick.advice.getStep() != Step.HEAL)
				assertEquals("tick " + at, Step.BURN, tick.advice.getStep());

			if (at >= 1295 && at <= 1365 && tick.alerts.contains(AlertCause.CHOPPED_ENOUGH))
				sounds++;
		}

		assertEquals(1, sounds);
	}

	/**
	 * Joined with 0 points and too little time: the goal is given up well before the bag is fletched, though only once
	 * even a round a quarter longer than measured would be too short.
	 */
	@Test
	public void aHopelessRoundIsGivenUpEarly() throws IOException
	{
		int given = Integer.MAX_VALUE;
		for (Played tick : play("late-join"))
		{
			if (tick.advice.isXpOnly())
				given = Math.min(given, tick.facts.getTick());
		}

		assertTrue("given up at " + given, given <= 360);
	}
}
