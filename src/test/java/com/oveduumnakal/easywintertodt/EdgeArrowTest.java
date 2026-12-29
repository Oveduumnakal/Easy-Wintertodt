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

import java.awt.Rectangle;
import java.awt.geom.Point2D;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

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
}
