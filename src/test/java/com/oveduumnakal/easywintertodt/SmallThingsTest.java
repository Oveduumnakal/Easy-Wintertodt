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

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

/** Small faults that are easy to bring back: each was seen once in a review or in a logged round. */
public class SmallThingsTest
{
	private final StepAdvisor advisor = new StepAdvisor();
	private final AlertCauses causes = new AlertCauses();

	/** Once the count has run out, a game that is not counting is shown as a dash and not as 0:00. */
	@Test
	public void aCountdownThatRanOutIsForgotten()
	{
		Countdown countdown = new Countdown();
		countdown.update(10, 0);
		countdown.update(0, 5000);
		assertEquals("the last seconds run out by themselves", 1000, countdown.left(5000));
		assertEquals(0, countdown.left(6000));
		countdown.update(0, 6600);
		assertEquals(-1, countdown.left(6600));
		countdown.update(0, 200_000);
		assertEquals(-1, countdown.left(200_000));
		countdown.update(20, 200_000);
		assertEquals(12_000, countdown.left(200_000));
	}

	/** An error, a hop or leaving takes every card along, the reward cart's too. */
	@Test
	public void noCardStaysAfterAnError()
	{
		DrawnArena game = new DrawnArena();
		game.varbits.put(VarbitID.WINT_REWARD_POOL, 7);
		game.object(ObjectID.WINT_REWARD_PILE_1, new WorldPoint(1618, 4002, 0));
		game.lobby(50);
		assertTrue(game.words(FloatOverlay.class).contains("Rewards"));

		game.broken = true;
		game.ticks(1);
		assertTrue(game.words(FloatOverlay.class).isEmpty());

		game.broken = false;
		game.ticks(1);
		assertTrue(game.words(FloatOverlay.class).contains("Rewards"));
	}

	/** The camp is outside the arena, where the rest is forgotten every tick but the cart still has its card. */
	@Test
	public void theCartKeepsItsCardInTheCamp()
	{
		DrawnArena game = new DrawnArena();
		game.varbits.put(VarbitID.WINT_REWARD_POOL, 7);
		game.object(ObjectID.WINT_REWARD_PILE_1, new WorldPoint(1626, 3962, 0));
		game.at = new WorldPoint(1624, 3962, 0);
		assertTrue("outside the arena", game.at.getRegionID() != WintertodtIds.REGION);
		game.lookAt(game.at);
		game.ticks(3);
		assertTrue(game.words(FloatOverlay.class).contains("Rewards"));
	}

