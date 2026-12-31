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

import lombok.extern.slf4j.Slf4j;

import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.eventbus.Subscribe;

/**
 * Feeds the game's chat messages, animations and movement to an {@link ActivityModel}. In the area it also writes the
 * game's messages to the debug log, next to the lines of {@link RoundLog}. Client thread only.
 */
@Slf4j
@Singleton
final class ActivityTracker
{
	private final Client client;
	private final ActivityModel model = new ActivityModel();
	private WorldPoint last;

	@Inject
	ActivityTracker(Client client)
	{
		this.client = client;
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
			return;

		String message = GameText.plain(event.getMessage());
		if (last != null)
			log.debug("RoundLog tick={} message={}", client.getTickCount(), message);

		model.message(message);
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		Player player = client.getLocalPlayer();
		if (player != null && event.getActor() == player)
			model.animation(WintertodtIds.activityOf(player.getAnimation()));
	}

	/**
	 * Settles one game tick.
	 *
	 * @param player the local player
	 * @param at     where the player stands
	 * @param bag    what the player holds now
	 * @return what the player is doing
	 */
	Activity tick(Player player, WorldPoint at, BagCount bag)
	{
		boolean moved = last != null && !last.equals(at);
		last = at;
		model.tick(WintertodtIds.activityOf(player.getAnimation()), moved, bag.getRoots(), bag.getKindling(),
				bag.getFreeSlots(), bag.getUnfinishedPotions(), bag.getDoses());
		return model.activity();
	}

	/** How long an action that ran out on the last tick had shown no sign; 0 when none did. */
	int lapsedTicks()
	{
		return model.lapsedTicks();
	}

	/** Whether an action was cut short on the last tick. */
	boolean isInterrupted()
	{
		return model.isInterrupted();
	}

	/** Forgets everything. */
	void reset()
	{
		model.reset();
		last = null;
	}
}
