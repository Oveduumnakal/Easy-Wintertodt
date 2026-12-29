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

import java.lang.reflect.Proxy;
import java.util.Map;

import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Who is drawn while other players are hidden. */
public class PlayerHiderTest
{
	private final Player me = stub(Player.class, Map.of());
	private final Player other = stub(Player.class, Map.of());
	private final NPC myPet = npc(true);
	private final NPC otherPet = npc(true);
	private final NPC pyromancer = npc(false);
	private final PlayerHider hider = new PlayerHider(
			stub(Client.class, Map.of("getLocalPlayer", me, "getFollower", myPet)), null);

	/** An object that answers the named methods and is equal only to itself. */
	private static <T> T stub(Class<T> type, Map<String, Object> answers)
	{
		return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
				(proxy, method, args) -> answers.get(method.getName())));
	}

	private static NPC npc(boolean follower)
	{
		NPCComposition composition = stub(NPCComposition.class, Map.of("isFollower", follower));
		return stub(NPC.class, Map.of("getComposition", composition));
	}

	@Test
	public void othersAndTheirPetsAreHidden()
	{
		hider.setHiding(true);
		assertFalse(hider.addEntity(other, false));
		assertFalse(hider.addEntity(otherPet, false));
		assertTrue(hider.addEntity(me, false));
		assertTrue(hider.addEntity(myPet, false));
		assertTrue(hider.addEntity(pyromancer, false));
	}

	@Test
	public void everyoneIsDrawnWhenOff()
	{
		assertTrue(hider.addEntity(other, false));
		assertTrue(hider.addEntity(otherPet, false));
	}
}