	private Set<AlertCause> heard(RoundPhase phase, int points)
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.phase(phase)
				.points(points)
				.build();
		return causes.due(s, advice(Step.FEED, false), false, 0);
	}

	private static Advice advice(Step step, boolean noPotion)
	{
		return Advice.builder()
				.step(step)
				.noPotion(noPotion)
				.build();
	}

	@Test
	public void theGoalPassedDuringAnUnreadableTickStillSounds()
	{
		assertTrue(heard(RoundPhase.ACTIVE, 475).isEmpty());
		assertTrue(heard(RoundPhase.UNKNOWN, -1).isEmpty());
		assertEquals(Collections.singleton(AlertCause.GOAL_REACHED), heard(RoundPhase.ACTIVE, 525));
		assertTrue("once a round", heard(RoundPhase.UNKNOWN, -1).isEmpty());
		assertTrue(heard(RoundPhase.ACTIVE, 550).isEmpty());
	}

	@Test
	public void joiningWithTheGoalScoredStaysSilent()
	{
		assertTrue(heard(RoundPhase.UNKNOWN, -1).isEmpty());
		assertTrue("logged in", heard(RoundPhase.ACTIVE, 525).isEmpty());
		assertTrue(heard(RoundPhase.WAITING, 525).isEmpty());
		assertTrue(heard(RoundPhase.UNKNOWN, -1).isEmpty());
		assertTrue("the next round", heard(RoundPhase.ACTIVE, 525).isEmpty());
		causes.reset();
		assertTrue("after a hop", heard(RoundPhase.ACTIVE, 525).isEmpty());
	}

	private Set<AlertCause> walkingIn(Advice advice)
	{
		return causes.due(Snapshots.active(), advice, false, 0);
	}

	/** Nothing is to be done about a missing potion once the round is ending. */
	@Test
	public void walkingInAsARoundEndsIsNoCallForAPotion()
	{
		assertTrue(walkingIn(advice(Step.WAIT, true)).isEmpty());
		assertTrue(walkingIn(advice(Step.CHOP, true)).isEmpty());

		causes.reset();
		Advice cold = advice(Step.GO_SAFE, true)
				.toBuilder()
				.bagStep(Step.WAIT)
				.build();
		assertTrue("cold as well", walkingIn(cold).isEmpty());

		causes.reset();
		assertEquals(Collections.singleton(AlertCause.NO_POTION), walkingIn(advice(Step.CHOP, true)));
	}

	/** Beside an unlit brazier with no points yet, and this long left. */
	private Step atTheBrazier(int tick, BrazierState brazier, int seconds)
	{
		RoundSnapshot s = Snapshots.active()
				.toBuilder()
				.tick(tick)
				.points(0)
				.energy(4)
				.myBrazier(brazier)
				.secondsLeft(seconds)
				.forecastMeasured(false)
				.build();
		return advisor.advise(s, Snapshots.settings())
				.getStep();
	}

	@Test
	public void aRoundThatIsEndingAsksForNoLight()
	{
		assertEquals(Step.WAIT, atTheBrazier(1, BrazierState.LIT, 6));
		assertEquals(Step.WAIT, atTheBrazier(2, BrazierState.UNLIT, 6));
		advisor.reset();
		assertEquals("with time for more, light it", Step.LIGHT, atTheBrazier(3, BrazierState.UNLIT, 60));
	}

	/** Without a knife in a round's first ticks, after these points. */
	private boolean sentForAKnife(int points)
	{
		Set<Target> targets = advisor.advise(Snapshots.active()
				.toBuilder()
				.points(points)
				.knife(false)
				.build(), Snapshots.settings())
				.getTargets();
		return targets.contains(Target.CRATE_KNIFE);
	}

	/** Points that are back at 0 are another visit to the round, with nothing scored in it. */
	@Test
	public void missingSuppliesShowAgainAfterComingBackWithNoPoints()
	{
		assertTrue(sentForAKnife(0));
		assertFalse(sentForAKnife(25));
		assertFalse("an unreadable number forgets nothing", sentForAKnife(-1));
		assertTrue(sentForAKnife(0));
	}

	/** At 300 points with 24 seconds, fletched roots can still make 500 and plain ones cannot. */
	private Advice late(Goal goal)
	{
		AdvisorSettings settings = Snapshots.settings()
				.toBuilder()
				.goal(goal)
				.build();
		return advisor.advise(Snapshots.active()
				.toBuilder()
				.points(300)
				.secondsLeft(24)
				.build(), settings);
	}

	@Test
	public void neverFletchingCountsOnPlainRootsOnly()
	{
		assertFalse(late(Goal.REWARD_THEN_BURN).isXpOnly());
		advisor.reset();
		assertTrue(late(Goal.NEVER_FLETCH).isXpOnly());
		assertEquals("500 out of reach", late(Goal.NEVER_FLETCH).getHint());
		assertFalse("open again once fletching is allowed", late(Goal.REWARD_THEN_BURN).isXpOnly());
	}

	@Test
	public void anErrorIsLoggedOnceEachTimeThePluginIsOn() throws Exception
	{
		Logger log = (Logger) LoggerFactory.getLogger(EasyWintertodtPlugin.class);
		ListAppender<ILoggingEvent> heard = new ListAppender<>();
		heard.start();
		log.addAppender(heard);
		try
		{
			DrawnArena game = new DrawnArena();
			game.round(90, 200);
			game.broken = true;
			game.ticks(3);
			assertEquals(1, warnings(heard));

			game.broken = false;
			game.ticks(1);
			game.broken = true;
			game.ticks(1);
			assertEquals("not again while it stays on", 1, warnings(heard));

			game.restart();
			game.ticks(3);
			assertEquals(2, warnings(heard));
		}
		finally
		{
			log.detachAppender(heard);
		}
	}

	private static long warnings(ListAppender<ILoggingEvent> heard)
	{
		return heard.list
				.stream()
				.filter(event -> event.getLevel() == Level.WARN)
				.count();
	}

	@Test
	public void theLeaguesAxesChop()
	{
		assertEquals(Activity.CHOPPING, WintertodtIds.activityOf(AnimationID.HUMAN_WOODCUTTING_LEAGUE_AXE));
		assertEquals(Activity.CHOPPING, WintertodtIds.activityOf(AnimationID.HUMAN_WOODCUTTING_DEMONIC_PACT));
	}

	/** From ten minutes the time is wider than its usual room, so the energy bar makes way. */
	@Test
	public void aLongTimeLeftStaysOffTheEnergyBar()
	{
		PanelPainter painter = FaceFixtures.painter(Collections.emptyMap());
		for (boolean overhead : new boolean[] {false, true})
		{
			double usual = gap(painter, overhead, 599);
			assertTrue("short of 10 minutes " + usual, usual >= 1);
			for (int seconds : new int[] {600, 1199, 3599, 5999})
				assertTrue(seconds + " seconds", gap(painter, overhead, seconds) >= 1);
		}

		assertEquals("the bar keeps its length for short times", energyBar(painter, false, 120).getWidth(), 88, 1e-9);
	}

	/** The room between the end of the energy bar and the time beside it. */
	private static double gap(PanelPainter painter, boolean overhead, int seconds)
	{
		List<Float> times = new ArrayList<>();
		RoundRectangle2D bar = draw(painter, overhead, seconds, times);

		return times.get(0) - bar.getMaxX();
	}

	private static RoundRectangle2D energyBar(PanelPainter painter, boolean overhead, int seconds)
	{
		return draw(painter, overhead, seconds, new ArrayList<>());
	}

	/**
	 * Draws the bars, noting where the time starts.
	 *
	 * @return the energy bar's track, which is the lowest of the bar shapes
	 */
	private static RoundRectangle2D draw(PanelPainter painter, boolean overhead, int seconds, List<Float> times)
	{
		List<RoundRectangle2D> tracks = new ArrayList<>();
		Graphics2D graphics = mock(Graphics2D.class, withSettings().stubOnly()
				.defaultAnswer(call ->
				{
					String name = call.getMethod()
							.getName();
					if (name.equals("create"))
						return call.getMock();

					if (name.equals("drawString") && call.<String>getArgument(0)
							.startsWith("~"))
						times.add(call.getArgument(1));

					if (name.equals("fill") && call.getArgument(0) instanceof RoundRectangle2D)
					{
						RoundRectangle2D shape = call.getArgument(0);
						if (shape.getHeight() == 4)
							tracks.add(shape);
					}

					return name.equals("getTransform") ? new AffineTransform() : null;
				}));
		PanelModel model = PanelModel.builder()
				.warmth(70)
				.energy(0)
				.secondsLeft(seconds)
				.build();
		if (overhead)
			painter.paintBars(graphics, model, 0, 0, 1);
		else
			painter.paint(graphics, model, 1, 0, true);

		double lowest = tracks.stream()
				.mapToDouble(RoundRectangle2D::getY)
				.max()
				.getAsDouble();
		return tracks.stream()
				.filter(track -> track.getY() == lowest)
				.findFirst()
				.get();
	}
}
