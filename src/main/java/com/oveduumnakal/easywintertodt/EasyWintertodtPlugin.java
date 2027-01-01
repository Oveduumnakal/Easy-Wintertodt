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

import com.google.inject.Provides;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

/** Shows the next click in a mass Wintertodt game. */
@PluginDescriptor(
	name = "Easy Wintertodt",
	description = "See what to click next and exactly how many roots to fletch for 500 points. "
			+ "Low warmth and idle alerts. For mass games.",
	tags = {"wintertodt", "todt", "wt", "firemaking", "fm", "mass", "minigame", "skilling", "bruma", "brazier",
			"kindling", "pyromancer", "warmth", "crates", "rewards", "helper", "highlight", "timer", "sounds", "idle"},
	conflicts = "Wintertodt"
)
public class EasyWintertodtPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(EasyWintertodtPlugin.class);

	@Inject
	private EasyWintertodtConfig config;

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
	private FloatOverlay floatOverlay;

	@Inject
	private BarsOverlay barsOverlay;

	@Inject
	private WarmthBarHider warmthBarHider;

	@Inject
	private PyromancerOverlay pyromancerOverlay;

	@Inject
	private StandOverlay standOverlay;

	@Inject
	private StandTile standTile;

	@Inject
	private PlayerHider playerHider;

	@Inject
	private GameDisplayHider gameDisplayHider;

	@Inject
	private RoundAlerts roundAlerts;

	@Inject
	private RelightWindow relightWindow;

	@Inject
	private EdgeArrow edgeArrow;

	@Inject
	private BagTabOverlay bagTabOverlay;

	@Inject
	private PanelPainter painter;

	@Inject
	private VolumePreview volumePreview;

	private final StepAdvisor advisor = new StepAdvisor();
	private final PointsLag pointsLag = new PointsLag();
	private final ResultTimer resultTimer = new ResultTimer();
	private final RewardsEarned rewardsEarned = new RewardsEarned();
	private final RoundLog roundLog = new RoundLog();

	/** An error was logged since the plugin was switched on, so it is not repeated every tick. */
	private boolean failed;

	@Override
	protected void startUp()
	{
		failed = false;
		eventBus.register(arenaTracker);
		eventBus.register(activityTracker);
		eventBus.register(snapshotReader);
		eventBus.register(gameDisplayHider);
		painter.prepare(PanelIcon.pictures());
		arenaTracker.startUp();
		playerHider.startUp();
		overlayManager.add(arenaOverlay);
		overlayManager.add(bagOverlay);
		overlayManager.add(gameDisplayHider);
		overlayManager.add(standOverlay);
		overlayManager.add(pyromancerOverlay);
		overlayManager.add(barsOverlay);
		overlayManager.add(floatOverlay);
		overlayManager.add(stepPanel);
		overlayManager.add(edgeArrow);
		overlayManager.add(bagTabOverlay);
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
		overlayManager.remove(standOverlay);
		overlayManager.remove(pyromancerOverlay);
		overlayManager.remove(barsOverlay);
		overlayManager.remove(floatOverlay);
		overlayManager.remove(stepPanel);
		overlayManager.remove(edgeArrow);
		overlayManager.remove(bagTabOverlay);
		volumePreview.cancel();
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
	EasyWintertodtConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(EasyWintertodtConfig.class);
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (EasyWintertodtConfig.GROUP.equals(event.getGroup()) && "volume".equals(event.getKey()))
			volumePreview.changed();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		volumePreview.cancel();
	}

	/** A short connection loss is left out on purpose: the round goes on after it. */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN)
			forget();
	}

	/** After an error nothing stays on the screen, since old advice is worse than none. */
	@Subscribe
	public void onGameTick(GameTick event)
	{
		try
		{
			update();
		}
		catch (RuntimeException e)
		{
			forget();
			if (!failed)
				log.warn("Could not work out this tick", e);

			failed = true;
		}
	}

	private void update()
	{
		RoundSnapshot raw = snapshotReader.read();
		RoundSnapshot settled = pointsLag.settle(raw);
		int rewards = config.showRewards() ? snapshotReader.rewardsOwed() : -1;
		if (settled.getPhase() == RoundPhase.OUTSIDE)
		{
			forget();
			floatOverlay.setRewards(rewards);
			return;
		}

		floatOverlay.setRewards(rewards);

		relightWindow.update(settled, arenaTracker.myBrazierPoint(), System.currentTimeMillis());
		RoundSnapshot snapshot = settled.toBuilder()
				.relightOutOfReach(relightWindow.isOutOfReach())
				.build();
		AdvisorSettings settings = settings();
		Advice advice = advisor.advise(snapshot, settings);
		arenaTracker.setSentToLitBrazier(advice.getStep() == Step.MOVE_BRAZIER);
		roundLog.log(raw, advice.getStep(), activityTracker.isInterrupted());
		highlightState.update(advice, snapshot.getActivity(), config.highlightColor(), config.dangerColor(),
				config.highlightNextStep(), config.highlightSupplies());
		playerHider.setKeepingFriends(config.keepFriendsVisible());
		playerHider.setHiding(config.hidePlayers());
		playerHider.setHidingBars(config.showPyromancerHealth() && snapshot.getPhase() == RoundPhase.WAITING);
		roundAlerts.onTick(snapshot, advice, activityTracker.isInterrupted());

		int earned = rewardsEarned.update(raw.getPhase(), snapshotReader.rewardsOwed());
		String result = resultTimer.update(raw, earned);
		boolean shown = advice.getStep() != Step.OUTSIDE;
		PanelModel card = PanelModels.of(snapshot, advice, settings, roundAlerts.isStopped(), result)
				.toBuilder()
				.rewards(rewards)
				.rewardsEarned(earned)
				.cheering(roundAlerts.isCheering())
				.build();
		stepPanel.setTicksToStart(snapshot.getTicksToStart());
		stepPanel.setModel(shown ? card : null);
		floatOverlay.setStep(config.floatingCount() ? FloatModel.of(card, advice) : null,
				FloatModel.anchor(advice), snapshot.getActivity() == Activity.CHOPPING);
		floatOverlay.setCountdown(config.floatingCount() && snapshot.getPhase() == RoundPhase.WAITING);
		floatOverlay.setRelight(config.floatingCount() && FloatModel.isRelightCounted(snapshot, settings, advice));
		pyromancerOverlay.update(snapshot.getPhase());
		boolean readable = shown && advice.getStep() != Step.UNREADABLE;
		warmthBarHider.setHiding(barsOverlay.isShown() && readable && snapshot.getWarmth() >= 0);
		gameDisplayHider.update(config.hideGameDisplay(), readable && config.showPanel(), raw);
		if (config.showStandTile())
			standTile.update(advice.getStep());
		else
			standTile.clear();
	}

	/** Forgets the visit and stops drawing and hiding. Client thread only. */
	private void forget()
	{
		advisor.reset();
		resultTimer.reset();
		rewardsEarned.reset();
		roundLog.reset();
		roundAlerts.reset();
		highlightState.clear();
		pointsLag.reset();
		stepPanel.clear();
		floatOverlay.clear();
		relightWindow.reset();
		pyromancerOverlay.clear();
		warmthBarHider.setHiding(false);
		standTile.clear();
		playerHider.setHiding(false);
		playerHider.setHidingBars(false);
		gameDisplayHider.show();
	}

	private AdvisorSettings settings()
	{
		return AdvisorSettings.builder()
				.dosesWanted(config.dosesWanted())
				.needHammer(config.needHammer())
				.brazierCues(config.brazierCues())
				.healCue(config.healCue())
				.lowWarmthOverride(config.lowWarmth())
				.goal(config.goal())
				.build();
	}
}
