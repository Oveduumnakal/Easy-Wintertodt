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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * A small arrow at the edge of the game view, pointing at the nearest next click while none of them is in view. In
 * resizable mode the game view runs under the chat box, inventory and minimap, so the arrow comes in far enough to
 * stay clear of them. It stays below the interfaces, so it never covers their text.
 */
@Singleton
final class EdgeArrow extends Overlay
{
	/** How far from the edge of the view the arrow is. */
	private static final int INSET = 46;

	/** How far the arrow reaches from the spot it is drawn at, its rim included. */
	private static final int RADIUS = 22;

	/**
	 * What can lie over the game view in the two resizable layouts. A part that is closed or belongs to the other
	 * layout is skipped. The chat box is its text and its row of buttons, as the text can be closed.
	 */
	private static final int[] INTERFACES = {
		InterfaceID.Chatbox.CHATAREA,
		InterfaceID.Chatbox.CONTROLS,
		InterfaceID.ToplevelOsrsStretch.MAP_CONTAINER,
		InterfaceID.ToplevelOsrsStretch.SIDE_TOP,
		InterfaceID.ToplevelOsrsStretch.SIDE_BOTTOM,
		InterfaceID.ToplevelPreEoc.MAP_CONTAINER,
		InterfaceID.ToplevelPreEoc.SIDE_CONTAINER,
		InterfaceID.ToplevelPreEoc.SIDE_STATIC_LAYER,
		InterfaceID.ToplevelPreEoc.SIDE_MOVABLE_LAYER,
	};

	private final Client client;
	private final EasyWintertodtConfig config;
	private final ArenaTracker arena;
	private final HighlightState highlights;
	private final Fade fade = new Fade();

	@Inject
	EdgeArrow(Client client, EasyWintertodtConfig config, ArenaTracker arena, HighlightState highlights)
	{
		this.client = client;
		this.config = config;
		this.arena = arena;
		this.highlights = highlights;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Player player = client.getLocalPlayer();
		if (player == null)
			return null;

		Rectangle view = new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(),
				client.getViewportWidth(), client.getViewportHeight());
		LocalPoint from = player.getLocalLocation();
		LocalPoint nearest = null;
		Target wanted = null;
		for (Target target : highlights.targets())
		{
			LocalPoint spot = spot(target);
			if (spot == null)
				continue;

			Point seen = Perspective.localToCanvas(client, spot, client.getTopLevelWorldView().getPlane());
			if (seen != null && view.contains(seen.getX(), seen.getY()))
				return null;

			if (nearest == null || from.distanceTo(spot) < from.distanceTo(nearest))
			{
				nearest = spot;
				wanted = target;
			}
		}

		double shown = fade.update(nearest != null && !highlights.isBusy(), System.currentTimeMillis());
		if (nearest == null || shown == 0)
			return null;

		double turn = angle(nearest.getX() - from.getX(), nearest.getY() - from.getY(), client.getCameraYaw());
		double glow = HighlightStyle.glow(System.currentTimeMillis(), config.glowSpeed(), highlights.isUrgent());
		draw(graphics, clear(view, turn, covered()), turn,
				HighlightStyle.scale(highlights.color(wanted), shown * glow));

		return null;
	}

	/** Where interfaces lie over the game view; nowhere in fixed mode, where they are beside it. */
	private List<Rectangle> covered()
	{
		List<Rectangle> covered = new ArrayList<>();
		if (!client.isResized())
			return covered;

		for (int id : INTERFACES)
		{
			Widget widget = shown(id);
			if (widget != null)
				covered.add(widget.getBounds());
		}

		if (shown(InterfaceID.ToplevelOsrsStretch.SIDE_CONTAINER) != null)
		{
			Widget frame = shown(InterfaceID.ToplevelOsrsStretch.SIDE_MENU);
			if (frame != null)
				covered.add(frame.getBounds());
		}

		return covered;
	}

	private Widget shown(int id)
	{
		Widget widget = client.getWidget(id);
		return widget == null || widget.isHidden() ? null : widget;
	}

	private LocalPoint spot(Target target)
	{
		NPC npc = arena.npc(target);
		if (npc != null)
			return npc.getLocalLocation();

		TileObject object = arena.object(target);
		return object == null ? null : object.getLocalLocation();
	}

	/**
	 * Which way something lies on the screen.
	 *
	 * @param east  how far east of the player it is
	 * @param north how far north of the player it is
	 * @param yaw   the camera's turn, in the units of {@link Perspective#UNIT14}; 0 looks north
	 * @return the angle in radians from the right of the screen, growing downwards
	 */
	static double angle(double east, double north, int yaw)
	{
		double turn = yaw * Perspective.UNIT14;
		double right = east * Math.cos(turn) + north * Math.sin(turn);
		double ahead = north * Math.cos(turn) - east * Math.sin(turn);

		return Math.atan2(-ahead, right);
	}

	/**
	 * Where the arrow goes: from the middle of the view in a direction, to just inside its edge.
	 *
	 * @param view the game view
	 * @param turn the direction, from {@link #angle}
	 * @return the spot
	 */
	static Point2D edge(Rectangle view, double turn)
	{
		double halfWidth = Math.max(1, view.width / 2.0 - INSET);
		double halfHeight = Math.max(1, view.height / 2.0 - INSET);
		double across = Math.cos(turn);
		double down = Math.sin(turn);
		double reach = Math.min(halfWidth / Math.max(1e-9, Math.abs(across)),
				halfHeight / Math.max(1e-9, Math.abs(down)));

		return new Point2D.Double(view.getCenterX() + across * reach, view.getCenterY() + down * reach);
	}

	/**
	 * The spot nearest the edge, on the way from it to the middle of the view, where the arrow is under no interface.
	 *
	 * @param view    the game view
	 * @param turn    the direction, from {@link #angle}
	 * @param covered where interfaces lie over the view
	 * @return the spot, or the one at the edge when there is no such spot
	 */
	static Point2D clear(Rectangle view, double turn, List<Rectangle> covered)
	{
		Point2D edge = edge(view, turn);
		double across = view.getCenterX() - edge.getX();
		double down = view.getCenterY() - edge.getY();
		double length = Math.hypot(across, down);
		for (int in = 0; in <= length; in += 2)
		{
			double share = in / length;
			Point2D at = new Point2D.Double(edge.getX() + across * share, edge.getY() + down * share);
			if (isClear(at, covered))
				return at;
		}

		return edge;
	}

	private static boolean isClear(Point2D at, List<Rectangle> covered)
	{
		for (Rectangle area : covered)
			if (area.intersects(at.getX() - RADIUS, at.getY() - RADIUS, 2 * RADIUS, 2 * RADIUS))
				return false;

		return true;
	}

	static void draw(Graphics2D graphics, Point2D at, double turn, Color color)
	{
		Path2D arrow = new Path2D.Double();
		arrow.moveTo(18, 0);
		arrow.lineTo(-10, -14);
		arrow.lineTo(-4, 0);
		arrow.lineTo(-10, 14);
		arrow.closePath();

		Graphics2D g = (Graphics2D) graphics.create();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.translate(at.getX(), at.getY());
		g.rotate(turn);
		g.setColor(HighlightStyle.rim(color));
		g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(arrow);
		g.setColor(color);
		g.fill(arrow);
		g.dispose();
	}
}
