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

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.SpritePixels;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.Notifier;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.itemstats.ItemStatChanges;
import net.runelite.client.plugins.wintertodt.WintertodtConfig;
import net.runelite.client.plugins.wintertodt.WintertodtPlugin;
import net.runelite.client.plugins.wintertodt.config.WintertodtNotifyDamage;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The real plugin with a make-believe game: that every part is connected to the next. */
public class WholePluginTest
{
	private static final WorldPoint ARENA = new WorldPoint(1622, 3996, 0);
	private static final WorldPoint MINE = new WorldPoint(1621, 3998, 0);
	private static final int DISPLAY = InterfaceID.WintStatus.WARMTH;

	private final Client client = mock(Client.class);
	private final EventBus bus = new EventBus();
	private final Map<Integer, String> texts = new HashMap<>();
	private final Map<Integer, Boolean> hidden = new HashMap<>();
	private final Map<Integer, Integer> varbits = new HashMap<>();
	private final Map<Integer, Integer> sprites = new HashMap<>();
	private final Map<Integer, Widget> widgets = new HashMap<>();
	private final List<Item> bag = new ArrayList<>();
	private final List<Overlay> overlays = new ArrayList<>();
	private final List<RenderCallback> callbacks = new ArrayList<>();
	private final List<Runnable> later = new ArrayList<>();
	private final EasyWintertodtPlugin plugin = new EasyWintertodtPlugin();
	private final ConfigManager configManager = mock(ConfigManager.class);
	private final PluginManager plugins = mock(PluginManager.class);
	private final ChatMessageManager chat = mock(ChatMessageManager.class);
	private final List<Long> delays = new ArrayList<>();
	private final List<Runnable> waiting = new ArrayList<>();
	private final List<ScheduledFuture<?>> futures = new ArrayList<>();

	private Injector injector;
	private WorldPoint at = ARENA;
	private int tick = 100;
	private int sounds;
	private boolean broken;
	private boolean healCue = true;
	private boolean keepFriends;
	private boolean noteShown;
	private int volume = 60;
	private SoundLevel soundLevel = SoundLevel.ALL;
	private boolean brazierCues = true;
	private BarsPosition barsPosition = BarsPosition.UI;
	private final Map<Integer, SpritePixels> pictures = new HashMap<>();

	private final EasyWintertodtConfig config = new EasyWintertodtConfig()
	{
		@Override
		public boolean hidePlayers()
		{
			return true;
		}

		@Override
		public int volume()
		{
			return volume;
		}

		@Override
		public SoundLevel soundLevel()
		{
			return soundLevel;
		}

		@Override
		public boolean overlapNoteShown()
		{
			return noteShown;
		}

		@Override
		public boolean keepFriendsVisible()
		{
			return keepFriends;
		}

		@Override
		public BarsPosition barsPosition()
		{
			return barsPosition;
		}

		@Override
		public boolean healCue()
		{
			return healCue;
		}

		@Override
		public boolean brazierCues()
		{
			return brazierCues;
		}
	};

	@Before
	public void start() throws Exception
	{
		game();
		injector = Guice.createInjector(new Fakes());
		injector.injectMembers(plugin);
		plugin.startUp();
		bus.register(plugin);
		runLater();
	}

	@After
	public void stop() throws Exception
	{
		bus.unregister(plugin);
		plugin.shutDown();
		runLater();
	}

	/** The parts of RuneLite the plugin asks for. */
	private final class Fakes extends AbstractModule
	{
		@Override
		protected void configure()
		{
			ClientThread thread = mock(ClientThread.class);
			doAnswer(call -> later.add(call.getArgument(0))).when(thread)
					.invokeLater(any(Runnable.class));
			OverlayManager manager = mock(OverlayManager.class);
			when(manager.add(any())).thenAnswer(call -> overlays.add(call.getArgument(0)));
			when(manager.remove(any())).thenAnswer(call -> overlays.remove(call.<Overlay>getArgument(0)));
			RenderCallbackManager drawing = mock(RenderCallbackManager.class);
			doAnswer(call -> callbacks.add(call.getArgument(0))).when(drawing)
					.register(any());
			doAnswer(call -> callbacks.remove(call.<RenderCallback>getArgument(0))).when(drawing)
					.unregister(any());
			ScheduledExecutorService executor = mock(ScheduledExecutorService.class);
			doAnswer(call -> ++sounds).when(executor)
					.execute(any());
			when(executor.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenAnswer(call ->
			{
				waiting.add(call.getArgument(0));
				delays.add(call.getArgument(1));
				ScheduledFuture<?> future = mock(ScheduledFuture.class);
				futures.add(future);
				return future;
			});

			bind(Client.class).toInstance(client);
			bind(EasyWintertodtConfig.class).toInstance(config);
			bind(RuneLiteConfig.class).toInstance(mock(RuneLiteConfig.class));
			bind(ClientThread.class).toInstance(thread);
			bind(OverlayManager.class).toInstance(manager);
			bind(RenderCallbackManager.class).toInstance(drawing);
			bind(ItemManager.class).toInstance(mock(ItemManager.class));
			bind(AudioPlayer.class).toInstance(mock(AudioPlayer.class));
			bind(ScheduledExecutorService.class).toInstance(executor);
			bind(Notifier.class).toInstance(mock(Notifier.class));
			bind(ItemStatChanges.class).toInstance(mock(ItemStatChanges.class));
			bind(ModelOutlineRenderer.class).toInstance(mock(ModelOutlineRenderer.class));
			bind(EventBus.class).toInstance(bus);
			bind(ConfigManager.class).toInstance(configManager);
			bind(PluginManager.class).toInstance(plugins);
			bind(ChatMessageManager.class).toInstance(chat);
			bind(EasyWintertodtPlugin.class).toInstance(plugin);
		}
	}

