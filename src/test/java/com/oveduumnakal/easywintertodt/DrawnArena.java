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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.IntPredicate;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import org.slf4j.LoggerFactory;

import net.runelite.api.Client;
import net.runelite.api.CollisionData;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.IndexedObjectSet;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.Menu;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.SpritePixels;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.Notifier;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.itemstats.ItemStatChanges;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;
import net.runelite.client.ui.overlay.tooltip.TooltipOverlay;
import net.runelite.client.ui.overlay.worldmap.WorldMapOverlay;
import net.runelite.client.util.AsyncBufferedImage;

import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * The real plugin and its real overlays over a make-believe arena that a make-believe camera looks at from the south,
 * so that what each overlay draws can be looked at. Every setting is its default until a test changes it, except that
 * the highlight does not glow, so a frame is the same whenever it is drawn.
 */
final class DrawnArena
{
	static final int WIDTH = 800;
	static final int HEIGHT = 600;

	/** Where the player stands, unless a test moves them. */
	static final WorldPoint START = new WorldPoint(1622, 3996, 0);

	/** The player's brazier. */
	static final WorldPoint MINE = new WorldPoint(1621, 3998, 0);

	/** The roots. */
	static final WorldPoint ROOTS = new WorldPoint(1626, 3999, 0);

	private static final int BASE_X = START.getX() - 50;
	private static final int BASE_Y = START.getY() - 50;

	/** One outline the game was asked to draw. */
	static final class Outline
	{
		/** The object or NPC outlined. */
		final Object around;

		final int width;
		final Color color;

		private Outline(Object around, int width, Color color)
		{
			this.around = around;
			this.width = width;
			this.color = color;
		}
	}

	final EasyWintertodtConfig config = mock(EasyWintertodtConfig.class,
			withSettings().defaultAnswer(CALLS_REAL_METHODS));
	final Client client = mock(Client.class);
	final EasyWintertodtPlugin plugin = new EasyWintertodtPlugin();
	final Map<Integer, SpritePixels> pictures = new HashMap<>();
	final Map<Integer, Integer> varbits = new HashMap<>();
	Injector injector;
	WorldPoint at = START;

	/** Whether the player's bag is open. */
	boolean bagOpen = true;

	/** Whether the game fails on the next read, which the plugin takes as an error. */
	boolean broken;

	/** The first failure the plugin or the event bus has logged, which the plugin itself carries on from. */
	private static String logged;

	static
	{
		AppenderBase<ILoggingEvent> listener = new AppenderBase<ILoggingEvent>()
		{
			@Override
			protected void append(ILoggingEvent event)
			{
				String from = event.getLoggerName();
				boolean ours = from.startsWith("com.oveduumnakal") || from.equals(EventBus.class.getName());
				if (ours && event.getThrowableProxy() != null && logged == null)
					logged = event.getFormattedMessage() + ": " + event.getThrowableProxy()
							.getClassName() + " " + event.getThrowableProxy()
							.getMessage();
			}
		};
		Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
		listener.setContext(root.getLoggerContext());
		listener.start();
		root.addAppender(listener);
	}

	private final EventBus bus = new EventBus();
	private final Map<Integer, String> texts = new HashMap<>();
	private final Map<Integer, Boolean> hidden = new HashMap<>();
	private final Map<Integer, Widget> widgets = new HashMap<>();
	private final List<Item> bag = new ArrayList<>();
	private final List<Outline> outlines = new ArrayList<>();
	private final List<Runnable> later = new ArrayList<>();
	private final Menu menu = mock(Menu.class);
	private final ItemManager items = mock(ItemManager.class);
	private int tick = 100;

	/** A plugin switched on in the arena, between rounds, with every tool in the bag. */
	DrawnArena()
	{
		logged = null;
		doReturn(GlowSpeed.SOLID).when(config)
				.glowSpeed();
		game();
		pictures();
		injector = Guice.createInjector(new Fakes());
		injector.injectMembers(plugin);
		plugin.startUp();
		bus.register(plugin);
		runLater();
		check();
	}

