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

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Shows the health of the pyromancer nearest to the player on a small bar above her head during a round. The bar is
 * grey while that health is old. It moves aside like the floating cards do.
 */
@Singleton
final class PyromancerOverlay extends Overlay
{
	/** How high above the ground the bar floats. It is fixed, so the bar does not move with her animations. */
	private static final int HEIGHT = 200;

	/** The room in pixels left for the game's own health bar, which shows for a few seconds after a hit. */
	private static final int GAP = 24;

	/** The furthest the bar moves, in its own widths: it is small, so more of them than a card. */
	private static final double REACH = 2.5;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final ArenaTracker arena;
	private final PanelPainter painter;
	private final FloatOverlay cards;
	private final CardPlace place = new CardPlace(REACH);
	private final PyromancerHealth health = new PyromancerHealth();
	private NPC nearest;

	@Inject
	PyromancerOverlay(Client client, EasyWintertodtConfig config, ArenaTracker arena, PanelPainter painter,
			FloatOverlay cards)
	{
		this.client = client;
		this.config = config;
		this.arena = arena;
		this.painter = painter;
		this.cards = cards;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/**
	 * Reads everyone's health and picks the nearest. Call once a game tick, on the client thread. A tick on which the
	 * round cannot be read changes nobody's health and shows no bar.
	 *
	 * @param phase this tick's phase
	 */
	void update(RoundPhase phase)
	{
		List<NPC> seen = arena.pyromancers();
		Set<Integer> inView = new HashSet<>();
		for (NPC npc : seen)
			inView.add(npc.getIndex());

		health.watch(inView);
		if (phase == RoundPhase.WAITING)
			health.heal(inView);

		if (phase != RoundPhase.UNKNOWN)
		{
			for (NPC npc : seen)
				health.update(npc.getIndex(), npc.getId() == WintertodtIds.PYROMANCER_DOWN, npc.getHealthRatio(),
						npc.getHealthScale());
		}

		boolean playing = phase == RoundPhase.ACTIVE;

		NPC before = nearest;
		nearest = playing ? arena.nearestPyromancer() : null;
		if (nearest != before)
			place.reset();
	}

	/** Shows nothing and forgets everyone's health. */
	void clear()
	{
		nearest = null;
		health.reset();
	}

	/** The health shown, 0 to 1, or -1 when no bar is shown. */
	double shown()
	{
		return nearest == null || !config.showPyromancerHealth() ? -1 : health.share(nearest.getIndex());
	}

	/** Whether the bar shows old health, which is drawn grey. */
	boolean old()
	{
		return nearest != null && health.isOld(nearest.getIndex());
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		double share = shown();
		if (share < 0)
			return null;

		Point head = Perspective.localToCanvas(client, nearest.getLocalLocation(),
				client.getTopLevelWorldView().getPlane(), HEIGHT);
		if (head == null)
			return null;

		double scale = FloatOverlay.scale(client.getScale());
		double tip = head.getY() - GAP;
		double width = PanelPainter.HEALTH_W * scale;
		double tall = (PanelPainter.HEALTH_H + PanelPainter.HEALTH_TAIL) * scale;
		Rectangle2D bar = new Rectangle2D.Double(head.getX() - width / 2, tip - tall, width, tall);
		int left = client.getViewportXOffset();
		double aside = place.update(bar, cards.keptInSight(), left, left + client.getViewportWidth(),
				System.currentTimeMillis());
		painter.paintHealth(graphics, share, old(), head.getX(), tip, scale, aside);

		return null;
	}
}
