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

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SpriteID;

/**
 * The game's numbers and texts for Wintertodt: the region, scene objects, people, items, chat messages and
 * animations. IDs are the {@code gameval} constants. Which animation and chat message the game uses for which action
 * is unconfirmed in game.
 */
final class WintertodtIds
{
	/** The map region of the Wintertodt prison. */
	static final int REGION = 6462;

	/** West of this a brazier stands in one of the two western corners; the middle of the snow storm. */
	static final int CENTRE_X = 1630;

	/** South of this a brazier stands in one of the two southern corners. */
	static final int CENTRE_Y = 4007;

	/** A brazier that is out. */
	static final int BRAZIER_UNLIT = ObjectID.WINT_BRAZIER;

	/** A broken brazier. */
	static final int BRAZIER_BROKEN = ObjectID.WINT_BRAZIER_BROKEN;

	/** A burning brazier. */
	static final int BRAZIER_LIT = ObjectID.WINT_BRAZIER_LIT;

	/** Bruma roots. */
	static final int ROOTS = ObjectID.WINT_ROOTS;

	/** The sprouting roots that give bruma herbs. */
	static final int HERB_ROOTS = ObjectID.WINT_HERB_ROOTS;

	/** The picture of a burning brazier on the game's display. */
	static final int SPRITE_LIT = SpriteID.WintIcons.FIREMAKING;

	/** The red hat on the game's display that marks a downed pyromancer; there is no picture for one who is up. */
	static final int SPRITE_PYROMANCER_DOWN = SpriteID.WintIcons.MAGIC_RED;

	/** The axe crate. */
	static final int CRATE_AXE = ObjectID.WINT_CHEST_AXE;

	/** The knife crate. */
	static final int CRATE_KNIFE = ObjectID.WINT_CHEST_KNIFE;

	/** The hammer crate. */
	static final int CRATE_HAMMER = ObjectID.WINT_CHEST_HAMMER;

	/** The tinderbox crate. */
	static final int CRATE_TINDERBOX = ObjectID.WINT_CHEST_TINDERBOX;

	/** The unfinished potion crate. */
	static final int CRATE_POTION = ObjectID.WINT_CHEST_VIAL;

	/** The Doors of Dinh. Unconfirmed in game: whether the door is this object in the scene. */
	static final int DOORS = ObjectID.WINT_DOOR;

	/** The reward cart in the camp, as the scene's object and at every fill level. */
	private static final Set<Integer> REWARD_CART = set(
			ObjectID.WINT_REWARD_PILE, ObjectID.WINT_REWARD_PILE_EMPTY, ObjectID.WINT_REWARD_PILE_1,
			ObjectID.WINT_REWARD_PILE_2, ObjectID.WINT_REWARD_PILE_3, ObjectID.WINT_REWARD_PILE_4,
			ObjectID.WINT_REWARD_PILE_FULL);

	/** A standing pyromancer. */
	static final int PYROMANCER = NpcID.WINT_WIZARD;

	/** A downed pyromancer. */
	static final int PYROMANCER_DOWN = NpcID.WINT_WIZARD_DOWN;

	/** A bruma root in the bag. */
	static final int ROOT = ItemID.WINT_BRUMA_ROOT;

	/** Bruma kindling. */
	static final int KINDLING = ItemID.WINT_BRUMA_KINDLING;

	/** An unfinished rejuvenation potion. */
	static final int UNFINISHED_POTION = ItemID.WINT_VIAL;

	/** A bruma herb. */
	static final int HERB = ItemID.WINT_HERB;

	/** Chat message start for fletching one root. */
	static final String CHAT_FLETCH = "You carefully fletch the root";

	/** Chat message start for damage from the cold. */
	static final String CHAT_COLD = "The cold of";

	/** Chat message start for damage from snowfall. */
	static final String CHAT_SNOWFALL = "The freezing cold attack";

