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

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.api.gameval.NpcID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;

/**
 * Keeps the braziers, roots, crates, doors and people of the arena from their spawn and despawn events, knows which
 * brazier is the player's, and says which object or person each {@link Target} is. Wintertodt is not instanced, so
 * spots are compared as plain world points of the top-level world view; an instanced copy of the area would need them
 * mapped first. All work after {@link #startUp} happens on the client thread.
 */
@Singleton
final class ArenaTracker
{
	/** A pyromancer this close to a brazier belongs to it. */
	static final int HEAL_RANGE = 8;

	private final Client client;
	private final ClientThread clientThread;

	/** Braziers by spot, so a late despawn of the old object never removes the new one. */
	private final Map<WorldPoint, GameObject> braziers = new HashMap<>();

	private final Set<GameObject> roots = new LinkedHashSet<>();
	private final Set<GameObject> herbRoots = new LinkedHashSet<>();
	private final Set<GameObject> crates = new LinkedHashSet<>();
	private final Set<TileObject> doors = new LinkedHashSet<>();
	private final Set<GameObject> carts = new LinkedHashSet<>();

	/** The pyromancers and Brew'ma. */
	private final Set<NPC> people = new LinkedHashSet<>();

	private final BrazierChoice choice = new BrazierChoice();
	private final Map<Target, TileObject> objects = new EnumMap<>(Target.class);
	private WorldPoint player;
	private NPC downedPyromancer;
	private boolean seenMyPyromancer;
	private NPC brewma;
	private boolean sentToLitBrazier;

	@Inject
	ArenaTracker(Client client, ClientThread clientThread)
	{
		this.client = client;
		this.clientThread = clientThread;
	}

	/** Reads the scene once, for a plugin switched on while the arena is already loaded. */
	void startUp()
	{
		clientThread.invokeLater(this::scan);
	}

	/** Forgets everything. Call after the event bus has let go of this tracker. */
	void shutDown()
	{
		clientThread.invokeLater(this::reset);
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (add(event.getGameObject()))
			refresh();
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		GameObject object = event.getGameObject();
		boolean removed = braziers.remove(object.getWorldLocation(), object);
		removed |= roots.remove(object);
		removed |= herbRoots.remove(object);
		removed |= crates.remove(object);
		removed |= doors.remove(object);
		removed |= carts.remove(object);
		if (removed)
			refresh();
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event)
	{
		if (event.getWallObject().getId() == WintertodtIds.DOORS && doors.add(event.getWallObject()))
			refresh();
	}

	@Subscribe
	public void onWallObjectDespawned(WallObjectDespawned event)
	{
		if (doors.remove(event.getWallObject()))
			refresh();
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		if (add(event.getNpc()))
			refresh();
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (people.remove(event.getNpc()))
			refresh();
	}