	private void game()
	{
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenAnswer(call -> at);
		when(player.getAnimation()).thenReturn(-1);
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenAnswer(call -> bag.toArray(new Item[0]));
		ItemComposition item = mock(ItemComposition.class);
		when(item.getName()).thenReturn("Thing");
		when(item.getInventoryActions()).thenReturn(new String[5]);
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(new Tile[0][][]);
		@SuppressWarnings("unchecked")
		IndexedObjectSet<NPC> people = mock(IndexedObjectSet.class);
		when(people.iterator()).thenAnswer(call -> Collections.emptyIterator());
		WorldView view = mock(WorldView.class);
		when(view.getScene()).thenReturn(scene);
		when(view.npcs()).thenAnswer(call -> people);

		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getSpriteOverrides()).thenReturn(pictures);
		when(client.createSpritePixels(any(), anyInt(), anyInt())).thenReturn(mock(SpritePixels.class));
		when(client.getTickCount()).thenAnswer(call -> tick);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getTopLevelWorldView()).thenReturn(view);
		when(client.getRealSkillLevel(any())).thenReturn(82);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(container);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getWidget(anyInt())).thenAnswer(call -> widget(call.getArgument(0)));
		when(client.getVarbitValue(anyInt())).thenAnswer(call -> varbit(call.getArgument(0)));
	}

	private int varbit(int id)
	{
		if (broken)
			throw new IllegalStateException("broken on purpose");

		return varbits.getOrDefault(id, 0);
	}

	private Widget widget(int id)
	{
		Widget known = widgets.get(id);
		if (known != null)
			return known;

		Widget widget = mock(Widget.class);
		widgets.put(id, widget);
		when(widget.getText()).thenAnswer(call -> texts.get(id));
		when(widget.getSpriteId()).thenAnswer(call -> sprites.getOrDefault(id, -1));
		when(widget.isSelfHidden()).thenAnswer(call -> hidden.getOrDefault(id, false));
		when(widget.setHidden(anyBoolean())).thenAnswer(call ->
		{
			hidden.put(id, call.getArgument(0));
			return widget;
		});

		return widget;
	}

	private void runLater()
	{
		List<Runnable> now = new ArrayList<>(later);
		later.clear();
		now.forEach(Runnable::run);
	}

	private void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			tick++;
			bus.post(new GameTick());
		}
	}

	private void carry(int roots, int kindling, int... others)
	{
		bag.clear();
		for (int id : others)
			bag.add(new Item(id, 1));

		for (int i = 0; i < roots; i++)
			bag.add(new Item(ItemID.WINT_BRUMA_ROOT, 1));

		for (int i = 0; i < kindling; i++)
			bag.add(new Item(ItemID.WINT_BRUMA_KINDLING, 1));

		while (bag.size() < 28)
			bag.add(new Item(-1, 0));
	}

	private void tools(int roots, int kindling)
	{
		carry(roots, kindling, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER, ItemID.WINT_POTION4);
	}

	private void lobby()
	{
		varbits.put(VarbitID.WINT_TRANSMIT_RESPAWNDELAY, 20);
		varbits.put(VarbitID.WINT_WARMTH, 900);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, "The Wintertodt returns in: 0:12");
		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>0");
		tools(0, 0);
		ticks(3);
	}

	private void round(int energy, int points)
	{
		varbits.put(VarbitID.WINT_TRANSMIT_RESPAWNDELAY, 0);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, "Wintertodt's Energy: " + energy + "%");
		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>" + points);
	}

	private void state(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		bus.post(event);
	}

	private PanelModel panel()
	{
		return injector.getInstance(StepPanel.class)
				.getModel();
	}

	private boolean isDisplayHidden()
	{
		bus.post(new BeforeRender());
		boolean gone = hidden.getOrDefault(DISPLAY, false);
		bus.post(new ClientTick());
		assertFalse("not given back after the frame", hidden.getOrDefault(DISPLAY, false));

		return gone;
	}

	private boolean areOthersDrawn()
	{
		return injector.getInstance(PlayerHider.class)
				.addEntity(mock(Player.class), false);
	}

	@Test
	public void aRoundFromTheLobbyToTheLastLoad()
	{
		lobby();
		assertTrue(panel().isLobby());
		assertEquals("Ready", panel().getTitle());
		assertEquals(90, panel().getWarmth());
		assertEquals(12_000, panel().getCountdown());
		assertEquals(4, panel().getDoses());

		round(90, 200);
		tools(23, 0);
		ticks(2);
		assertFalse(panel().isLobby());
		assertEquals("Fletch", panel().getTitle());
		assertEquals("5 left", panel().getNumber());
		assertEquals("200 / 500", panel().getLine());
		assertEquals(90, panel().getEnergy());
		assertTrue(isDisplayHidden());
		assertFalse(areOthersDrawn());

		tools(0, 23);
		ticks(2);
		assertEquals("Feed", panel().getTitle());
		assertEquals("23 left", panel().getNumber());
	}

	@Test
	public void lowWarmthSoundsAndTurnsThePanelRed()
	{
		lobby();
		round(90, 200);
		tools(23, 0);
		ticks(2);
		int before = sounds;
		varbits.put(VarbitID.WINT_WARMTH, 100);
		ticks(1);

		assertEquals("Drink potion", panel().getTitle());
		assertEquals(Tone.DANGER, panel().getTone());
		assertEquals(before + 1, sounds);
	}

	/** Old advice is worse than none, so an error clears the screen and gives the game's display back. */
	@Test
	public void anErrorClearsTheScreen()
	{
		lobby();
		round(90, 200);
		ticks(2);
		broken = true;
		ticks(3);

		assertNull(panel());
		assertFalse(isDisplayHidden());
		assertTrue(areOthersDrawn());
		assertTrue(injector.getInstance(HighlightState.class)
				.targets()
				.isEmpty());

		broken = false;
		ticks(1);
		assertEquals("Chop", panel().getTitle());
	}

	@Test
	public void unreadableTextsAreSaidAndTheGamesDisplayComesBack()
	{
		lobby();
		round(90, 200);
		tools(23, 0);
		ticks(2);
		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>200 / 500");
		ticks(10);

		assertEquals("Can't read round", panel().getTitle());
		assertFalse(isDisplayHidden());
		assertTrue(injector.getInstance(HighlightState.class)
				.targets()
				.isEmpty());
	}

	/** Logging in inside the arena: the display stays empty for several seconds, which is no fault. */
	@Test
	public void anEmptyDisplayAfterLoggingInIsNotAFault()
	{
		varbits.put(VarbitID.WINT_WARMTH, 1000);
		tools(0, 0);
		ticks(13);
		assertNull(panel());

		round(59, 0);
		ticks(1);
		assertEquals("Chop", panel().getTitle());

		state(GameState.HOPPING);
		texts.clear();
		ticks(40);
		assertEquals("Can't read round", panel().getTitle());
	}

	@Test
	public void leavingAndHoppingForgetTheRound()
	{
		lobby();
		round(90, 200);
		ticks(2);
		at = new WorldPoint(3200, 3200, 0);
		ticks(1);
		assertNull(panel());
		assertTrue(areOthersDrawn());

		at = ARENA;
		ticks(2);
		assertEquals("Chop", panel().getTitle());
		state(GameState.HOPPING);
		assertNull(panel());
	}

	@Test
	public void switchingOffLeavesNothingBehind() throws Exception
	{
		lobby();
		round(90, 200);
		ticks(2);
		assertEquals(10, overlays.size());
		assertEquals(1, callbacks.size());
		bus.post(new BeforeRender());
		assertTrue(hidden.get(DISPLAY));

		stop();
		assertFalse(hidden.get(DISPLAY));
		assertTrue(overlays.isEmpty());
		assertTrue(callbacks.isEmpty());
		assertNull(panel());

		plugin.startUp();
		bus.register(plugin);
		runLater();
		ticks(1);
		assertEquals("Chop", panel().getTitle());
	}

	/** Only the game's own messages count, not what players say. */
	@Test
	public void keepingFriendsVisibleWorksFromTheNextTick()
	{
		Player friend = mock(Player.class);
		when(friend.isFriend()).thenReturn(true);
		lobby();
		PlayerHider hider = injector.getInstance(PlayerHider.class);
		assertFalse(hider.addEntity(friend, false));

		keepFriends = true;
		ticks(1);
		assertTrue(hider.addEntity(friend, false));

		keepFriends = false;
		ticks(1);
		assertFalse(hider.addEntity(friend, false));
	}

	private void changed(String group, String key)
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(group);
		event.setKey(key);
		bus.post(event);
	}

	@Test
	public void aVolumeChangeSoundsOnceTheValueStaysPut()
	{
		changed(EasyWintertodtConfig.GROUP, "volume");
		changed(EasyWintertodtConfig.GROUP, "volume");
		assertEquals("nothing while the value is still moving", 0, sounds);
		assertEquals(2, waiting.size());
		assertEquals(Long.valueOf(500), delays.get(1));
		verify(futures.get(0)).cancel(false);
		verify(futures.get(1), never()).cancel(anyBoolean());

		waiting.get(1)
				.run();
		assertEquals(1, sounds);
	}

	@Test
	public void startingAndOtherSettingsMakeNoSound()
	{
		changed(EasyWintertodtConfig.GROUP, "goal");
		changed("wintertodt", "volume");
		assertTrue(waiting.isEmpty());
		assertEquals(0, sounds);
	}

	@Test
	public void aProfileSwitchAndSwitchingOffDropTheWaitingSound()
	{
		changed(EasyWintertodtConfig.GROUP, "volume");
		bus.post(new ProfileChanged());
		verify(futures.get(0)).cancel(false);

		changed(EasyWintertodtConfig.GROUP, "volume");
		plugin.shutDown();
		verify(futures.get(1)).cancel(false);
		plugin.startUp();
	}

	@Test
	public void theSampleIsSilentAtVolumeZeroAndWithSoundsOff()
	{
		changed(EasyWintertodtConfig.GROUP, "volume");
		volume = 0;
		waiting.get(0)
				.run();
		volume = 60;
		soundLevel = SoundLevel.OFF;
		waiting.get(0)
				.run();
		assertEquals(0, sounds);

		soundLevel = SoundLevel.IMPORTANT;
		waiting.get(0)
				.run();
		assertEquals(1, sounds);
	}

	/** RuneLite's Wintertodt plugin, running or not, with these settings. */
	private void otherWintertodt(boolean active, WintertodtConfig settings)
	{
		WintertodtPlugin other = mock(WintertodtPlugin.class);
		when(plugins.getPlugins()).thenReturn(Collections.singletonList(other));
		when(plugins.isPluginActive(other)).thenReturn(active);
		when(configManager.getConfig(WintertodtConfig.class)).thenReturn(settings);
	}

	/** RuneLite's defaults: the overlay and every notification are on. */
	private static WintertodtConfig defaults()
	{
		return new WintertodtConfig()
		{
		};
	}

	@Test
	public void theOtherPluginIsMentionedOnceAndRemembered()
	{
		otherWintertodt(true, defaults());
		lobby();
		ticks(5);

		ArgumentCaptor<QueuedMessage> said = ArgumentCaptor.forClass(QueuedMessage.class);
		verify(chat).queue(said.capture());
		assertEquals(ChatMessageType.CONSOLE, said.getValue()
				.getType());
		assertTrue(said.getValue()
				.getRuneLiteFormattedMessage()
				.contains("RuneLite's Wintertodt plugin"));
		verify(configManager).setConfiguration(EasyWintertodtConfig.GROUP, "overlapNoteShown", true);
	}

	@Test
	public void nothingIsSaidOutsideTheAreaOrOnceItWasShown()
	{
		otherWintertodt(true, defaults());
		at = new WorldPoint(3200, 3200, 0);
		ticks(3);
		verify(chat, never()).queue(any());

		noteShown = true;
		at = ARENA;
		lobby();
		verify(chat, never()).queue(any());
		verify(configManager, never()).setConfiguration(any(), any(), eq(true));
	}

	@Test
	public void nothingIsSaidOrStoredWhenTheOtherPluginIsOffOrQuiet()
	{
		otherWintertodt(false, defaults());
		lobby();
		at = new WorldPoint(3200, 3200, 0);
		ticks(1);

		WintertodtConfig quiet = mock(WintertodtConfig.class);
		when(quiet.notifyCold()).thenReturn(WintertodtNotifyDamage.OFF);
		when(quiet.notifySnowfall()).thenReturn(WintertodtNotifyDamage.OFF);
		when(quiet.notifyBrazierDamage()).thenReturn(WintertodtNotifyDamage.OFF);
		otherWintertodt(true, quiet);
		at = ARENA;
		ticks(1);
		verify(chat, never()).queue(any());
		verify(configManager, never()).setConfiguration(any(), any(), eq(true));

		when(quiet.roundNotification()).thenReturn(5);
		at = new WorldPoint(3200, 3200, 0);
		ticks(1);
		at = ARENA;
		ticks(1);
		verify(chat).queue(any());
	}

	@Test
	public void publicChatInterruptsNothing()
	{
		lobby();
		round(90, 200);
		tools(20, 3);
		ticks(1);
		say(ChatMessageType.GAMEMESSAGE, WintertodtIds.CHAT_FLETCH);
		ticks(1);
		int before = sounds;
		say(ChatMessageType.PUBLICCHAT, WintertodtIds.CHAT_COLD);
		ticks(1);
		assertEquals(before, sounds);

		say(ChatMessageType.GAMEMESSAGE, WintertodtIds.CHAT_COLD);
		ticks(1);
		assertEquals(before + 1, sounds);
	}

	private void spawnUnlitBrazier()
	{
		spawnBrazier(WintertodtIds.BRAZIER_UNLIT);
	}

	private void spawnBrazier(int id)
	{
		spawnBrazier(id, MINE);
	}

	private void spawnBrazier(int id, WorldPoint spot)
	{
		GameObject brazier = mock(GameObject.class);
		when(brazier.getId()).thenReturn(id);
		when(brazier.getWorldLocation()).thenReturn(spot);
		when(brazier.sizeX()).thenReturn(3);
		GameObjectSpawned event = new GameObjectSpawned();
		event.setGameObject(brazier);
		bus.post(event);
	}

	/** The game's orange bar goes only while ours is above the player's head, and comes back with the setting. */
	@Test
	public void theBarsMoveOverhead()
	{
		BarsOverlay bars = injector.getInstance(BarsOverlay.class);
		lobby();
		round(90, 200);
		ticks(2);
		assertFalse(bars.isShown());
		assertTrue(pictures.isEmpty());

		barsPosition = BarsPosition.OVERHEAD;
		ticks(1);
		assertTrue(bars.isShown());
		assertEquals(2, pictures.size());

		barsPosition = BarsPosition.UI;
		ticks(1);
		assertFalse(bars.isShown());
		assertTrue(pictures.isEmpty());

		barsPosition = BarsPosition.OVERHEAD;
		ticks(1);
		state(GameState.HOPPING);
		assertFalse(bars.isShown());
		assertTrue(pictures.isEmpty());
	}

	private NPC spawnPyromancer(int index, int x)
	{
		NPC npc = mock(NPC.class);
		when(npc.getId()).thenReturn(WintertodtIds.PYROMANCER);
		when(npc.getIndex()).thenReturn(index);
		when(npc.getHealthRatio()).thenReturn(-1);
		when(npc.getHealthScale()).thenReturn(-1);
		when(npc.getWorldLocation()).thenReturn(new WorldPoint(x, ARENA.getY(), 0));
		bus.post(new NpcSpawned(npc));
		return npc;
	}

	@Test
	public void theNearestPyromancersHealthIsShownInARound()
	{
		NPC far = spawnPyromancer(1, ARENA.getX() + 12);
		NPC near = spawnPyromancer(2, ARENA.getX() + 2);
		PyromancerOverlay bar = injector.getInstance(PyromancerOverlay.class);
		lobby();
		assertEquals(-1, bar.shown(), 0);

		round(90, 200);
		when(far.getHealthRatio()).thenReturn(15);
		when(far.getHealthScale()).thenReturn(30);
		ticks(2);
		assertEquals(1, bar.shown(), 0);

		when(near.getHealthRatio()).thenReturn(9);
		when(near.getHealthScale()).thenReturn(30);
		ticks(1);
		when(near.getHealthRatio()).thenReturn(-1);
		ticks(10);
		assertEquals(0.3, bar.shown(), 1e-9);

		when(near.getId()).thenReturn(WintertodtIds.PYROMANCER_DOWN);
		ticks(1);
		assertEquals(0, bar.shown(), 0);

		at = new WorldPoint(ARENA.getX() + 12, ARENA.getY(), 0);
		ticks(1);
		assertEquals(0.5, bar.shown(), 1e-9);

		PlayerHider hider = injector.getInstance(PlayerHider.class);
		assertTrue(hider.addEntity(near, true));
		lobby();
		assertEquals(-1, bar.shown(), 0);
		assertFalse("the game's bar shows between rounds", hider.addEntity(near, true));
		assertTrue("she is gone herself", hider.addEntity(near, false));

		when(far.getHealthRatio()).thenReturn(-1);
		ticks(1);
		round(90, 0);
		ticks(2);
		assertEquals(1, bar.shown(), 0);
		assertTrue(hider.addEntity(near, true));

		state(GameState.HOPPING);
		assertEquals(-1, bar.shown(), 0);
	}

	/** What the game says of her health, in parts of 30; -1 when it says nothing. */
	private static void tell(NPC npc, int ratio)
	{
		when(npc.getHealthRatio()).thenReturn(ratio);
		when(npc.getHealthScale()).thenReturn(ratio < 0 ? -1 : 30);
	}

	/** A round with one pyromancer in view from the wait before it. */
	private NPC watchedPyromancer()
	{
		NPC npc = spawnPyromancer(1, ARENA.getX() + 2);
		lobby();
		round(90, 200);
		ticks(2);
		return npc;
	}

	private PyromancerOverlay healthBar()
	{
		return injector.getInstance(PyromancerOverlay.class);
	}

	private void hurt(NPC npc)
	{
		tell(npc, 9);
		ticks(1);
		tell(npc, -1);
		ticks(1);
	}

	private void unreadableTicks(int count)
	{
		String energy = texts.remove(InterfaceID.WintStatus.ENERGY_TITLE);
		ticks(count);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, energy);
	}

	private void assertBar(double share, boolean old)
	{
		assertEquals(share, healthBar().shown(), 1e-9);
		assertEquals("grey", old, healthBar().old());
	}

	@Test
	public void anUnreadableTickKeepsThePyromancersHealth()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);

		tell(npc, 30);
		String energy = texts.remove(InterfaceID.WintStatus.ENERGY_TITLE);
		ticks(1);
		assertEquals("hidden for the tick", -1, healthBar().shown(), 0);
		tell(npc, -1);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, energy);
		ticks(1);
		assertBar(0.3, false);

		unreadableTicks(20);
		ticks(1);
		assertBar(0.3, false);
	}

	@Test
	public void aPyromancerBackInViewIsGreyUntilToldOf()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);
		bus.post(new NpcDespawned(npc));
		ticks(2);

		NPC back = spawnPyromancer(1, ARENA.getX() + 2);
		ticks(5);
		assertBar(0.3, true);

		tell(back, 24);
		ticks(1);
		assertBar(0.8, false);
		tell(back, -1);
		ticks(5);
		assertBar(0.8, false);
	}

	@Test
	public void beingToldSheIsDownEndsTheGrey()
	{
		NPC npc = watchedPyromancer();
		bus.post(new NpcDespawned(npc));
		ticks(2);
		NPC back = spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(1, true);

		when(back.getId()).thenReturn(WintertodtIds.PYROMANCER_DOWN);
		bus.post(new NpcChanged(back, null));
		ticks(1);
		assertBar(0, false);
	}

	/** She was down when last seen and stands now: full as before, but that is no news of now. */
	@Test
	public void oneWhoGotUpOutOfViewIsGrey()
	{
		NPC npc = watchedPyromancer();
		when(npc.getId()).thenReturn(WintertodtIds.PYROMANCER_DOWN);
		bus.post(new NpcChanged(npc, null));
		ticks(1);
		bus.post(new NpcDespawned(npc));
		ticks(2);

		spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(1, true);
	}

	/** Going down and getting up change which NPC she is, not her number, so she stays watched. */
	@Test
	public void goingDownAndGettingUpInViewIsNotGrey()
	{
		NPC npc = watchedPyromancer();
		assertBar(1, false);
		when(npc.getId()).thenReturn(WintertodtIds.PYROMANCER_DOWN);
		bus.post(new NpcChanged(npc, null));
		ticks(3);
		assertBar(0, false);

		when(npc.getId()).thenReturn(WintertodtIds.PYROMANCER);
		bus.post(new NpcChanged(npc, null));
		ticks(3);
		assertBar(1, false);
	}

	@Test
	public void oneTickOutOfViewIsNotGrey()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);
		for (int i = 0; i < 3; i++)
		{
			bus.post(new NpcDespawned(npc));
			ticks(1);
			npc = spawnPyromancer(1, ARENA.getX() + 2);
			ticks(1);
			assertBar(0.3, false);
		}

		bus.post(new NpcDespawned(npc));
		unreadableTicks(1);
		spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(0.3, false);
	}

	@Test
	public void outOfViewWhileTheDisplayIsUnreadableIsStillOutOfView()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);
		bus.post(new NpcDespawned(npc));
		unreadableTicks(2);
		spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(0.3, true);
	}

	/** The plugin did not see what happened to her before, so it does not claim to know. */
	@Test
	public void oneFirstSeenInMidRoundIsGrey()
	{
		lobby();
		round(90, 200);
		ticks(2);
		NPC npc = spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(1, true);
		tell(npc, 9);
		ticks(1);
		assertBar(0.3, false);
	}

	@Test
	public void leavingTheArenaInARoundForgetsAndTurnsGrey()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);
		at = new WorldPoint(3200, 3200, 0);
		ticks(1);
		at = ARENA;
		ticks(2);
		assertBar(1, true);
	}

	@Test
	public void theNextRoundStartsWithNothingOld()
	{
		NPC npc = watchedPyromancer();
		hurt(npc);
		bus.post(new NpcDespawned(npc));
		ticks(2);
		spawnPyromancer(1, ARENA.getX() + 2);
		ticks(1);
		assertBar(0.3, true);

		lobby();
		round(90, 0);
		ticks(2);
		assertBar(1, false);
	}

	@Test
	public void aBrazierGoingOutStartsTheCountdown()
	{
		lobby();
		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		round(90, 200);
		ticks(2);
		RelightWindow window = injector.getInstance(RelightWindow.class);
		assertEquals(0, window.left(System.currentTimeMillis()));

		spawnUnlitBrazier();
		ticks(1);
		assertTrue(window.left(System.currentTimeMillis()) > 1000);

		state(GameState.HOPPING);
		assertEquals(0, window.left(System.currentTimeMillis()));
	}

	/** A round in which the player feeds their brazier, which the card calls "Feed". */
	private void feedingRound()
	{
		lobby();
		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		round(90, 525);
		tools(23, 0);
		ticks(2);
		assertEquals("Feed", panel().getTitle());
	}

	/** Puts the player this many tiles from the edge of the brazier. */
	private void standAway(int tiles)
	{
		at = new WorldPoint(MINE.getX() + tiles + 1, MINE.getY(), 0);
	}

	/** One tick at each distance, and the card's title on every one of them. */
	private void ticksAt(String title, int... tiles)
	{
		for (int away : tiles)
		{
			standAway(away);
			ticks(1);
			assertEquals("at " + away + " tiles", title, panel().getTitle());
		}
	}

	/** Somebody else lights a brazier that far off first; one that stays out is worth the walk. */
	@Test
	public void farFromABrazierThatGoesOutTheBagStepStays()
	{
		feedingRound();
		spawnUnlitBrazier();
		ticksAt("Feed", 12, 12, 12, 12, 12);
		ticksAt("Relight brazier", 12, 12);
	}

	@Test
	public void aRunThatStartsInReachKeepsTheRelightCueAllTheWay()
	{
		feedingRound();
		for (int[] run : new int[][] {{6, 4, 2, 1, 1, 1}, {5, 3, 1, 1, 1, 1}, {2, 1, 1, 1, 1, 1}, {6, 6, 6, 4, 2, 1}})
		{
			spawnBrazier(WintertodtIds.BRAZIER_LIT);
			ticksAt("Feed", run[0]);
			spawnUnlitBrazier();
			ticksAt("Relight brazier", run);
		}
	}

	@Test
	public void aRunThatStartsTooLateGetsNoRelightCue()
	{
		feedingRound();
		spawnUnlitBrazier();
		ticksAt("Feed", 10, 10, 8, 6, 4);
		ticksAt("Relight brazier", 2);
	}

	/** At the roots, 7 and 8 tiles off, the cue could not be reached in time. */
	@Test
	public void theRootsGetNoRelightCue()
	{
		feedingRound();
		for (int away : new int[] {7, 8})
		{
			spawnBrazier(WintertodtIds.BRAZIER_LIT);
			ticksAt("Feed", away);
			spawnUnlitBrazier();
			ticksAt("Feed", away, away, away, away);
		}
	}

	@Test
	public void theRelightCueEndsWhenSomebodyElseLightsIt()
	{
		feedingRound();
		spawnUnlitBrazier();
		ticksAt("Relight brazier", 6, 4);
		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		ticksAt("Feed", 4);

		spawnUnlitBrazier();
		ticksAt("Feed", 12);
	}

	/** A brazier first seen out, as after joining late, counts from that tick. */
	@Test
	public void atARoundsStartAFarBrazierIsNotLitAtOnce()
	{
		lobby();
		spawnUnlitBrazier();
		standAway(12);
		round(90, 0);
		tools(0, 0);
		ticksAt("Chop", 12, 12, 12, 12, 12);
		ticksAt("Light brazier", 12, 12);
	}

	@Test
	public void atARoundsStartTheTinderboxWaitsToo()
	{
		lobby();
		spawnUnlitBrazier();
		standAway(12);
		round(90, 0);
		carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.HAMMER, ItemID.WINT_POTION4);
		ticksAt("Chop", 12, 12, 12, 12, 12);
		ticksAt("Get a tinderbox", 12);
	}

	/** Once there, the lit brazier is the player's, so a relit old one does not call them back. */
	@Test
	public void theLitBrazierTheCardSentThePlayerToBecomesTheirs()
	{
		brazierCues = false;
		WorldPoint other = new WorldPoint(1639, 3998, 0);
		ArenaTracker arena = injector.getInstance(ArenaTracker.class);
		lobby();
		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		spawnBrazier(WintertodtIds.BRAZIER_LIT, other);
		round(60, 525);
		tools(23, 0);
		animate(client.getLocalPlayer(), AnimationID.HUMAN_PICKUPTABLE);
		ticks(3);
		animate(client.getLocalPlayer(), -1);

		at = new WorldPoint(1637, 3998, 0);
		ticks(2);
		assertEquals("passing by moves nothing", MINE, arena.myBrazierPoint());

		at = ARENA;
		spawnUnlitBrazier();
		ticks(12);
		assertEquals("Use lit brazier", panel().getTitle());

		at = new WorldPoint(1636, 3998, 0);
		ticks(1);
		assertEquals("not beside it yet", MINE, arena.myBrazierPoint());

		at = new WorldPoint(1637, 3998, 0);
		ticks(1);
		assertEquals(other, arena.myBrazierPoint());
		assertEquals("Feed", panel().getTitle());

		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		ticks(2);
		assertEquals(other, arena.myBrazierPoint());
		assertEquals("Feed", panel().getTitle());
	}

	/** Alone with a full bag and no potion: one stop sound as the wait turns into something to do. */
	@Test
	public void aStrandedPlayerIsSentForAPotionWithOneSound()
	{
		spawnUnlitBrazier();
		NPC pyromancer = mock(NPC.class);
		when(pyromancer.getId()).thenReturn(WintertodtIds.PYROMANCER_DOWN);
		when(pyromancer.getWorldLocation()).thenReturn(new WorldPoint(1619, 3996, 0));
		bus.post(new NpcSpawned(pyromancer));
		lobby();
		round(60, 525);
		carry(24, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER);
		ticks(2);
		assertEquals("Wait for brazier", panel().getTitle());

		int before = sounds;
		ticks(30);
		assertEquals("Make space", panel().getTitle());
		assertEquals(before + 1, sounds);
		assertTrue(injector.getInstance(HighlightState.class)
				.targets()
				.contains(Target.CRATE_POTION));
	}

	/** The pyromancer of the southwest brazier, spawned in the game's state given. */
	private NPC spawnPyromancer(int id)
	{
		NPC pyromancer = mock(NPC.class);
		when(pyromancer.getId()).thenReturn(id);
		when(pyromancer.getWorldLocation()).thenReturn(new WorldPoint(1619, 3996, 0));
		bus.post(new NpcSpawned(pyromancer));
		return pyromancer;
	}

	/** Alone at the brazier with a full bag and no potion, her pyromancer down as the game and its display say. */
	private NPC strandedAtTheBrazier()
	{
		sprites.put(InterfaceID.WintStatus.PYRO1, SpriteID.WintIcons.MAGIC_RED);
		spawnUnlitBrazier();
		NPC pyromancer = spawnPyromancer(WintertodtIds.PYROMANCER_DOWN);
		lobby();
		round(60, 525);
		carry(24, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER);
		ticks(2);
		assertEquals("Wait for brazier", panel().getTitle());
		return pyromancer;
	}

	private void dropTwoRootsAndHold(int... items)
	{
		int[] held = new int[items.length + 4];
		held[0] = ItemID.KNIFE;
		held[1] = ItemID.DRAGON_AXE;
		held[2] = ItemID.TINDERBOX;
		held[3] = ItemID.HAMMER;
		System.arraycopy(items, 0, held, 4, items.length);
		carry(22, 0, held);
	}

	/** A few ticks somewhere, the card saying the same on each of them. */
	private void ticksStanding(String title, int x, int y)
	{
		at = new WorldPoint(x, y, 0);
		for (int i = 0; i < 3; i++)
		{
			ticks(1);
			assertEquals(title, panel().getTitle());
		}
	}

	private Set<Target> outlined()
	{
		return injector.getInstance(HighlightState.class)
				.targets();
	}

	/** The game sends no pyromancer this far off, so the trip must not end when she drops out of view. */
	@Test
	public void theTripForAPotionOutlastsThePyromancerLeavingView()
	{
		NPC pyromancer = strandedAtTheBrazier();
		int before = sounds;
		ticks(10);
		assertEquals("Make space", panel().getTitle());
		assertEquals(before + 1, sounds);

		dropTwoRootsAndHold();
		ticksStanding("Get a potion", 1624, 3988);
		bus.post(new NpcDespawned(pyromancer));
		ticksStanding("Get a potion", 1626, 3983);

		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>?");
		sprites.remove(InterfaceID.WintStatus.PYRO1);
		ticks(1);
		assertEquals("Get a potion", panel().getTitle());
		round(60, 525);
		sprites.put(InterfaceID.WintStatus.PYRO1, SpriteID.WintIcons.MAGIC_RED);

		dropTwoRootsAndHold(ItemID.WINT_VIAL);
		ticksStanding("Get a potion", 1625, 3979);
		dropTwoRootsAndHold(ItemID.WINT_VIAL, ItemID.WINT_HERB);
		ticksStanding("Get a potion", 1625, 3979);
		dropTwoRootsAndHold(ItemID.WINT_POTION4);
		ticksStanding("Heal pyromancer", 1625, 3979);
		assertEquals("she is not there to outline", EnumSet.of(Target.MY_BRAZIER), outlined());
		ticksStanding("Heal pyromancer", 1624, 3990);

		pyromancer = spawnPyromancer(WintertodtIds.PYROMANCER_DOWN);
		ticksStanding("Heal pyromancer", 1622, 3996);
		assertEquals(EnumSet.of(Target.PYROMANCER), outlined());

		when(pyromancer.getId()).thenReturn(WintertodtIds.PYROMANCER);
		bus.post(new NpcChanged(pyromancer, null));
		dropTwoRootsAndHold(ItemID.WINT_POTION3);
		ticks(1);
		assertEquals("she is seen up before the display says so", "Relight brazier", panel().getTitle());
		sprites.remove(InterfaceID.WintStatus.PYRO1);
		ticksStanding("Relight brazier", 1622, 3996);
		spawnBrazier(WintertodtIds.BRAZIER_LIT);
		ticks(1);
		assertEquals("Feed", panel().getTitle());
		assertEquals("one stop sound, as the wait became a trip", before + 1, sounds);
	}

	@Test
	public void aPyromancerHealedByAnotherOutOfViewEndsTheTrip()
	{
		NPC pyromancer = strandedAtTheBrazier();
		ticks(10);
		int before = sounds;
		dropTwoRootsAndHold();
		bus.post(new NpcDespawned(pyromancer));
		ticksStanding("Get a potion", 1626, 3983);

		sprites.remove(InterfaceID.WintStatus.PYRO1);
		ticksStanding("Relight brazier", 1626, 3985);
		dropTwoRootsAndHold(ItemID.WINT_POTION4);
		ticksStanding("Relight brazier", 1624, 3990);
		spawnPyromancer(WintertodtIds.PYROMANCER);
		ticksStanding("Relight brazier", 1622, 3996);
		assertEquals(before, sounds);
	}

	/** The display is north up, one picture to a corner: southwest, northwest, northeast, southeast. */
	@Test
	public void theDisplaysRedHatMarksThePyromancerOfItsOwnCorner()
	{
		WorldPoint[] corners = {MINE, new WorldPoint(1621, 4016, 0), new WorldPoint(1639, 4016, 0),
			new WorldPoint(1639, 3998, 0)};
		int[] parts = {InterfaceID.WintStatus.PYRO1, InterfaceID.WintStatus.PYRO2, InterfaceID.WintStatus.PYRO3,
			InterfaceID.WintStatus.PYRO4};
		for (int corner = 0; corner < corners.length; corner++)
		{
			state(GameState.HOPPING);
			sprites.clear();
			for (int other = 0; other < parts.length; other++)
			{
				if (other != corner)
					sprites.put(parts[other], SpriteID.WintIcons.MAGIC_RED);
			}

			lobby();
			at = new WorldPoint(corners[corner].getX(), corners[corner].getY() - 2, 0);
			spawnBrazier(WintertodtIds.BRAZIER_LIT, corners[corner]);
			round(90, 525);
			carry(0, 24, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER);
			ticks(2);
			spawnBrazier(WintertodtIds.BRAZIER_UNLIT, corners[corner]);
			ticks(1);
			assertEquals("corner " + corner, "Relight brazier", panel().getTitle());

			sprites.put(parts[corner], SpriteID.WintIcons.MAGIC_RED);
			ticks(1);
			assertEquals("corner " + corner, "Wait for brazier", panel().getTitle());
		}
	}

	@Test
	public void eachCueHasItsOwnSetting()
	{
		healCue = false;
		lobby();
		spawnUnlitBrazier();
		round(90, 525);
		tools(23, 0);
		ticks(2);
		assertEquals("Relight brazier", panel().getTitle());

		brazierCues = false;
		healCue = true;
		ticks(1);
		assertEquals("Wait for brazier", panel().getTitle());
	}

	/** The braziers too far away to be in the scene are read from the game's display. */
	@Test
	public void distantBraziersComeFromTheDisplay()
	{
		for (int part : new int[] {InterfaceID.WintStatus.BRAZIER2, InterfaceID.WintStatus.BRAZIER4})
			sprites.put(part, WintertodtIds.SPRITE_LIT);

		lobby();
		spawnUnlitBrazier();
		brazierCues = false;
		round(90, 525);
		tools(23, 0);
		ticks(12);
		assertEquals("Use lit brazier", panel().getTitle());
	}

	private void animate(Player who, int animation)
	{
		when(who.getAnimation()).thenReturn(animation);
		AnimationChanged event = new AnimationChanged();
		event.setActor(who);
		bus.post(event);
	}

	/** Points come a tick after the item is fed, which must not call for one more fletch. */
	@Test
	public void pointsOnTheirWayAreCounted()
	{
		lobby();
		round(90, 450);
		tools(0, 2);
		animate(client.getLocalPlayer(), AnimationID.HUMAN_PICKUPTABLE);
		ticks(1);
		tools(0, 1);
		ticks(1);
		assertEquals("475 / 500", panel().getLine());
	}

	@Test
	public void onlyThePlayersOwnAnimationsCount()
	{
		lobby();
		round(90, 100);
		tools(0, 9);
		animate(mock(Player.class), AnimationID.HUMAN_PICKUPTABLE);
		ticks(1);
		int before = sounds;
		say(ChatMessageType.GAMEMESSAGE, WintertodtIds.CHAT_COLD);
		ticks(1);
		assertEquals(before, sounds);
	}

	/** What the game hides itself stays hidden. */
	@Test
	public void aPartTheGameHidIsLeftAlone()
	{
		lobby();
		round(90, 200);
		ticks(2);
		hidden.put(InterfaceID.WintStatus.ENERGY, true);
		bus.post(new BeforeRender());
		bus.post(new ClientTick());
		assertTrue(hidden.get(InterfaceID.WintStatus.ENERGY));
	}

	/** Fletching ends by itself: the sound comes after the idle delay of 5 ticks, not 3 ticks later. */
	@Test
	public void theIdleSoundFollowsTheDelayFromTheLastAnimation()
	{
		lobby();
		round(90, 100);
		tools(9, 9);
		animate(client.getLocalPlayer(), AnimationID.HUMAN_FLETCHING);
		ticks(2);
		int before = sounds;
		animate(client.getLocalPlayer(), -1);
		ticks(4);
		assertEquals("too soon", before, sounds);
		ticks(1);
		assertEquals(before + 1, sounds);
	}

	private void say(ChatMessageType type, String text)
	{
		ChatMessage message = new ChatMessage();
		message.setType(type);
		message.setMessage(text);
		bus.post(message);
	}
}