	/** Chat message start for damage from a breaking brazier. */
	static final String CHAT_SHRAPNEL = "The brazier is broken and shrapnel";

	/** Chat message start for running out of roots. */
	static final String CHAT_NO_ROOTS = "You have run out of bruma roots";

	/** Chat message start for a full bag. */
	static final String CHAT_BAG_FULL = "Your inventory is too full";

	/** Chat message start for a brazier going out. */
	static final String CHAT_BRAZIER_OUT = "The brazier has gone out";

	/** Chat message start for repairing a brazier. */
	static final String CHAT_FIXED = "You fix the brazier";

	/** Chat message start for lighting a brazier. */
	static final String CHAT_LIT = "You light the brazier";

	private static final Set<Integer> AXES = set(
			ItemID.BRONZE_AXE, ItemID.IRON_AXE, ItemID.STEEL_AXE, ItemID.BLACK_AXE, ItemID.MITHRIL_AXE,
			ItemID.ADAMANT_AXE, ItemID.RUNE_AXE, ItemID.DRAGON_AXE, ItemID.INFERNAL_AXE, ItemID.INFERNAL_AXE_EMPTY,
			ItemID._3A_AXE, ItemID.TRAIL_GILDED_AXE, ItemID.CRYSTAL_AXE, ItemID.CRYSTAL_AXE_INACTIVE,
			ItemID.TRAILBLAZER_AXE, ItemID.TRAILBLAZER_AXE_EMPTY, ItemID.TRAILBLAZER_AXE_NO_INFERNAL,
			ItemID.TRAILBLAZER_RELOADED_AXE, ItemID.TRAILBLAZER_RELOADED_AXE_EMPTY,
			ItemID.TRAILBLAZER_RELOADED_AXE_NO_INFERNAL, ItemID.BRONZE_AXE_2H, ItemID.IRON_AXE_2H,
			ItemID.STEEL_AXE_2H, ItemID.BLACK_AXE_2H, ItemID.MITHRIL_AXE_2H, ItemID.ADAMANT_AXE_2H,
			ItemID.RUNE_AXE_2H, ItemID.DRAGON_AXE_2H, ItemID.CRYSTAL_AXE_2H, ItemID.CRYSTAL_AXE_2H_INACTIVE,
			ItemID._3A_AXE_2H, ItemID.LEAGUE_TRAILBLAZER_AXE);

	/** The Fremennik graceful pieces, which are warm but share their names with plain graceful, which is not. */
	private static final Set<Integer> WARM_GRACEFUL = set(
			ItemID.GRACEFUL_HOOD_FREMENNIK, ItemID.GRACEFUL_HOOD_FREMENNIK_WORN,
			ItemID.GRACEFUL_CAPE_FREMENNIK, ItemID.GRACEFUL_CAPE_FREMENNIK_WORN,
			ItemID.GRACEFUL_TOP_FREMENNIK, ItemID.GRACEFUL_TOP_FREMENNIK_WORN,
			ItemID.GRACEFUL_LEGS_FREMENNIK, ItemID.GRACEFUL_LEGS_FREMENNIK_WORN,
			ItemID.GRACEFUL_GLOVES_FREMENNIK, ItemID.GRACEFUL_GLOVES_FREMENNIK_WORN,
			ItemID.GRACEFUL_BOOTS_FREMENNIK, ItemID.GRACEFUL_BOOTS_FREMENNIK_WORN);

	private static final Set<Integer> HAMMERS = set(
			ItemID.HAMMER, ItemID.IMCANDO_HAMMER, ItemID.IMCANDO_HAMMER_OFFHAND);

	private static final Set<Integer> TINDERBOXES = set(
			ItemID.TINDERBOX, ItemID.WINT_TORCH, ItemID.WINT_TORCH_OFFHAND);

