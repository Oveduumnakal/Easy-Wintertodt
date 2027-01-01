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
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

import static com.oveduumnakal.easywintertodt.DrawnArena.bounds;
import static com.oveduumnakal.easywintertodt.DrawnArena.painted;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Where the arrow to something out of view points. */
public class EdgeArrowTest
{
	private static final Rectangle VIEW = new Rectangle(4, 4, 800, 600);

	private static void check(double degrees, double east, double north, int yaw)
	{
		assertEquals(degrees, Math.toDegrees(EdgeArrow.angle(east, north, yaw)), 0.01);
	}

	/** Looking north, north is up. The camera's turn grows as it looks from north to west. */
	@Test
	public void followsTheCamera()
	{
		check(-90, 0, 10, 0);
		check(0, 10, 0, 0);
		check(90, 0, -10, 0);
		check(-90, -10, 0, 4096);
		check(0, 0, 10, 4096);
	}

	@Test
	public void staysInsideTheView()
	{
		assertEquals(new Point2D.Double(758, 304), EdgeArrow.edge(VIEW, 0));
		Point2D up = EdgeArrow.edge(VIEW, -Math.PI / 2);
		assertEquals(404, up.getX(), 0.01);
		assertEquals(50, up.getY(), 0.01);
	}

	/** The chat box, minimap and inventory of a resizable window 800 by 600, classic and modern. */
	private static final List<Rectangle> CLASSIC = Arrays.asList(new Rectangle(0, 435, 519, 142),
			new Rectangle(0, 577, 519, 23), new Rectangle(589, 0, 211, 207), new Rectangle(559, 265, 241, 335));
	private static final List<Rectangle> MODERN = Arrays.asList(new Rectangle(0, 435, 519, 142),
			new Rectangle(0, 577, 519, 23), new Rectangle(589, 0, 211, 207), new Rectangle(596, 253, 204, 275),
			new Rectangle(569, 564, 231, 36), new Rectangle(371, 564, 231, 36));

	private static int covered(BufferedImage image, List<Rectangle> interfaces)
	{
		int pixels = 0;
		for (Rectangle area : interfaces)
		{
			Rectangle on = area.intersection(new Rectangle(image.getWidth(), image.getHeight()));
			for (int x = on.x; x < on.x + on.width; x++)
				for (int y = on.y; y < on.y + on.height; y++)
					if (image.getRGB(x, y) >>> 24 != 0)
						pixels++;
		}

		return pixels;
	}

	@Test
	public void noDirectionIsUnderAnInterface()
	{
		Rectangle window = new Rectangle(0, 0, 800, 600);
		for (List<Rectangle> layout : Arrays.asList(CLASSIC, MODERN))
		{
			for (int degrees = 0; degrees < 360; degrees += 3)
			{
				double turn = Math.toRadians(degrees);
				BufferedImage image = new BufferedImage(800, 600, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = image.createGraphics();
				EdgeArrow.draw(g, EdgeArrow.clear(window, turn, layout), turn, Color.ORANGE);
				g.dispose();
				assertEquals("degrees " + degrees, 0, covered(image, layout));
				assertTrue("degrees " + degrees, painted(image) > 100);
			}
		}
	}

	@Test
	public void staysAtTheEdgeWhereNothingIsInTheWay()
	{
		Rectangle window = new Rectangle(0, 0, 800, 600);
		for (double turn : new double[] {Math.PI, -Math.PI / 2})
			assertEquals(EdgeArrow.edge(window, turn), EdgeArrow.clear(window, turn, CLASSIC));

		assertEquals(EdgeArrow.edge(window, 0), EdgeArrow.clear(window, 0, Collections.emptyList()));
	}

	/** A round in which the arrow points at the roots, which are off the screen to the east. */
	private static DrawnArena arrowShown()
	{
		DrawnArena game = new DrawnArena();
		game.object(WintertodtIds.ROOTS, DrawnArena.ROOTS);
		game.tools(0, 0);
		game.round(80, 200);
		game.ticks(2);
		int x = DrawnArena.local(DrawnArena.START)
				.getX();
		when(game.client.getCameraX()).thenReturn(x - 6000);

		return game;
	}

	private static Widget widget(Rectangle area)
	{
		Widget widget = mock(Widget.class);
		when(widget.getBounds()).thenReturn(area);

		return widget;
	}

	@Test
	public void keepsClearOfTheInventoryInResizableModeOnly()
	{
		DrawnArena game = arrowShown();
		BufferedImage free = game.draw(EdgeArrow.class);
		Rectangle first = bounds(free);
		Rectangle panel = new Rectangle(first.x - 20, first.y - 60, 800 - first.x + 20, 140);
		Map<Integer, Widget> shown = new HashMap<>();
		shown.put(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER, widget(panel));
		doAnswer(call -> shown.get(call.<Integer>getArgument(0))).when(game.client)
				.getWidget(anyInt());
		assertEquals("fixed mode stays as it was", first, bounds(game.draw(EdgeArrow.class)));

		doReturn(true).when(game.client)
				.isResized();
		BufferedImage moved = game.draw(EdgeArrow.class);
		assertTrue(painted(moved) > 100);
		assertEquals(0, covered(moved, Collections.singletonList(panel)));

		Widget closed = shown.get(InterfaceID.ToplevelPreEoc.SIDE_CONTAINER);
		when(closed.isHidden()).thenReturn(true);
		assertEquals("a closed panel is not in the way", first, bounds(game.draw(EdgeArrow.class)));
		shown.clear();
		assertEquals("nor is a missing one", first, bounds(game.draw(EdgeArrow.class)));
	}

	/** The open classic inventory is wider than the part that holds the items. */
	@Test
	public void theWholeClassicPanelCounts()
	{
		DrawnArena game = arrowShown();
		Rectangle first = bounds(game.draw(EdgeArrow.class));
		Rectangle frame = new Rectangle(first.x - 20, first.y - 100, 800 - first.x + 20, 200);
		Map<Integer, Widget> shown = new HashMap<>();
		shown.put(InterfaceID.ToplevelOsrsStretch.SIDE_MENU, widget(frame));
		shown.put(InterfaceID.ToplevelOsrsStretch.SIDE_CONTAINER, widget(new Rectangle(790, 0, 10, 10)));
		doAnswer(call -> shown.get(call.<Integer>getArgument(0))).when(game.client)
				.getWidget(anyInt());
		doReturn(true).when(game.client)
				.isResized();
		assertEquals(0, covered(game.draw(EdgeArrow.class), Collections.singletonList(frame)));

		when(shown.get(InterfaceID.ToplevelOsrsStretch.SIDE_CONTAINER)
				.isHidden()).thenReturn(true);
		assertEquals("closed, only its rows of tabs count", first, bounds(game.draw(EdgeArrow.class)));
	}
}
