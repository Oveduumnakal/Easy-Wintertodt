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

import static org.junit.Assert.assertEquals;

/** That a pyromancer's health holds between the few seconds in which the game tells it. */
public class PyromancerHealthTest
{
	private static final int ONE = 5289;
	private static final int OTHER = 5290;

	private final PyromancerHealth health = new PyromancerHealth();

	/** The numbers of a hit of 10 in the owner's recording: 9 of 30 parts were left. */
	@Test
	public void theLastHealthToldHolds()
	{
		assertEquals(1, health.share(ONE), 0);
		health.update(ONE, false, 9, 30);
		health.update(ONE, false, -1, -1);
		assertEquals(0.3, health.share(ONE), 1e-9);
		assertEquals(1, health.share(OTHER), 0);
		health.update(ONE, false, 30, 30);
		assertEquals(1, health.share(ONE), 0);
	}

	/** She gets up healed, whether the game tells her health at once or not. */
	@Test
	public void downIsEmptyAndGettingUpIsFull()
	{
		health.update(ONE, true, 9, 30);
		assertEquals(0, health.share(ONE), 0);
		health.update(ONE, false, 0, 30);
		assertEquals(1, health.share(ONE), 0);
	}

	@Test
	public void resetForgets()
	{
		health.update(ONE, false, 9, 30);
		health.reset();
		assertEquals(1, health.share(ONE), 0);
	}
}
