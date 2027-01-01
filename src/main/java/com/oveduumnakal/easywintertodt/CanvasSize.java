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

import net.runelite.api.Client;

/**
 * How much larger than usual the cards are by default, so they take up the same part of a large canvas as of a 1080p
 * one. The canvas is what the game draws on: Stretched Mode and the screen's own scaling make it smaller than the
 * screen, and enlarge the cards themselves.
 */
final class CanvasSize
{
	/** The canvas height up to which the cards keep their usual size. */
	private static final double USUAL_HEIGHT = 1080;

	/** The same for the width, so the cards stay small on a high and narrow canvas. */
	private static final double USUAL_WIDTH = 1440;

	/** The most the cards grow. */
	private static final double LARGEST = 2;

	private CanvasSize()
	{
	}

	/** How many times their usual size the cards are on the game's canvas now, 1 to {@link #LARGEST}. */
	static double factor(Client client)
	{
		return factor(client.getCanvasWidth(), client.getCanvasHeight());
	}

	/** How many times their usual size the cards are on a canvas of this size, 1 to {@link #LARGEST}. */
	static double factor(int width, int height)
	{
		return Math.max(1, Math.min(LARGEST, Math.min(width / USUAL_WIDTH, height / USUAL_HEIGHT)));
	}
}
