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
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The drawn card, checked pixel by pixel where it matters. */
public class PanelPainterTest
{
	private static final int PAD = 20;

	private final PanelPainter painter = FaceFixtures.painter(icons());

	private static Map<PanelIcon, BufferedImage> icons()
	{
		Map<PanelIcon, BufferedImage> icons = new EnumMap<>(PanelIcon.class);
		for (PanelIcon icon : PanelIcon.values())
		{
			BufferedImage image = new BufferedImage(36, 32, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			g.setColor(Color.MAGENTA);
			g.fillRect(8, 8, 20, 16);
			g.dispose();
			icons.put(icon, image);
		}

		return icons;
	}

	private BufferedImage draw(PanelModel model, double scale, long millis)
	{
		BufferedImage image = new BufferedImage((int) (PanelPainter.W * scale) + 2 * PAD,
			(int) (PanelPainter.H * scale) + 2 * PAD, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.translate(PAD, PAD);
		painter.paint(g, model, scale, millis, true);
		g.dispose();

		return image;
	}

	private static List<PanelModel> awkward()
	{
		String wide = "WWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWWW";
		PanelModel round = PanelModel.builder()
			.title(wide)
			.line(wide)
			.number(wide)
			.icon(PanelIcon.ROOT)
			.tone(Tone.DANGER)
			.solid(1)
			.faint(1)
			.warmth(100)
			.warmthMark(70)
			.energy(100)
			.flashing(true)
			.build();
		PanelModel unknown = round.toBuilder()
			.warmth(-1)
			.energy(-1)
			.solid(0)
			.faint(0)
			.build();
		PanelModel lobby = round.toBuilder()
			.lobby(true)
			.showHammer(true)
			.dosesWanted(28)
			.doses(27)
			.countdown(6_000_000)
			.warmItems(-1)
			.build();
		PanelModel result = lobby.toBuilder()
			.showHammer(false)
			.countdown(-1)
			.result(wide + ", " + wide)
			.build();

		return List.of(round, unknown, lobby, result);
	}

	@Test
	public void nothingIsDrawnOutsideTheCardAtAnyScale()
	{
		for (double scale : new double[] {0.75, 1, 2, 3})
		{
			for (PanelModel model : awkward())
			{
				BufferedImage image = draw(model, scale, 300);
				List<String> outside = new ArrayList<>();
				for (int y = 0; y < image.getHeight(); y++)
				{
					for (int x = 0; x < image.getWidth(); x++)
					{
						boolean margin = x < PAD - 1 || y < PAD - 1 || x > PAD + PanelPainter.W * scale + 1
							|| y > PAD + PanelPainter.H * scale + 1;
						if (margin && image.getRGB(x, y) != 0)
							outside.add(x + "," + y);
					}
				}

				assertTrue(scale + " " + outside, outside.isEmpty());
			}
		}
	}

	/** The low card and the bars above the player's head, with the widest texts and at low warmth. */
	@Test
	public void theBarsAndTheLowCardStayInside()
	{
		for (PanelModel model : awkward())
			for (boolean low : new boolean[] {false, true})
			{
				PanelModel shown = model.toBuilder()
					.warmthLow(low)
					.secondsLeft(599)
					.warmthGain(30)
					.build();
				BufferedImage bars = new BufferedImage(400, 200, BufferedImage.TYPE_INT_ARGB);
				Graphics2D g = bars.createGraphics();
				painter.paintBars(g, shown, 20, 20, 2);
				g.dispose();
				assertInside(bars, 20 + 2 * PanelPainter.BARS_W, 20 + 2 * PanelPainter.BARS_H);

				BufferedImage card = new BufferedImage(500, 200, BufferedImage.TYPE_INT_ARGB);
				g = card.createGraphics();
				g.translate(20, 20);
				painter.paint(g, shown, 2, 300, false);
				g.dispose();
				assertInside(card, 20 + 2 * PanelPainter.W, 20 + 2 * PanelPainter.SHORT_H);
			}
	}

	private static void assertInside(BufferedImage image, double right, double bottom)
	{
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
			{
				boolean outside = x < 19 || y < 19 || x > right + 1 || y > bottom + 1;
				assertTrue(x + "," + y, !outside || image.getRGB(x, y) == 0);
			}
	}

	@Test
	public void thePyromancersHealthStaysOnItsPlate()
	{
		for (double share : new double[] {0, 0.3, 1})
		{
			BufferedImage image = new BufferedImage(300, 100, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			painter.paintHealth(g, share, share < 0.5, 150, 80, 2, 0);
			g.dispose();
			for (int y = 0; y < image.getHeight(); y++)
				for (int x = 0; x < image.getWidth(); x++)
				{
					boolean outside = Math.abs(x + 0.5 - 150) > PanelPainter.HEALTH_W + 1 || y > 80
						|| y < 80 - 2 * (PanelPainter.HEALTH_H + PanelPainter.HEALTH_TAIL) - 1;
					assertTrue(share + " at " + x + "," + y, !outside || image.getRGB(x, y) == 0);
				}
		}
	}

	/** Old health is grey and as long as before, so it is not read as what she has now. */
	@Test
	public void oldHealthIsGrey()
	{
		for (double share : new double[] {0.5, 1})
		{
			BufferedImage now = health(share, false);
			BufferedImage old = health(share, true);
			int end = (int) (150 - PanelPainter.HEALTH_W + 2 * 6 + 2 * (PanelPainter.HEALTH_W - 12) * share);
			int row = (int) (80 - 2 * (PanelPainter.HEALTH_H / 2 + PanelPainter.HEALTH_TAIL));
			for (int x : new int[] {150 - (int) PanelPainter.HEALTH_W + 18, end - 6})
			{
				Color warm = new Color(now.getRGB(x, row), true);
				Color grey = new Color(old.getRGB(x, row), true);
				assertTrue("colour at " + x, warm.getRed() - warm.getBlue() > 80);
				assertTrue("grey at " + x, Math.abs(grey.getRed() - grey.getBlue()) < 30 && grey.getRed() > 120);
			}

			assertEquals(now.getRGB(end + 6, row), old.getRGB(end + 6, row));
		}
	}

	private BufferedImage health(double share, boolean old)
	{
		BufferedImage image = new BufferedImage(300, 100, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		painter.paintHealth(g, share, old, 150, 80, 2, 0);
		g.dispose();
		return image;
	}

	@Test
	public void longTextsStayOffTheRightEdge()
	{
		for (PanelModel model : awkward())
		{
			PanelModel long1 = model.toBuilder()
				.flashing(false)
				.build();
			PanelModel empty = long1.toBuilder()
				.title("")
				.line("")
				.number("")
				.result("")
				.build();
			BufferedImage with = draw(long1, 2, 0);
			BufferedImage without = draw(empty, 2, 0);
			for (int y = PAD; y < PAD + 48; y++)
				for (int x = PAD + 2 * 180; x < with.getWidth(); x++)
					assertEquals(without.getRGB(x, y), with.getRGB(x, y));
		}
	}

	@Test
	public void theGamesFontStaysOnTheCardToo()
	{
		painter.setTextStyle(TextStyle.GAME);
		nothingIsDrawnOutsideTheCardAtAnyScale();
		theBarsAndTheLowCardStayInside();
		longTextsStayOffTheRightEdge();
	}

	/** The smooth font's letters have soft edges in many shades; the game's have one colour only. */
	@Test
	public void theGamesFontHasNoSoftEdges()
	{
		PanelModel model = PanelModel.builder()
			.title("Chop and burn")
			.build();
		PanelModel empty = model.toBuilder()
			.title("")
			.build();
		for (double scale : new double[] {PanelPainter.GAME_FONT_FROM, PanelResize.DEFAULT_SCALE, 1.7, 2.3, 3})
		{
			painter.setTextStyle(TextStyle.SMOOTH);
			assertTrue(shades(draw(model, scale, 0), draw(empty, scale, 0)) > 20);
			painter.setTextStyle(TextStyle.GAME);
			assertEquals(1, shades(draw(model, scale, 0), draw(empty, scale, 0)));
		}
	}

	/** How many colours the title adds to a card. */
	private static int shades(BufferedImage with, BufferedImage without)
	{
		Set<Integer> shades = new HashSet<>();
		for (int y = 0; y < with.getHeight(); y++)
			for (int x = 0; x < with.getWidth(); x++)
				if (with.getRGB(x, y) != without.getRGB(x, y))
					shades.add(with.getRGB(x, y));

		return shades.size();
	}

	/** On a small panel the game's font would not fit, so the plugin's own is drawn. */
	@Test
	public void aSmallPanelKeepsTheSmoothFont()
	{
		PanelModel model = awkward().get(0);
		BufferedImage smooth = draw(model, 1, 0);
		painter.setTextStyle(TextStyle.GAME);
		BufferedImage small = draw(model, 1, 0);
		for (int y = 0; y < smooth.getHeight(); y++)
			for (int x = 0; x < smooth.getWidth(); x++)
				assertEquals(smooth.getRGB(x, y), small.getRGB(x, y));
	}

	@Test
	public void theEdgeFlashesAmberUnderTwiceASecond()
	{
		assertTrue(1000.0 / PanelPainter.FLASH_MILLIS < 2);
		assertEquals(0, PanelPainter.pulse(0), 1e-9);
		assertEquals(1, PanelPainter.pulse(PanelPainter.FLASH_MILLIS / 2), 1e-9);
		PanelModel model = PanelModel.builder()
			.flashing(true)
			.build();
		int dim = draw(model, 1, 0).getRGB(PAD + 95, PAD);
		int bright = draw(model, 1, PanelPainter.FLASH_MILLIS / 2).getRGB(PAD + 95, PAD);
		assertNotEquals(dim, bright);
		Color edge = new Color(bright, true);
		assertTrue(edge.getRed() > 200 && edge.getBlue() < 130);
	}

	/** The colour of the ring at a share of the way round, clockwise from the top. */
	private Color ringAt(PanelModel model, double share)
	{
		double angle = 2 * Math.PI * share;
		BufferedImage image = draw(model, 4, 0);

		return new Color(image.getRGB((int) Math.round(PAD + 4 * (25 + 18 * Math.sin(angle))),
			(int) Math.round(PAD + 4 * (25 - 18 * Math.cos(angle)))), true);
	}

	/** Bright up to the points scored, dimmer up to what the bag adds, and dim but green for the rest. */
	@Test
	public void theGreenRingFillsTowardsTheNextReward()
	{
		PanelModel m = PanelModel.builder()
			.tone(Tone.SECURED)
			.secured(true)
			.solid(0.4)
			.faint(0.7)
			.build();
		Color scored = ringAt(m, 0.2);
		Color bag = ringAt(m, 0.55);
		Color rest = ringAt(m, 0.85);
		for (Color color : new Color[] {scored, bag, rest})
			assertTrue("green " + color, color.getGreen() > color.getRed() + 15);

		assertTrue(scored + " " + bag, scored.getGreen() > bag.getGreen() + 40);
		assertTrue(bag + " " + rest, bag.getGreen() > rest.getGreen() + 25);

		Color danger = ringAt(m.toBuilder()
			.tone(Tone.DANGER)
			.build(), 0.85);
		assertFalse("red card " + danger, danger.getGreen() > danger.getRed());
	}

	@Test
	public void theIconIsDrawnInTheRing()
	{
		PanelModel model = PanelModel.builder()
			.icon(PanelIcon.ROOT)
			.build();
		assertEquals(Color.MAGENTA.getRGB(), draw(model, 2, 0).getRGB(PAD + 50, PAD + 50));
	}

	@Test
	public void theBundledFontsLoadAndAMissingOneFallsBack()
	{
		for (String weight : new String[] {"Regular", "Medium", "Bold"})
			assertTrue(PanelPainter.load("fonts/NotoSans-" + weight + ".ttf", Font.PLAIN)
				.getFamily()
				.startsWith("Noto Sans"));

		Font fallback = PanelPainter.load("fonts/none.ttf", Font.BOLD);
		assertEquals(Font.SANS_SERIF, fallback.getName());
		assertNull(PanelPainter.class.getResourceAsStream("fonts/none.ttf"));
		assertTrue(PanelPainter.class.getResource("fonts/OFL.txt") != null);
	}

	@Test
	public void clippingEndsInAnEllipsisThatFits()
	{
		Font font = PanelPainter.load("fonts/NotoSans-Regular.ttf", Font.PLAIN)
			.deriveFont(11f);
		assertEquals("Chop", PanelPainter.clip("Chop", font, 100));
		String cut = PanelPainter.clip("A very long hint that cannot fit", font, 60);
		assertTrue(cut.endsWith("\u2026"));
		assertTrue(PanelPainter.width(cut, font) <= 60);
		assertEquals("", PanelPainter.clip("Chop", font, 1));
	}

	@Test
	public void everyTitleAndTheWidestHintFitAtTheirSmallestSize()
	{
		Font title = PanelPainter.load("fonts/NotoSans-Medium.ttf", Font.PLAIN)
			.deriveFont(10f);
		for (String text : new String[] {"Wait for brazier", "Get a tinderbox", "Go to safe area", "Heal pyromancer",
			"Relight brazier", "Use lit brazier", "Chop and burn", "Can't read round"})
			assertTrue(text, PanelPainter.width(text, title) <= 125);

		Font line = PanelPainter.load("fonts/NotoSans-Regular.ttf", Font.PLAIN)
			.deriveFont(8.5f);
		Font number = PanelPainter.load("fonts/NotoSans-Bold.ttf", Font.BOLD)
			.deriveFont(12f);
		assertTrue(PanelPainter.width("500 out of reach", line) <= 125 - PanelPainter.width("25 left", number) - 6);
		assertTrue(PanelPainter.width("475 / 500, 25 short", line) <= 125 - PanelPainter.width("9 left", number) - 6);
		assertTrue(PanelPainter.width("1995 \u00b7 4 rewards +99%", line) <= 125);
	}

	/** The colour near the right end of a bar, which tells its level. */
	private Color barEnd(int warmth, int energy, boolean ofWarmth)
	{
		PanelModel model = PanelModel.builder()
			.warmth(warmth)
			.energy(energy)
			.build();
		int level = ofWarmth ? warmth : energy;
		int x = PAD + (int) (4 * (26 + 1.2 * level - 3));
		int y = PAD + (int) (4 * (ofWarmth ? 61.5 : 75.5));

		return new Color(draw(model, 4, 0).getRGB(x, y), true);
	}

	@Test
	public void warmthGoesFromYellowToRed()
	{
		Color full = barEnd(100, 50, true);
		Color half = barEnd(50, 50, true);
		Color low = barEnd(12, 50, true);
		assertTrue(full.getRed() > 240 && full.getGreen() > 180);
		assertTrue(half.getGreen() < full.getGreen() - 60 && half.getGreen() > low.getGreen() + 40);
		assertTrue(low.getRed() > 190 && low.getGreen() < 60);
	}

	/** The colour of the warmth bar at a level, with something hovered. */
	private int warmthBar(int warmth, int gain, int level)
	{
		PanelModel model = PanelModel.builder()
			.warmth(warmth)
			.warmthGain(gain)
			.build();
		int x = PAD + (int) (4 * (26 + 1.2 * level));
		return draw(model, 4, 0).getRGB(x, PAD + (int) (4 * 61.5));
	}

	@Test
	public void aHoveredPotionFillsTheBarAheadOnly()
	{
		assertEquals("what is there stays", warmthBar(40, 0, 20), warmthBar(40, 30, 20));
		assertNotEquals("the start of the gain", warmthBar(40, 0, 42), warmthBar(40, 30, 42));
		assertNotEquals("the end of the gain", warmthBar(40, 0, 68), warmthBar(40, 30, 68));
		assertEquals("past the gain", warmthBar(40, 0, 73), warmthBar(40, 30, 73));
		assertNotEquals("solid and gain differ", warmthBar(70, 0, 60), warmthBar(40, 30, 60));
	}

	@Test
	public void aHoveredPotionStopsAtAFullBar()
	{
		assertNotEquals(warmthBar(90, 0, 97), warmthBar(90, 70, 97));
		assertEquals("right of the bar", warmthBar(90, 0, 102), warmthBar(90, 70, 102));
		assertEquals("full already", warmthBar(100, 0, 97), warmthBar(100, 30, 97));
		assertEquals("unknown warmth", warmthBar(-1, 0, 20), warmthBar(-1, 30, 20));
	}

	@Test
	public void energyGoesFromIcyBlueToNavy()
	{
		Color full = barEnd(50, 100, false);
		Color low = barEnd(50, 12, false);
		assertTrue(full.getRed() > 150 && full.getGreen() > 200);
		assertTrue(low.getRed() < 70 && low.getGreen() < 100 && low.getBlue() > 150);
	}
}
