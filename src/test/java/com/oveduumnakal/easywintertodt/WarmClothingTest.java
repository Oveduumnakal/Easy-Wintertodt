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

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The warm item list. */
public class WarmClothingTest
{
	/** Items from every part of the wiki's list. */
	@Test
	public void warm()
	{
		assertTrue(WarmClothing.isWarm("Pyromancer hood"));
		assertTrue(WarmClothing.isWarm("santa HAT"));
		assertTrue(WarmClothing.isWarm("Slayer helmet (i)"));
		assertTrue(WarmClothing.isWarm("Snow goggles & hat"));
		assertTrue(WarmClothing.isWarm("Bruma torch"));
		assertTrue(WarmClothing.isWarm("Yak-hide armour"));
		assertTrue(WarmClothing.isWarm("Clue\u00a0hunter garb"));
		assertTrue(WarmClothing.isWarm("Colourful jumper"));
		assertTrue(WarmClothing.isWarm("Ugly halloween jumper (black)"));
		assertTrue(WarmClothing.isWarm("Dizana's max cape"));
		assertTrue(WarmClothing.isWarm("Infernal cape (l)"));
		assertTrue(WarmClothing.isWarm("Masori assembler max cape (l)"));
	}

	/** The two newest slayer helmets, plain and imbued. */
	@Test
	public void newerSlayerHelmets()
	{
		assertTrue(WarmClothing.isWarm("Oathplate slayer helmet"));
		assertTrue(WarmClothing.isWarm("Oathplate slayer helmet (i)"));
		assertTrue(WarmClothing.isWarm("Radiant slayer helmet"));
		assertTrue(WarmClothing.isWarm("Radiant slayer helmet (i)"));
	}

	/** The forms without charges are warm too; the ornamented tools are not said to be. */
	@Test
	public void unchargedForms()
	{
		assertTrue(WarmClothing.isWarm("Tome of Fire (empty)"));
		assertTrue(WarmClothing.isWarm("Infernal axe (uncharged)"));
		assertTrue(WarmClothing.isWarm("Infernal pickaxe (uncharged)"));
		assertTrue(WarmClothing.isWarm("Infernal harpoon (uncharged)"));
		assertFalse(WarmClothing.isWarm("Infernal axe (or)"));
		assertFalse(WarmClothing.isWarm("Infernal pickaxe (or)"));
		assertFalse(WarmClothing.isWarm("Infernal harpoon (or)"));
	}

	/** Look-alikes the wiki rules out, plain graceful, comments and nothing at all. */
	@Test
	public void notWarm()
	{
		assertFalse(WarmClothing.isWarm("Lumberjack top"));
		assertFalse(WarmClothing.isWarm("Ava's assembler (l)"));
		assertFalse(WarmClothing.isWarm("Bunny ears"));
		assertFalse(WarmClothing.isWarm("Graceful hood"));
		assertFalse(WarmClothing.isWarm("Tinderbox"));
		assertFalse(WarmClothing.isWarm("# Warm items, one name per line; case does not matter."));
		assertFalse(WarmClothing.isWarm(""));
		assertFalse(WarmClothing.isWarm(null));
	}
}
