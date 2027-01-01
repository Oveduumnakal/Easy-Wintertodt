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

import javax.inject.Inject;
import javax.inject.Singleton;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;

/**
 * Turns the game's state into one {@link RoundSnapshot} a game tick, moving {@link ActivityTracker},
 * {@link ArenaTracker} and the round forecast along with it. The display's labels are read whether or not they are
 * hidden, since {@link GameDisplayHider} hides them. Client thread only.
 */
@Singleton
final class SnapshotReader
{
	private static final Logger log = LoggerFactory.getLogger(SnapshotReader.class);

	private static final int MAX_WARM_ITEMS = 4;
	private static final int FULL_WARMTH = 1000;

	/** The four brazier pictures on the game's display. */
	private static final int[] BRAZIER_PARTS = {
		InterfaceID.WintStatus.BRAZIER1,
		InterfaceID.WintStatus.BRAZIER2,
		InterfaceID.WintStatus.BRAZIER3,
		InterfaceID.WintStatus.BRAZIER4,
	};

	/** The pyromancer pictures on the game's display: southwest, northwest, northeast, southeast, north being up. */
	private static final int[] PYROMANCER_PARTS = {
		InterfaceID.WintStatus.PYRO1,
		InterfaceID.WintStatus.PYRO2,
		InterfaceID.WintStatus.PYRO3,
		InterfaceID.WintStatus.PYRO4,
	};

	private final Client client;
	private final ArenaTracker arena;
	private final ActivityTracker activity;
	private final WarmFood food;
	private final PhaseTracker phases = new PhaseTracker();
	private final RoundForecast forecast = new RoundForecast();
	private final ToolMemory tools = new ToolMemory();

	/** Ticks in a row in which the display could not be read. */
	private int unreadable;

	/** The last answer on whether the pyromancer of the player's brazier is down. */
	private boolean pyromancerDown;