	private static final Set<Integer> CHOPPING = set(
			AnimationID.HUMAN_WOODCUTTING_LEAGUE_AXE, AnimationID.HUMAN_WOODCUTTING_DEMONIC_PACT,
			AnimationID.HUMAN_WOODCUTTING_BRONZE_AXE, AnimationID.HUMAN_WOODCUTTING_IRON_AXE,
			AnimationID.HUMAN_WOODCUTTING_STEEL_AXE, AnimationID.HUMAN_WOODCUTTING_BLACK_AXE,
			AnimationID.HUMAN_WOODCUTTING_MITHRIL_AXE, AnimationID.HUMAN_WOODCUTTING_ADAMANT_AXE,
			AnimationID.HUMAN_WOODCUTTING_RUNE_AXE, AnimationID.HUMAN_WOODCUTTING_GILDED_AXE,
			AnimationID.HUMAN_WOODCUTTING_DRAGON_AXE, AnimationID.HUMAN_WOODCUTTING_INFERNAL_AXE,
			AnimationID.HUMAN_WOODCUTTING_3A_AXE, AnimationID.HUMAN_WOODCUTTING_CRYSTAL_AXE,
			AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_AXE, AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_AXE_NO_INFERNAL,
			AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_RELOADED_AXE,
			AnimationID.HUMAN_WOODCUTTING_TRAILBLAZER_RELOADED_AXE_NO_INFERNAL, AnimationID.HUMAN_OPENHEAVYCHEST,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_BRONZE, AnimationID.FORESTRY_2H_AXE_CHOPPING_IRON,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_STEEL, AnimationID.FORESTRY_2H_AXE_CHOPPING_BLACK,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_MITHRIL, AnimationID.FORESTRY_2H_AXE_CHOPPING_ADAMANT,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_RUNE, AnimationID.FORESTRY_2H_AXE_CHOPPING_DRAGON,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_CRYSTAL, AnimationID.FORESTRY_2H_AXE_CHOPPING_CRYSTAL_INACTIVE,
			AnimationID.FORESTRY_2H_AXE_CHOPPING_3A);

	private WintertodtIds()
	{
	}

	/**
	 * How many doses an item holds.
	 *
	 * @param itemId the item
	 * @return 1 to 4 for a rejuvenation potion, else 0
	 */
	static int doses(int itemId)
	{
		switch (itemId)
		{
			case ItemID.WINT_POTION4:
				return 4;
			case ItemID.WINT_POTION3:
				return 3;
			case ItemID.WINT_POTION2:
				return 2;
			case ItemID.WINT_POTION1:
				return 1;
			default:
				return 0;
		}
	}

	/**
	 * Whether an item is cooked hunter meat, which heals twice.
	 *
	 * @param itemId the item
	 * @return true for the nine cooked hunter meats
	 */
	static boolean isHunterMeat(int itemId)
	{
		switch (itemId)
		{
			case ItemID.WILDKEBBIT_COOKED:
			case ItemID.BARBKEBBIT_COOKED:
			case ItemID.DASHINGKEBBIT_COOKED:
			case ItemID.FENNECFOX_COOKED:
			case ItemID.ANTELOPESUN_COOKED:
			case ItemID.ANTELOPEMOON_COOKED:
			case ItemID.LARUPIA_COOKED:
			case ItemID.GRAAHK_COOKED:
			case ItemID.KYATT_COOKED:
				return true;
			default:
				return false;
		}
	}

	/**
	 * Whether an item is a warm piece of graceful, which its name alone cannot tell.
	 *
	 * @param itemId the item
	 * @return true for a Fremennik graceful piece
	 */
	static boolean isWarmGraceful(int itemId)
	{
		return WARM_GRACEFUL.contains(itemId);
	}

	/**
	 * Whether an object is the reward cart.
	 *
	 * @param objectId the object
	 * @return true for the cart at any fill level
	 */
	static boolean isRewardCart(int objectId)
	{
		return REWARD_CART.contains(objectId);
	}

