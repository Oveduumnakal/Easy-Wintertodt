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

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

import net.runelite.api.gameval.ItemID;
import net.runelite.client.game.ItemManager;

/** An item picture on one of the cards. */
enum PanelIcon
{
	/** No picture. */
	NONE(-1),

	/** A bruma root. */
	ROOT(ItemID.WINT_BRUMA_ROOT),

	/** Bruma kindling. */
	KINDLING(ItemID.WINT_BRUMA_KINDLING),

	/** A rejuvenation potion. */
	POTION(ItemID.WINT_POTION4),

	/** Food. */
	FOOD(ItemID.SHARK),

	/** A knife. */
	KNIFE(ItemID.KNIFE),

	/** An axe. */
	AXE(ItemID.BRONZE_AXE),

	/** A hammer. */
	HAMMER(ItemID.HAMMER),

	/** A tinderbox. */
	TINDERBOX(ItemID.TINDERBOX),

	/** A supply crate, for the rewards owed. */
	REWARD(ItemID.WINT_REWARD_BOX);

	private final int itemId;

	PanelIcon(int itemId)
	{
		this.itemId = itemId;
	}

	/** Every picture there is. They fill in by themselves once the game has loaded them. */
	static Map<PanelIcon, BufferedImage> pictures(ItemManager itemManager)
	{
		Map<PanelIcon, BufferedImage> pictures = new EnumMap<>(PanelIcon.class);
		for (PanelIcon icon : values())
		{
			if (icon.itemId >= 0)
				pictures.put(icon, itemManager.getImage(icon.itemId));
		}

		return pictures;
	}
}
