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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Shape;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.TileObject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;

/**
 * Outlines the objects and people in {@link HighlightState}, each along its own shape: a glowing outline for the next
 * click, with a light fill on crates, and a thin white one for second cues.
 */
@Singleton
final class ArenaOverlay extends Overlay
{
	private static final int FEATHER = 2;
	private static final double FILL_SHARE = 0.2;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final ArenaTracker arena;
	private final HighlightState highlights;
	private final ModelOutlineRenderer renderer;
	private final Fade fade = new Fade();

	@Inject
	ArenaOverlay(Client client, EasyWintertodtConfig config, ArenaTracker arena, HighlightState highlights,
			ModelOutlineRenderer renderer)
	{
		this.client = client;
		this.config = config;
		this.arena = arena;
		this.highlights = highlights;
		this.renderer = renderer;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		long now = System.currentTimeMillis();
		double shown = fade.update(!highlights.isBusy(), now);
		double glow = HighlightStyle.glow(now, config.glowSpeed(), highlights.isUrgent());
		for (Target target : highlights.targets())
		{
			double strength = HighlightState.isFading(target) ? shown * glow : glow;
			next(graphics, target, HighlightStyle.scale(highlights.color(target), strength));
		}

		for (Target target : highlights.outlines())
		{
			Color second = highlights.outlineColor(target, config.highlightColor());
			outline(arena.npc(target), second, config.outlineWidth(), 0);
			outline(arena.object(target), second, config.outlineWidth(), 0);
		}

		return null;
	}

	/** One next click: an outline, and on a crate a light fill. */
	private void next(Graphics2D graphics, Target target, Color color)
	{
		int width = config.outlineWidth();
		outline(arena.npc(target), color, width, FEATHER);
		TileObject object = arena.object(target);
		outline(object, color, width, FEATHER);
		if (HighlightState.isCrate(target))
			fill(graphics, object, HighlightStyle.scale(color, FILL_SHARE));
	}

	private void outline(TileObject object, Color color, int width, int feather)
	{
		if (!isOnScreenPlane(object) || color.getAlpha() == 0)
			return;

		renderer.drawOutline(object, width + HighlightStyle.RIM, HighlightStyle.rim(color), FEATHER);
		renderer.drawOutline(object, width, color, feather);
	}

	private void outline(NPC npc, Color color, int width, int feather)
	{
		if (npc == null || color.getAlpha() == 0
				|| npc.getWorldLocation().getPlane() != client.getTopLevelWorldView().getPlane())
			return;

		renderer.drawOutline(npc, width + HighlightStyle.RIM, HighlightStyle.rim(color), FEATHER);
		renderer.drawOutline(npc, width, color, feather);
	}

	private void fill(Graphics2D graphics, TileObject object, Color color)
	{
		if (!isOnScreenPlane(object) || color.getAlpha() == 0)
			return;

		Shape shape = object.getClickbox();
		if (shape == null)
			return;

		graphics.setColor(color);
		graphics.fill(shape);
	}

	private boolean isOnScreenPlane(TileObject object)
	{
		return object != null && object.getPlane() == client.getTopLevelWorldView().getPlane();
	}
}