	/**
	 * Whether an item chops roots. The blessed axe does not: it only chops undead trees.
	 *
	 * @param itemId the item
	 * @return true for a woodcutting axe
	 */
	static boolean isAxe(int itemId)
	{
		return AXES.contains(itemId);
	}

	/**
	 * Whether an item repairs braziers.
	 *
	 * @param itemId the item
	 * @return true for a hammer or an Imcando hammer
	 */
	static boolean isHammer(int itemId)
	{
		return HAMMERS.contains(itemId);
	}

	/**
	 * Whether an item lights braziers.
	 *
	 * @param itemId the item
	 * @return true for a tinderbox or a bruma torch
	 */
	static boolean isTinderbox(int itemId)
	{
		return TINDERBOXES.contains(itemId);
	}

	/**
	 * Whether an item fletches roots when it is in the bag.
	 *
	 * @param itemId the item
	 * @return true for a knife or a fletching knife
	 */
	static boolean isKnife(int itemId)
	{
		return itemId == ItemID.KNIFE || itemId == ItemID.FLETCHING_KNIFE;
	}

	/**
	 * Whether an item speeds up fletching.
	 *
	 * @param itemId the item
	 * @return true for a fletching knife
	 */
	static boolean isFletchingKnife(int itemId)
	{
		return itemId == ItemID.FLETCHING_KNIFE;
	}

	/**
	 * Whether an object is one of the three brazier states.
	 *
	 * @param objectId the object
	 * @return true for a brazier
	 */
	static boolean isBrazier(int objectId)
	{
		return objectId == BRAZIER_LIT || objectId == BRAZIER_UNLIT || objectId == BRAZIER_BROKEN;
	}

	/**
	 * The state a brazier object shows.
	 *
	 * @param objectId the object
	 * @return the state, {@link BrazierState#UNKNOWN} for anything else
	 */
	static BrazierState brazierState(int objectId)
	{
		if (objectId == BRAZIER_LIT)
			return BrazierState.LIT;

		if (objectId == BRAZIER_UNLIT)
			return BrazierState.UNLIT;

		if (objectId == BRAZIER_BROKEN)
			return BrazierState.BROKEN;

		return BrazierState.UNKNOWN;
	}

	/**
	 * Whether an object is one of the five supply crates.
	 *
	 * @param objectId the object
	 * @return true for a crate
	 */
	static boolean isCrate(int objectId)
	{
		return objectId == CRATE_AXE || objectId == CRATE_KNIFE || objectId == CRATE_HAMMER
				|| objectId == CRATE_TINDERBOX || objectId == CRATE_POTION;
	}

	/**
	 * Whether an NPC is a pyromancer, standing or down.
	 *
	 * @param npcId the NPC
	 * @return true for a pyromancer
	 */
	static boolean isPyromancer(int npcId)
	{
		return npcId == PYROMANCER || npcId == PYROMANCER_DOWN;
	}

	/**
	 * What an animation of the local player says they are doing. Mixing has no animation here; it is seen in the bag.
	 *
	 * @param animation the animation
	 * @return the activity, or {@code null} when the animation says nothing
	 */
	static Activity activityOf(int animation)
	{
		if (CHOPPING.contains(animation))
			return Activity.CHOPPING;

		switch (animation)
		{
			case AnimationID.HUMAN_FLETCHING:
				return Activity.FLETCHING;
			case AnimationID.HUMAN_PICKUPTABLE:
				return Activity.FEEDING;
			case AnimationID.HUMAN_CREATEFIRE:
			case AnimationID.WINT_LIGHT_BRAZIER_BRUMA:
				return Activity.LIGHTING;
			case AnimationID.HUMAN_POH_BUILD:
			case AnimationID.HUMAN_POH_BUILD_IMCANDO_HAMMER:
				return Activity.REPAIRING;
			default:
				return null;
		}
	}

	private static Set<Integer> set(Integer... ids)
	{
		return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(ids)));
	}
}
