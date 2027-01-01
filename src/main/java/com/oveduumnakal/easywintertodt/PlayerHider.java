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

import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;
import net.runelite.api.Renderable;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;

/**
 * Stops every player but the local one, and every pet but the local player's, from being drawn while told to. Only
 * drawing changes: no menu entry is touched, and pyromancers and Brew'ma are neither players nor pets.
 * It can also hide the game's own bars over the pyromancers, who are healed in plain sight when a round ends.
 */
@Singleton
final class PlayerHider implements RenderCallback
{
	private final Client client;
	private final RenderCallbackManager manager;

	/** Set from the client thread and from plugin start and stop. */
	private volatile boolean hiding;

	private volatile boolean hidingBars;

	private volatile boolean keepingFriends;

	@Inject
	PlayerHider(Client client, RenderCallbackManager manager)
	{
		this.client = client;
		this.manager = manager;
	}

	/** Starts being asked about what to draw; hides nothing until {@link #setHiding}. */
	void startUp()
	{
		hiding = false;
		hidingBars = false;
		manager.register(this);
	}

	/** Draws everyone again. */
	void shutDown()
	{
		hiding = false;
		hidingBars = false;
		manager.unregister(this);
	}

	/**
	 * Turns hiding on or off.
	 *
	 * @param hide true only while the setting is on and the player is in the area
	 */
	void setHiding(boolean hide)
	{
		hiding = hide;
	}

	/**
	 * Sets whether friends, friends chat members, clan members and their pets stay drawn while others are hidden.
	 *
	 * @param keep the setting
	 */
	void setKeepingFriends(boolean keep)
	{
		keepingFriends = keep;
	}

	/**
	 * Turns hiding the game's health bars, hits and words over the pyromancers on or off.
	 *
	 * @param hide true only between rounds
	 */
	void setHidingBars(boolean hide)
	{
		hidingBars = hide;
	}

	@Override
	public boolean addEntity(Renderable renderable, boolean drawingUi)
	{
		if (hidingBars && drawingUi && renderable instanceof NPC
				&& WintertodtIds.isPyromancer(((NPC) renderable).getId()))
			return false;

		if (!hiding)
			return true;

		if (renderable instanceof Player)
			return renderable == client.getLocalPlayer() || isKept((Player) renderable);

		return !(renderable instanceof NPC) || !isPet((NPC) renderable) || renderable == client.getFollower()
				|| isKeptPet((NPC) renderable);
	}

	private boolean isKept(Player player)
	{
		return keepingFriends && (player.isFriend() || player.isFriendsChatMember() || player.isClanMember());
	}

	/** Unconfirmed in game: a pet is taken to belong to the player it faces, whom it follows. */
	private boolean isKeptPet(NPC pet)
	{
		if (!keepingFriends)
			return false;

		Actor owner = pet.getInteracting();
		return owner instanceof Player && isKept((Player) owner);
	}

	private static boolean isPet(NPC npc)
	{
		NPCComposition composition = npc.getComposition();
		return composition != null && composition.isFollower();
	}
}
