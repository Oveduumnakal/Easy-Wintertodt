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

import com.google.inject.Guice;
import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.gameval.ItemID;
import net.runelite.client.plugins.itemstats.ItemStatChanges;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Which items count as food that restores warmth, with RuneLite's real healing data. */
public class WarmFoodTest
{
	private String name = "Food";
	private String action = "Eat";

	private final WarmFood food = new WarmFood(client(), Guice.createInjector()
			.getInstance(ItemStatChanges.class));

	private Client client()
	{
		ItemComposition item = (ItemComposition) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] {ItemComposition.class}, (proxy, method, args) ->
				{
					if (method.getName()
							.equals("getName"))
						return name;

					return new String[] {null, action, null, null, "Drop"};
				});
		return (Client) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Client.class},
				(proxy, method, args) ->
				{
					if (method.getName()
							.equals("getItemDefinition"))
						return item;

					if (method.getReturnType() == boolean.class)
						return false;

					return method.getReturnType() == int.class ? 50 : null;
				});
	}

	@Test
	public void foodThatHealsEnough()
	{
		assertTrue(food.isWarming(ItemID.SHARK));
		assertTrue(food.isWarming(ItemID.CAKE));
		assertEquals(2, food.count(new int[] {ItemID.SHARK, -1, ItemID.KNIFE, ItemID.SHARK}));
	}

	@Test
	public void foodThatHealsTooLittle()
	{
		assertFalse(food.isWarming(ItemID.SHRIMP));
		assertFalse(food.isWarming(ItemID.CABBAGE));
	}

	@Test
	public void otherThings()
	{
		assertFalse(food.isWarming(-1));
		name = "Triangle sandwich";
		assertFalse(food.isWarming(ItemID.TRIANGLE_SANDWICH));
		name = "Potion";
		action = "Drink";
		assertFalse(food.isWarming(ItemID.SHARK));
	}
}