	@Subscribe
	public void onNpcChanged(NpcChanged event)
	{
		NPC npc = event.getNpc();
		if (!add(npc))
			people.remove(npc);

		refresh();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOADING)
			clearScene();
		else if (state == GameState.HOPPING || state == GameState.LOGIN_SCREEN)
			reset();
	}

	/**
	 * Takes in one tick.
	 *
	 * @param at         where the player stands
	 * @param activity   what the player is doing
	 * @param roundStart whether a round started on this tick with the player here; joining a running round is
	 *                   not a start, so the choice follows the player until they use a brazier
	 * @param waiting    whether this is the wait between rounds
	 */
	void update(WorldPoint at, Activity activity, boolean roundStart, boolean waiting)
	{
		player = at;
		choice.update(at, braziers.keySet(), activity, roundStart, waiting);
		if (sentToLitBrazier)
			takeLitBrazierBeside();

		refresh();
	}

	/**
	 * Sets whether the player is being sent to a lit brazier, which becomes theirs as soon as they stand beside it.
	 *
	 * @param sent true while the card says to use a lit brazier
	 */
	void setSentToLitBrazier(boolean sent)
	{
		sentToLitBrazier = sent;
	}

	/**
	 * The object a target stands for.
	 *
	 * @param target the target
	 * @return the object, or {@code null} when there is none or the target is not an object
	 */
	TileObject object(Target target)
	{
		return objects.get(target);
	}

	/** The roots nearest to the player, which are the ones they are chopping while they chop; may be {@code null}. */
	TileObject nearestRoots()
	{
		return nearest(roots, player);
	}

	/** The reward cart in the camp, or {@code null} when it is not in the scene. */
	TileObject rewardCart()
	{
		return carts.isEmpty() ? null : carts.iterator().next();
	}

	/**
	 * The person a target stands for: the downed pyromancer, or Brew'ma for {@link Target#BAG_MIX}.
	 *
	 * @param target the target
	 * @return the NPC, or {@code null}
	 */
	NPC npc(Target target)
	{
		if (target == Target.PYROMANCER)
			return downedPyromancer;

		return target == Target.BAG_MIX ? brewma : null;
	}

	/** The pyromancers in view, standing or down. */
	List<NPC> pyromancers()
	{
		List<NPC> found = new ArrayList<>();
		for (NPC npc : people)
		{
			if (WintertodtIds.isPyromancer(npc.getId()))
				found.add(npc);
		}

		return found;
	}

	/** The pyromancer nearest to the player, or {@code null} with none in view. */
	NPC nearestPyromancer()
	{
		if (player == null)
			return null;

		return pyromancers()
				.stream()
				.min(Comparator.comparingInt(npc -> player.distanceTo2D(npc.getWorldLocation())))
				.orElse(null);
	}

	/** Where the player's brazier is, or {@code null} while none is chosen. */
	WorldPoint myBrazierPoint()
	{
		return choice.point();
	}

	/** The state of the player's brazier. */
	BrazierState myBrazierState()
	{
		GameObject mine = mine();
		return mine == null ? BrazierState.UNKNOWN : WintertodtIds.brazierState(mine.getId());
	}

	/** Whether the pyromancer of the player's brazier is in view; the game sends none from far off. */
	boolean isMyPyromancerSeen()
	{
		return seenMyPyromancer;
	}

	/** Whether the pyromancer of the player's brazier is in view and down. */
	boolean isMyPyromancerDown()
	{
		return downedPyromancer != null;
	}

	/** How many braziers are burning. */
	int litBraziers()
	{
		int lit = 0;
		for (GameObject brazier : braziers.values())
		{
			if (brazier.getId() == WintertodtIds.BRAZIER_LIT)
				lit++;
		}

		return lit;
	}

	/** Tiles from the player to the edge of their brazier; -1 when there is no brazier. */
	int brazierDistance()
	{
		WorldPoint point = choice.point();
		if (point == null || player == null)
			return -1;

		GameObject mine = mine();
		int half = mine == null ? 0 : (mine.sizeX() - 1) / 2;
		return Math.max(0, player.distanceTo2D(point) - half);
	}

	/** Tiles from the player to the roots and from there to their brazier; -1 when either is missing. */
	int loadDistance()
	{
		WorldPoint point = choice.point();
		TileObject load = objects.get(Target.ROOTS);
		if (point == null || player == null || load == null)
			return -1;

		WorldPoint spot = load.getWorldLocation();
		return player.distanceTo2D(spot) + spot.distanceTo2D(point);
	}

	/** Whether the player's brazier is the nearest one and the player is not in the safe area. */
	boolean isInCorner()
	{
		WorldPoint point = choice.point();
		return point != null && point.equals(BrazierChoice.nearest(player, braziers.keySet())) && !isInSafeArea();
	}

	/**
	 * Whether the player is in the safe area: a crate or the doors are nearer than any brazier or bruma root.
	 * Unconfirmed in game.
	 */
	boolean isInSafeArea()
	{
		if (player == null)
			return false;

		List<TileObject> safe = new ArrayList<>(crates);
		safe.addAll(doors);
		List<TileObject> exposed = new ArrayList<TileObject>(braziers.values());
		exposed.addAll(roots);
		int toSafety = distanceToNearest(player, safe);
		int toDanger = distanceToNearest(player, exposed);
		return toSafety != Integer.MAX_VALUE && toDanger != Integer.MAX_VALUE && toSafety < toDanger;
	}

	/** The scene tiles each brazier covers. */
	List<Rectangle> brazierTiles()
	{
		List<Rectangle> tiles = new ArrayList<>();
		for (GameObject brazier : braziers.values())
			tiles.add(tiles(brazier));

		return tiles;
	}

	/**
	 * The scene tiles an object covers.
	 *
	 * @param object the object
	 * @return its tiles
	 */
	static Rectangle tiles(GameObject object)
	{
		Point min = object.getSceneMinLocation();
		Point max = object.getSceneMaxLocation();
		return new Rectangle(min.getX(), min.getY(), max.getX() - min.getX() + 1, max.getY() - min.getY() + 1);
	}

	/** Forgets the player's brazier and position, for when the player leaves the area. */
	void resetRound()
	{
		choice.reset();
		player = null;
		sentToLitBrazier = false;
		refresh();
	}

	private void reset()
	{
		people.clear();
		resetRound();
		clearScene();
	}

	private void clearScene()
	{
		braziers.clear();
		roots.clear();
		herbRoots.clear();
		crates.clear();
		doors.clear();
		carts.clear();
		refresh();
	}

	private void scan()
	{
		WorldView view = client.getTopLevelWorldView();
		if (client.getGameState() != GameState.LOGGED_IN || view == null)
			return;

		Scene scene = view.getScene();
		for (Tile[][] plane : scene.getTiles())
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
					scanTile(tile);
			}
		}

		for (NPC npc : view.npcs())
			add(npc);

		refresh();
	}

	private void scanTile(Tile tile)
	{
		if (tile == null)
			return;

		for (GameObject object : tile.getGameObjects())
		{
			if (object != null)
				add(object);
		}

		if (tile.getWallObject() != null && tile.getWallObject().getId() == WintertodtIds.DOORS)
			doors.add(tile.getWallObject());
	}

	private boolean add(GameObject object)
	{
		int id = object.getId();
		if (WintertodtIds.isBrazier(id))
		{
			braziers.put(object.getWorldLocation(), object);
			return true;
		}

		if (id == WintertodtIds.ROOTS)
			return roots.add(object);

		if (id == WintertodtIds.HERB_ROOTS)
			return herbRoots.add(object);

		if (id == WintertodtIds.DOORS)
			return doors.add(object);

		if (WintertodtIds.isRewardCart(id))
			return carts.add(object);

		return WintertodtIds.isCrate(id) && crates.add(object);
	}

	/** Keeps a pyromancer or Brew'ma; false for anyone else. */
	private boolean add(NPC npc)
	{
		if (!WintertodtIds.isPyromancer(npc.getId()) && npc.getId() != NpcID.WINT_BREWMA)
			return false;

		people.add(npc);
		return true;
	}

	private void takeLitBrazierBeside()
	{
		for (Map.Entry<WorldPoint, GameObject> brazier : braziers.entrySet())
		{
			GameObject object = brazier.getValue();
			int beside = (object.sizeX() - 1) / 2 + 1;
			if (object.getId() == WintertodtIds.BRAZIER_LIT && player != null
					&& player.distanceTo2D(brazier.getKey()) <= beside)
				choice.choose(brazier.getKey());
		}
	}

	private GameObject mine()
	{
		return choice.point() == null ? null : braziers.get(choice.point());
	}

	/** Works out every target once, so the overlays only have to look them up. */
	private void refresh()
	{
		objects.clear();
		downedPyromancer = null;
		seenMyPyromancer = false;
		brewma = null;
		WorldPoint point = choice.point();
		WorldPoint from = point == null ? player : point;
		put(Target.MY_BRAZIER, mine());
		put(Target.LIT_BRAZIER, nearestWithId(braziers.values(), WintertodtIds.BRAZIER_LIT, player));
		put(Target.ROOTS, nearestWithId(roots, WintertodtIds.ROOTS, from));
		put(Target.CRATE_AXE, nearestWithId(crates, WintertodtIds.CRATE_AXE, player));
		put(Target.CRATE_KNIFE, nearestWithId(crates, WintertodtIds.CRATE_KNIFE, player));
		put(Target.CRATE_HAMMER, nearestWithId(crates, WintertodtIds.CRATE_HAMMER, player));
		put(Target.CRATE_TINDERBOX, nearestWithId(crates, WintertodtIds.CRATE_TINDERBOX, player));
		put(Target.CRATE_POTION, nearestWithId(crates, WintertodtIds.CRATE_POTION, player));
		TileObject potions = objects.get(Target.CRATE_POTION);
		put(Target.HERB_ROOTS, nearestWithId(herbRoots, WintertodtIds.HERB_ROOTS,
				potions == null ? player : potions.getWorldLocation()));

		for (NPC npc : people)
		{
			if (npc.getId() == NpcID.WINT_BREWMA)
			{
				brewma = npc;
			}
			else if (point != null && WintertodtIds.isPyromancer(npc.getId())
					&& npc.getWorldLocation().distanceTo2D(point) <= HEAL_RANGE)
			{
				seenMyPyromancer = true;
				if (npc.getId() == WintertodtIds.PYROMANCER_DOWN)
					downedPyromancer = npc;
			}
		}
	}

	private void put(Target target, TileObject object)
	{
		if (object != null)
			objects.put(target, object);
	}

	private static TileObject nearestWithId(Collection<? extends TileObject> candidates, int id, WorldPoint from)
	{
		List<TileObject> matching = new ArrayList<>();
		for (TileObject candidate : candidates)
		{
			if (candidate.getId() == id)
				matching.add(candidate);
		}

		return nearest(matching, from);
	}

	private static TileObject nearest(Collection<? extends TileObject> candidates, WorldPoint from)
	{
		if (from == null)
			return null;

		TileObject best = null;
		int distance = Integer.MAX_VALUE;
		for (TileObject candidate : candidates)
		{
			int away = from.distanceTo2D(candidate.getWorldLocation());
			if (away < distance)
			{
				best = candidate;
				distance = away;
			}
		}

		return best;
	}

	private static int distanceToNearest(WorldPoint from, Collection<TileObject> candidates)
	{
		TileObject nearest = nearest(candidates, from);
		return nearest == null ? Integer.MAX_VALUE : from.distanceTo2D(nearest.getWorldLocation());
	}
}