	@Inject
	SnapshotReader(Client client, ArenaTracker arena, ActivityTracker activity, WarmFood food)
	{
		this.client = client;
		this.arena = arena;
		this.activity = activity;
		this.food = food;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN)
			reset();
	}

	/**
	 * Reads one tick. Call once per game tick. Outside the area everything about the visit is forgotten and the
	 * snapshot says only {@link RoundPhase#OUTSIDE}.
	 *
	 * @return the tick's facts
	 */
	RoundSnapshot read()
	{
		Player player = client.getLocalPlayer();
		WorldPoint at = player == null ? null : player.getWorldLocation();
		int tick = client.getTickCount();
		if (at == null || at.getRegionID() != WintertodtIds.REGION)
		{
			reset();
			return outside(tick);
		}

		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		int[] worn = ids(client.getItemContainer(InventoryID.WORN));
		BagCount bag = BagCount.of(ids(inventory), quantities(inventory), worn);

		int respawn = client.getVarbitValue(VarbitID.WINT_TRANSMIT_RESPAWNDELAY);
		int energy = GameText.percent(text(InterfaceID.WintStatus.ENERGY_TITLE));
		if (energy < 0)
			energy = GameText.percent(text(InterfaceID.WintStatus.ENERGY));

		RoundPhase phase = PhaseTracker.phaseOf(respawn, energy);
		int points = phases.update(phase, GameText.points(text(InterfaceID.WintStatus.POINTS)));
		boolean roundStart = phases.isRoundStart();

		Activity doing = activity.tick(player, at, bag);
		arena.update(at, doing, phases.sawStart(), phase == RoundPhase.WAITING);
		int lit = Math.max(arena.litBraziers(), litOnDisplay());
		boolean mineLit = arena.myBrazierState() == BrazierState.LIT;
		watchDisplay(phase, points);
		if (roundStart || phase == RoundPhase.WAITING)
			forecast.reset();

		if (phase != RoundPhase.WAITING)
			forecast.sample(tick, energy, lit);

		boolean running = phase == RoundPhase.ACTIVE;
		return RoundSnapshot.builder()
				.tick(tick)
				.phase(phase)
				.secondsToStart(Math.max(0, respawn) * 30 / 50)
				.ticksToStart(Math.max(0, respawn))
				.points(points)
				.energy(energy)
				.warmth(warmth(client.getVarbitValue(VarbitID.WINT_WARMTH), phase))
				.roots(bag.getRoots())
				.kindling(bag.getKindling())
				.freeSlots(bag.getFreeSlots())
				.doses(bag.getDoses())
				.food(food.count(ids(inventory)))
				.unfinishedPotions(bag.getUnfinishedPotions())
				.herbs(bag.getHerbs())
				.axe(tools.hasAxe(bag))
				.knife(bag.isKnife())
				.hammer(bag.isHammer())
				.tinderbox(bag.isTinderbox())
				.fletchingKnife(bag.isFletchingKnife())
				.warmItems(warmItems(worn))
				.firemakingLevel(client.getRealSkillLevel(Skill.FIREMAKING))
				.myBrazier(arena.myBrazierState())
				.myPyromancerDown(readPyromancerDown(phase, points))
				.myPyromancerUnseen(!arena.isMyPyromancerSeen())
				.litBraziers(lit)
				.otherBrazierLit(lit > (mineLit ? 1 : 0))
				.brazierDistance(arena.brazierDistance())
				.loadDistance(arena.loadDistance())
				.inCorner(arena.isInCorner())
				.inSafeArea(arena.isInSafeArea())
				.activity(doing)
				.lapsedTicks(activity.lapsedTicks())
				.secondsLeft(running ? forecast.secondsLeft() : -1)
				.forecastMeasured(running && forecast.isMeasured())
				.build();
	}

	/** The rewards owed at the reward cart, known in the camp and in the arena. */
	int rewardsOwed()
	{
		return client.getVarbitValue(VarbitID.WINT_REWARD_POOL);
	}

	/** Forgets the round, the player's brazier and the player's activity. */
	void reset()
	{
		phases.reset();
		forecast.reset();
		activity.reset();
		arena.resetRound();
		tools.reset();
		unreadable = 0;
		pyromancerDown = false;
	}

	/**
	 * How many braziers burn by the pictures on the game's display, which also knows the braziers too far away to be
	 * in the scene.
	 */
	private int litOnDisplay()
	{
		int lit = 0;
		for (int part : BRAZIER_PARTS)
		{
			Widget widget = client.getWidget(part);
			if (widget != null && widget.getSpriteId() == WintertodtIds.SPRITE_LIT)
				lit++;
		}

		return lit;
	}

	/**
	 * Whether the pyromancer of the player's brazier is down. In view she shows it herself; out of view the game sends
	 * nothing of her, and its display says, with a red hat in her corner. While that cannot be read the last answer
	 * stands.
	 */
	private boolean readPyromancerDown(RoundPhase phase, int points)
	{
		WorldPoint brazier = arena.myBrazierPoint();
		if (arena.isMyPyromancerSeen())
		{
			pyromancerDown = arena.isMyPyromancerDown();
		}
		else if (brazier != null && phase == RoundPhase.ACTIVE && points >= 0)
		{
			Widget widget = client.getWidget(PYROMANCER_PARTS[corner(brazier)]);
			pyromancerDown = widget != null && widget.getSpriteId() == WintertodtIds.SPRITE_PYROMANCER_DOWN;
		}

		return pyromancerDown;
	}

	/** The corner a brazier stands in, in the order of the display's parts: southwest 0, then clockwise. */
	private static int corner(WorldPoint brazier)
	{
		boolean south = brazier.getY() < WintertodtIds.CENTRE_Y;
		if (brazier.getX() < WintertodtIds.CENTRE_X)
			return south ? 0 : 1;

		return south ? 3 : 2;
	}

	/** Writes the display's raw texts to the log once when they cannot be read, so a report can show what changed. */
	private void watchDisplay(RoundPhase phase, int points)
	{
		boolean readable = phase == RoundPhase.WAITING || phase == RoundPhase.ACTIVE && points >= 0;
		unreadable = readable ? 0 : unreadable + 1;
		if (unreadable == StepAdvisor.LOADING_TICKS)
			log.warn("Cannot read the Wintertodt display: energy '{}' '{}', points '{}'",
					text(InterfaceID.WintStatus.ENERGY_TITLE), text(InterfaceID.WintStatus.ENERGY),
					text(InterfaceID.WintStatus.POINTS));
	}

	/**
	 * The warmth percentage from the game's value of 0 to 1000. A 0 outside a running round is taken as not set.
	 *
	 * @param raw   the game's value
	 * @param phase the phase it was read in
	 * @return 0 to 100, or -1 when unknown
	 */
	static int warmth(int raw, RoundPhase phase)
	{
		if (raw < 0 || raw > FULL_WARMTH || raw == 0 && phase != RoundPhase.ACTIVE)
			return -1;

		return raw / 10;
	}

	private static RoundSnapshot outside(int tick)
	{
		return RoundSnapshot.builder()
				.tick(tick)
				.phase(RoundPhase.OUTSIDE)
				.points(-1)
				.energy(-1)
				.warmth(-1)
				.brazierDistance(-1)
				.secondsLeft(-1)
				.myBrazier(BrazierState.UNKNOWN)
				.activity(Activity.IDLE)
				.build();
	}

	private int warmItems(int[] worn)
	{
		int warm = 0;
		for (int id : worn)
		{
			if (id <= 0)
				continue;

			if (WintertodtIds.isWarmGraceful(id) || WarmClothing.isWarm(client.getItemDefinition(id).getName()))
				warm++;
		}

		return Math.min(MAX_WARM_ITEMS, warm);
	}

	private String text(int component)
	{
		Widget widget = client.getWidget(component);
		return widget == null ? null : widget.getText();
	}

	private static int[] ids(ItemContainer container)
	{
		if (container == null)
			return new int[0];

		Item[] items = container.getItems();
		int[] ids = new int[items.length];
		for (int i = 0; i < items.length; i++)
			ids[i] = items[i].getId();

		return ids;
	}

	private static int[] quantities(ItemContainer container)
	{
		if (container == null)
			return new int[0];

		Item[] items = container.getItems();
		int[] quantities = new int[items.length];
		for (int i = 0; i < items.length; i++)
			quantities[i] = items[i].getQuantity();

		return quantities;
	}
}
