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
package com.oveduumnakal.wintertodtmass;

import javax.inject.Inject;

import com.google.inject.Provides;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/** Shows the next click in a mass Wintertodt game. */
@PluginDescriptor(
	name = "Wintertodt Mass Helper",
	description = "Mass Wintertodt guidance: reach 500 points with the fewest fletches, "
			+ "then burn roots for Firemaking XP",
	tags = {"wintertodt", "firemaking", "mass", "bruma", "minigame", "skilling", "helper"}
)
public class WintertodtMassHelperPlugin extends Plugin
{
	@Inject
	private WintertodtMassConfig config;

	@Inject
	private EventBus eventBus;

	@Inject
	private ClientThread clientThread;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private ArenaTracker arenaTracker;

	@Inject
	private ActivityTracker activityTracker;

	@Inject
	private SnapshotReader snapshotReader;

	@Inject
	private HighlightState highlightState;

	@Inject
	private ArenaOverlay arenaOverlay;

	@Inject
	private BagOverlay bagOverlay;

	@Inject
	private StepPanel stepPanel;

	@Inject
	private PlayerHider playerHider;

	@Inject
	private GameDisplayHider gameDisplayHider;

	@Inject
	private RoundAlerts roundAlerts;

	private final StepAdvisor advisor = new StepAdvisor();
	private final ResultTimer resultTimer = new ResultTimer();
	private final RoundLog roundLog = new RoundLog();

	@Override
	protected void startUp()
	{
		eventBus.register(arenaTracker);
		eventBus.register(activityTracker);
		eventBus.register(snapshotReader);
		eventBus.register(gameDisplayHider);
		arenaTracker.startUp();
		playerHider.startUp();
		overlayManager.add(arenaOverlay);
		overlayManager.add(bagOverlay);
		overlayManager.add(gameDisplayHider);
		overlayManager.add(stepPanel);
	}

	@Override
	protected void shutDown()
	{
		eventBus.unregister(arenaTracker);
		eventBus.unregister(activityTracker);
		eventBus.unregister(snapshotReader);
		eventBus.unregister(gameDisplayHider);
		overlayManager.remove(arenaOverlay);
		overlayManager.remove(bagOverlay);
		overlayManager.remove(gameDisplayHider);
		overlayManager.remove(stepPanel);
		playerHider.shutDown();
		gameDisplayHider.shutDown();
		arenaTracker.shutDown();
		clientThread.invokeLater(() ->
		{
			snapshotReader.reset();
			forget();
		});
	}

	@Provides
	WintertodtMassConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(WintertodtMassConfig.class);
	}

	/** A short connection loss is left out on purpose: the round goes on after it. */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN)
			forget();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		RoundSnapshot snapshot = snapshotReader.read();
		if (snapshot.getPhase() == RoundPhase.OUTSIDE)
		{
			forget();
			return;
		}

		AdvisorSettings settings = settings();
		Advice advice = advisor.advise(snapshot, settings);
		roundLog.log(snapshot, advice.getStep(), activityTracker.isInterrupted());
		highlightState.update(advice, snapshot.getActivity(), config.highlightColor(), config.highlightNextStep(),
				config.highlightSupplies());
		playerHider.setHiding(config.hidePlayers());
		roundAlerts.onTick(snapshot, advice, activityTracker.isInterrupted());

		String result = resultTimer.update(snapshot);
		boolean shown = advice.getStep() != Step.OUTSIDE;
		stepPanel.setModel(shown
				? PanelModels.of(snapshot, advice, settings, roundAlerts.isStopped(), result)
				: null);
		gameDisplayHider.setHiding(shown
				&& GameDisplayHider.isWanted(config.hideGameDisplay(), config.showPanel(), snapshot));
	}

	/** Forgets the visit and stops drawing and hiding. Client thread only. */
	private void forget()
	{
		advisor.reset();
		resultTimer.reset();
		roundLog.reset();
		roundAlerts.reset();
		highlightState.clear();
		stepPanel.setModel(null);
		playerHider.setHiding(false);
		gameDisplayHider.setHiding(false);
	}

	private AdvisorSettings settings()
	{
		return AdvisorSettings.builder()
				.dosesWanted(config.dosesWanted())
				.needHammer(config.needHammer())
				.brazierCues(config.brazierCues())
				.healCue(config.healCue())
				.lowWarmthOverride(config.lowWarmth())
				.build();
	}
}