	/** Fails the test on a logged failure, so that a crash cannot pass for nothing being drawn. */
	private void check()
	{
		if (broken)
			logged = null;

		assertNull("the plugin logged a failure", logged);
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

			bind(Client.class).toInstance(client);
			bind(EasyWintertodtConfig.class).toInstance(config);
			bind(RuneLiteConfig.class).toInstance(mock(RuneLiteConfig.class));
			bind(ClientThread.class).toInstance(thread);
			bind(ConfigManager.class).toInstance(mock(ConfigManager.class));
			bind(ChatMessageManager.class).toInstance(mock(ChatMessageManager.class));
			bind(TooltipOverlay.class).toInstance(mock(TooltipOverlay.class));
			bind(WorldMapOverlay.class).toInstance(mock(WorldMapOverlay.class));
			bind(RenderCallbackManager.class).toInstance(mock(RenderCallbackManager.class));
			bind(ItemManager.class).toInstance(items);
			bind(AudioPlayer.class).toInstance(mock(AudioPlayer.class));
			bind(ScheduledExecutorService.class).toInstance(mock(ScheduledExecutorService.class));
			bind(Notifier.class).toInstance(mock(Notifier.class));
			bind(ItemStatChanges.class).toInstance(mock(ItemStatChanges.class));
			bind(ModelOutlineRenderer.class).toInstance(renderer());
			bind(EventBus.class).toInstance(bus);
			bind(PluginManager.class).toInstance(mock(PluginManager.class));
			bind(EasyWintertodtPlugin.class).toInstance(plugin);
		}
	}

	private ModelOutlineRenderer renderer()
	{
		ModelOutlineRenderer renderer = mock(ModelOutlineRenderer.class);
		doAnswer(call -> outlines.add(new Outline(call.getArgument(0), call.getArgument(1), call.getArgument(2))))
				.when(renderer)
				.drawOutline(any(TileObject.class), anyInt(), any(Color.class), anyInt());
		doAnswer(call -> outlines.add(new Outline(call.getArgument(0), call.getArgument(1), call.getArgument(2))))
				.when(renderer)
				.drawOutline(any(NPC.class), anyInt(), any(Color.class), anyInt());

		return renderer;
	}

	private void game()
	{
		Player player = mock(Player.class);
		when(player.getWorldLocation()).thenAnswer(call -> at);
		when(player.getLocalLocation()).thenAnswer(call -> local(at));
		when(player.getAnimation()).thenReturn(-1);
		ItemContainer container = mock(ItemContainer.class);
		when(container.getItems()).thenAnswer(call -> bag.toArray(new Item[0]));
		ItemComposition item = mock(ItemComposition.class);
		when(item.getName()).thenReturn("Thing");
		when(item.getInventoryActions()).thenReturn(new String[5]);
		when(menu.getMenuEntries()).thenReturn(new MenuEntry[0]);

		WorldView view = view();
		when(client.getTopLevelWorldView()).thenReturn(view);
		when(client.getWorldView(anyInt())).thenReturn(view);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getSpriteOverrides()).thenReturn(pictures);
		when(client.createSpritePixels(any(), anyInt(), anyInt())).thenReturn(mock(SpritePixels.class));
		when(client.getTickCount()).thenAnswer(call -> tick);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getMenu()).thenReturn(menu);
		when(client.getRealSkillLevel(any())).thenReturn(82);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(container);
		when(client.getItemDefinition(anyInt())).thenReturn(item);
		when(client.getWidget(anyInt())).thenAnswer(call -> widget(call.getArgument(0)));
		when(client.getVarbitValue(anyInt())).thenAnswer(call -> varbit(call.getArgument(0)));

		lookAt(START);
		when(client.getCameraZ()).thenReturn(-800);
		when(client.getScale()).thenReturn(512);
		when(client.getViewportWidth()).thenReturn(WIDTH);
		when(client.getViewportHeight()).thenReturn(HEIGHT);
	}

	private int varbit(int id)
	{
		if (broken)
			throw new IllegalStateException("broken on purpose");

		return varbits.getOrDefault(id, 0);
	}

	private static WorldView view()
	{
		CollisionData map = mock(CollisionData.class);
		when(map.getFlags()).thenReturn(new int[104][104]);
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(new Tile[0][][]);
		@SuppressWarnings("unchecked")
		IndexedObjectSet<NPC> people = mock(IndexedObjectSet.class);
		when(people.iterator()).thenAnswer(call -> new ArrayList<NPC>().iterator());
		WorldView view = mock(WorldView.class);
		when(scene.getExtendedTileSettings()).thenReturn(new byte[4][184][184]);
		when(view.getScene()).thenReturn(scene);
		when(view.npcs()).thenAnswer(call -> people);
		when(view.getBaseX()).thenReturn(BASE_X);
		when(view.getBaseY()).thenReturn(BASE_Y);
		when(view.getSizeX()).thenReturn(104);
		when(view.getSizeY()).thenReturn(104);
		when(view.getTileHeights()).thenReturn(new int[4][105][105]);
		when(view.getTileSettings()).thenReturn(new byte[4][105][105]);
		when(view.getCollisionMaps()).thenReturn(new CollisionData[] {map});

		return view;
	}

	/** Each item's picture is a square, and its outline a ring one pixel around it in the colour asked for. */
	private void pictures()
	{
		when(items.getImage(anyInt())).thenAnswer(call ->
		{
			AsyncBufferedImage image = new AsyncBufferedImage(mock(ClientThread.class), 36, 32,
					BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			g.drawImage(picture(Color.GRAY, 10, 8, 16, 16), 0, 0, null);
			g.dispose();

			return image;
		});
		when(items.getItemOutline(anyInt(), anyInt(), any(Color.class))).thenAnswer(call ->
		{
			BufferedImage ring = picture(call.getArgument(2), 9, 7, 18, 18);
			BufferedImage inside = picture(Color.GRAY, 10, 8, 16, 16);
			for (int y = 0; y < ring.getHeight(); y++)
				for (int x = 0; x < ring.getWidth(); x++)
					if (inside.getRGB(x, y) >>> 24 != 0)
						ring.setRGB(x, y, 0);

			return ring;
		});
	}

	private static BufferedImage picture(Color color, int x, int y, int width, int height)
	{
		BufferedImage image = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setColor(color);
		g.fillRect(x, y, width, height);
		g.dispose();

		return image;
	}

	private Widget widget(int id)
	{
		Widget known = widgets.get(id);
		if (known != null)
			return known;

		Widget widget = mock(Widget.class);
		widgets.put(id, widget);
		when(widget.getText()).thenAnswer(call -> texts.get(id));
		when(widget.getSpriteId()).thenReturn(-1);
		when(widget.getBounds()).thenReturn(new Rectangle(720, 560, 30, 30));
		when(widget.isSelfHidden()).thenAnswer(call -> hidden.getOrDefault(id, false));
		when(widget.isHidden()).thenAnswer(call -> id == InterfaceID.Inventory.ITEMS ? !bagOpen
				: hidden.getOrDefault(id, false));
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

	/** Stands the camera south of a tile, where it sees it in the middle of the screen. */
	void lookAt(WorldPoint spot)
	{
		LocalPoint middle = local(spot);
		when(client.getCameraX()).thenReturn(middle.getX());
		when(client.getCameraY()).thenReturn(middle.getY() - 2048);
	}

	/** Switches the plugin off and on again. */
	void restart() throws Exception
	{
		bus.unregister(plugin);
		plugin.shutDown();
		runLater();
		plugin.startUp();
		bus.register(plugin);
		runLater();
	}

	/** Runs some game ticks. */
	void ticks(int count)
	{
		for (int i = 0; i < count; i++)
		{
			tick++;
			bus.post(new GameTick());
		}

		check();
	}

	/** Posts an event as the game would. */
	void post(Object event)
	{
		bus.post(event);
		check();
	}

	/** Logs out or hops. */
	void state(GameState state)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(state);
		bus.post(event);
	}

	/** Puts these in the bag, and nothing else. */
	void carry(int roots, int kindling, int... others)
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

	/** Every tool and a full potion, with roots and kindling. */
	void tools(int roots, int kindling)
	{
		carry(roots, kindling, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER, ItemID.WINT_POTION4);
	}

	/** The wait for a round, this many game ticks before it starts. */
	void lobby(int respawn)
	{
		varbits.put(VarbitID.WINT_TRANSMIT_RESPAWNDELAY, respawn);
		varbits.put(VarbitID.WINT_WARMTH, 900);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, "The Wintertodt returns in: 0:12");
		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>0");
		ticks(3);
	}

	/** A running round; the next tick reads it. */
	void round(int energy, int points)
	{
		varbits.put(VarbitID.WINT_TRANSMIT_RESPAWNDELAY, 0);
		varbits.putIfAbsent(VarbitID.WINT_WARMTH, 900);
		texts.put(InterfaceID.WintStatus.ENERGY_TITLE, "Wintertodt's Energy: " + energy + "%");
		texts.put(InterfaceID.WintStatus.POINTS, "Points<br>" + points);
	}

	/** Sets the warmth, out of 100. */
	void warmth(int percent)
	{
		varbits.put(VarbitID.WINT_WARMTH, percent * 10);
	}

	/** Where a tile is in the scene. */
	static LocalPoint local(WorldPoint spot)
	{
		return new LocalPoint((spot.getX() - BASE_X) * 128 + 64, (spot.getY() - BASE_Y) * 128 + 64, 0);
	}

	/** Puts an object in the scene; one at the same tile as an older brazier takes its place. */
	GameObject object(int id, WorldPoint spot)
	{
		GameObject object = mock(GameObject.class);
		int size = WintertodtIds.isBrazier(id) ? 3 : 1;
		Point min = new Point(spot.getX() - BASE_X - size / 2, spot.getY() - BASE_Y - size / 2);
		when(object.getId()).thenReturn(id);
		when(object.getWorldLocation()).thenReturn(spot);
		when(object.getLocalLocation()).thenReturn(local(spot));
		when(object.sizeX()).thenReturn(size);
		when(object.getSceneMinLocation()).thenReturn(min);
		when(object.getSceneMaxLocation()).thenReturn(new Point(min.getX() + size - 1, min.getY() + size - 1));
		when(object.getClickbox()).thenReturn(new Rectangle(10, 10, 20, 20));
		GameObjectSpawned event = new GameObjectSpawned();
		event.setGameObject(object);
		bus.post(event);

		return object;
	}

	/** Puts a pyromancer in the scene. */
	NPC pyromancer(int id, WorldPoint spot)
	{
		NPC npc = mock(NPC.class);
		when(npc.getId()).thenReturn(id);
		when(npc.getWorldLocation()).thenReturn(spot);
		when(npc.getLocalLocation()).thenReturn(local(spot));
		when(npc.getHealthRatio()).thenReturn(-1);
		when(npc.getHealthScale()).thenReturn(-1);
		bus.post(new NpcSpawned(npc));

		return npc;
	}

	/** Rests the mouse on an item in the bag. */
	void hover(int itemId)
	{
		Widget widget = mock(Widget.class);
		when(widget.getId()).thenReturn(InterfaceID.Inventory.ITEMS);
		when(widget.getItemId()).thenReturn(itemId);
		MenuEntry entry = mock(MenuEntry.class);
		when(entry.getWidget()).thenReturn(widget);
		when(entry.getOption()).thenReturn(WintertodtIds.doses(itemId) > 0 ? "Drink" : "Eat");
		when(menu.getMenuEntries()).thenReturn(new MenuEntry[] {entry});
	}

	/** Draws one frame of an overlay. */
	BufferedImage draw(Class<? extends Overlay> overlay)
	{
		outlines.clear();
		lendBag();
		BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setClip(0, 0, WIDTH, HEIGHT);
		injector.getInstance(overlay)
				.render(g);
		g.dispose();
		check();

		return image;
	}

	/** The outlines the arena overlay asks the game for in one frame, without the dark rims under them. */
	List<Outline> outlines()
	{
		draw(ArenaOverlay.class);
		List<Outline> bright = new ArrayList<>();
		for (Outline outline : outlines)
		{
			if (outline.color.getRed() != 12 || outline.color.getGreen() != 14)
				bright.add(outline);
		}

		return bright;
	}

	/** The outline around one thing, or {@code null} when it has none. */
	Outline outline(Object around)
	{
		for (Outline outline : outlines())
		{
			if (outline.around == around)
				return outline;
		}

		return null;
	}

	/** The words one frame of an overlay writes. */
	List<String> words(Class<? extends Overlay> overlay)
	{
		List<String> words = new ArrayList<>();
		Graphics2D g = mock(Graphics2D.class, withSettings().stubOnly()
				.defaultAnswer(call ->
				{
					String name = call.getMethod()
							.getName();
					if (name.equals("create"))
						return call.getMock();

					if (name.equals("drawString"))
						words.add(call.getArgument(0));

					return name.equals("getTransform") ? new AffineTransform() : null;
				}));
		injector.getInstance(overlay)
				.render(g);

		return words;
	}

	/** The bag overlay is told of the items as the game tells it: where each one is on the screen. */
	private void lendBag()
	{
		Widget holder = mock(Widget.class);
		when(holder.getBounds()).thenReturn(new Rectangle(0, 0, WIDTH, HEIGHT));
		Widget slot = mock(Widget.class);
		when(slot.getId()).thenReturn(InterfaceID.Inventory.ITEMS);
		when(slot.getParent()).thenReturn(holder);
		List<WidgetItem> shown = new ArrayList<>();
		for (int i = 0; i < bag.size(); i++)
		{
			if (bag.get(i)
					.getId() < 0)
				continue;

			Rectangle place = new Rectangle(560 + i % 4 * 42, 250 + i / 4 * 36, 36, 32);
			shown.add(new WidgetItem(bag.get(i)
					.getId(), 1, place, slot, null));
		}

		injector.getInstance(OverlayManager.class)
				.setWidgetItems(shown);
	}

	/** Whether the game's display is gone for the next frame; it is given back after it. */
	boolean isDisplayHidden()
	{
		bus.post(new BeforeRender());
		boolean gone = hidden.getOrDefault(InterfaceID.WintStatus.WARMTH, false);
		bus.post(new ClientTick());

		return gone;
	}

	/** How many pixels of a picture something is true of. */
	static int count(BufferedImage image, IntPredicate wanted)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				if (wanted.test(image.getRGB(x, y)))
					count++;

		return count;
	}

	/** How many pixels have anything on them. */
	static int painted(BufferedImage image)
	{
		return count(image, argb -> argb >>> 24 != 0);
	}

	/** How many pixels are clearly of a colour that is strong in some channels and weak in the others. */
	static int painted(BufferedImage image, Color color)
	{
		return count(image, argb ->
		{
			Color c = new Color(argb, true);
			return c.getAlpha() > 100 && near(c.getRed(), color.getRed()) && near(c.getGreen(), color.getGreen())
					&& near(c.getBlue(), color.getBlue());
		});
	}

	private static boolean near(int found, int wanted)
	{
		return Math.abs(found - wanted) <= 40;
	}

	/** The smallest rectangle around what is drawn. */
	static Rectangle bounds(BufferedImage image)
	{
		Rectangle all = null;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if (image.getRGB(x, y) >>> 24 != 0)
				{
					if (all == null)
						all = new Rectangle(x, y, 1, 1);
					else
						all.add(new Rectangle(x, y, 1, 1));
				}
			}
		}

		return all == null ? new Rectangle() : all;
	}

	/** Whether two frames are the same, pixel for pixel. */
	static boolean same(BufferedImage one, BufferedImage other)
	{
		return Arrays.equals(pixels(one), pixels(other));
	}

	private static int[] pixels(BufferedImage image)
	{
		return image.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
	}
}
