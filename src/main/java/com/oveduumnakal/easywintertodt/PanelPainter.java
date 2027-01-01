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

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws the card with plain Java2D, so it can be drawn without a client. Everything is laid out at {@link #W} by
 * {@link #H} and scaled as a whole. Texts that are too long are first set smaller and then cut off with an ellipsis,
 * so nothing leaves the card. It decides nothing: it shows the model it is given.
 */
@Singleton
final class PanelPainter
{
	/** The card's width at scale 1. */
	static final int W = 190;

	/** The card's height at scale 1. */
	static final int H = 87;

	/** The card's height at scale 1 without its bars. */
	static final int SHORT_H = 50;

	/** One flash of the edge, the Tithe Farm "Fast" pulse: under two a second. */
	static final long FLASH_MILLIS = 600;

	private static final Logger log = LoggerFactory.getLogger(PanelPainter.class);

	private static final Color CARD = new Color(17, 20, 26, 214);
	private static final Color EDGE = new Color(255, 255, 255, 28);
	private static final Color TEXT = new Color(244, 246, 248);
	private static final Color SUB = new Color(168, 176, 186);
	private static final Color FAINT = new Color(255, 255, 255, 38);
	private static final Color AMBER = new Color(255, 176, 64);
	private static final Color GREEN = new Color(82, 214, 138);
	private static final Color BLUE = new Color(96, 170, 255);
	private static final Color ICE = new Color(176, 226, 250);

	/** The warmth bar from empty to full. */
	private static final Color[] WARMTH = {new Color(196, 24, 32), new Color(240, 62, 44), new Color(255, 132, 36),
		new Color(255, 206, 64)};

	/** The energy bar from empty to full. Its navy is light enough to stand out from the card. */
	private static final Color[] ENERGY = {new Color(38, 62, 168), new Color(58, 116, 224),
		new Color(104, 178, 246), ICE};

	/** Where on its way from empty to full a bar's left end is, next to its right end. */
	private static final double DEEPER = 0.6;

	private static final Color MARK_GAP = new Color(17, 20, 26);
	private static final Color BADGE = new Color(17, 20, 26, 235);

	/** Text is measured at scale 1 whatever the card's scale, so a resize never changes what fits. */
	private static final FontRenderContext MEASURE = new FontRenderContext(null, true, true);

	/** The right edge of the card's content. */
	private static final double RIGHT = 178;

	/** Where the title and the points start, right of the ring. */
	private static final double TEXT_LEFT = 53;

	/** The width of the rewards box at scale 1. It is as high as the card. */
	static final int REWARDS_W = 62;

	/** The gap between the card and the rewards box at scale 1. */
	static final int REWARDS_GAP = 5;

	/** The height of a floating card without its tail. */
	static final double FLOAT_H = 50;

	/** The length of a floating card's tail. */
	static final double FLOAT_TAIL = 9;

	/** The most room a floating card gives its texts. */
	private static final double FLOAT_ROOM = 92;

	/** The width of the plate with a pyromancer's health at scale 1. */
	static final double HEALTH_W = 72;

	/** The height of the plate with a pyromancer's health at scale 1, without its tail. */
	static final double HEALTH_H = 12;

	/** The length of that plate's tail. */
	static final double HEALTH_TAIL = 5;

	/** A pyromancer's health that may no longer be true: no warmth colour, and light enough to read on its plate. */
	private static final Color OLD_HEALTH = new Color(150, 158, 170);

	/** The width of a bar on the plate above the player's head. */
	private static final double OVERHEAD_BAR_W = 70;

	/** The room right of a bar for its number. */
	private static final double VALUE_W = 32;

	/** How far the bars are moved to the left on the plate above the player's head. */
	private static final double OVERHEAD_LEFT = 6;

	/** The width of the plate with the bars above the player's head at scale 1. */
	static final double BARS_W = 130;

	/** The height of the plate with the bars above the player's head at scale 1. */
	static final double BARS_H = 33;

	/** The width of a bar. */
	private static final double BAR_W = 120;

	/** The left end of the card's bars. */
	private static final double BAR_X = 26;

	/** How solid the part of the warmth bar is that a hovered potion or food would fill. */
	private static final int GAIN_ALPHA = 130;

	/** The part of the energy bar's place that the time left takes. */
	private static final double TIME_W = 32;

	/** The least room between the energy bar and a time too wide for its usual place. */
	private static final double TIME_GAP = 3;

	/** The width of a card's edge while warmth is low. */
	private static final double DANGER_EDGE = 2.6;

	/** The width of the red potion shown when none is carried. */
	private static final double NO_POTION_W = 20;

	/** The width in pixels below which no smaller pictures are made. */
	private static final int SMALLEST_ICON = 18;

	/** The width of an icon at scale 1, whatever the size of its picture. */
	private static final double ICON_W = 36;

	/** The panel's smallest scale with room for the game's font, which cannot shrink. Below it the own font is used. */
	static final double GAME_FONT_FROM = 1.15;

	/** The same for the plate with the bars above the player's head. */
	static final double GAME_FONT_BARS_FROM = 1;

	/** How much more room a floating card gives the game's font, so it fits a small card too. */
	private static final double GAME_FONT_ROOM = 1.3;

	/** How much lower the game's font stands next to a bar or on a badge, as its letters are higher. */
	private static final double GAME_FONT_DROP = 0.7;

	/** The size of the panel's title, which is bold in the game's font: that one has no weight in between. */
	private static final float TITLE = 13f;

	/** The most sizes kept of one of the game's fonts, as there is one for every zoom. */
	private static final int KEPT_SIZES = 64;

	/** The milliseconds a full countdown bar stands for, the game's wait between rounds. */
	private static final double COUNTDOWN_FULL = 60_000;

	private final Map<Font, Map<Float, Font>> sizes = new HashMap<>();
	private final Map<Font, Map<Float, Font>> gameSizes = new HashMap<>();
	private final Map<PanelIcon, List<BufferedImage>> icons = new EnumMap<>(PanelIcon.class);
	private Font regular;
	private Font medium;
	private Font bold;
	private Color danger = HighlightState.DANGER;
	private TextStyle style = TextStyle.SMOOTH;

	/** The scale of the card being drawn while it is in the game's font, 0 while it is in the plugin's own. */
	private double gameScale;

	@Inject
	PanelPainter()
	{
	}

	/**
	 * Loads the fonts. Call before anything is drawn and away from the game's thread, as it reads files; later calls
	 * only take the pictures.
	 *
	 * @param pictures the item pictures
	 */
	void prepare(Map<PanelIcon, BufferedImage> pictures)
	{
		icons.clear();
		pictures.forEach((icon, picture) -> icons.put(icon, halves(picture)));
		if (regular != null)
			return;

		regular = load("fonts/NotoSans-Regular.ttf", Font.PLAIN);
		medium = load("fonts/NotoSans-Medium.ttf", Font.PLAIN);
		bold = load("fonts/NotoSans-Bold.ttf", Font.BOLD);
	}

	/**
	 * A picture and smaller ones, each half as wide as the one before. Drawn from the nearest larger one it stays
	 * smooth, where shrinking the full picture at once would leave it ragged.
	 */
	static List<BufferedImage> halves(BufferedImage picture)
	{
		List<BufferedImage> all = new ArrayList<>();
		all.add(picture);
		BufferedImage last = picture;
		while (last.getWidth() >= 2 * SMALLEST_ICON)
		{
			BufferedImage half = new BufferedImage(last.getWidth() / 2, last.getHeight() / 2,
				BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = half.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(last, 0, 0, half.getWidth(), half.getHeight(), null);
			g.dispose();
			all.add(half);
			last = half;
		}

		return all;
	}

	/** Sets the colour of low warmth and of a missing potion. */
	void setDanger(Color color)
	{
		danger = color;
	}

	/** Sets the font of every card. */
	void setTextStyle(TextStyle wanted)
	{
		style = wanted;
	}

	/**
	 * Chooses the font for a card. Call before any of its texts is measured or drawn.
	 *
	 * @param scale the card's size
	 * @param from the smallest size at which it has room for the game's font
	 */
	private void letter(double scale, double from)
	{
		gameScale = style == TextStyle.GAME && scale >= from ? scale : 0;
	}

	/** How far down a text beside a bar or on a badge is moved. */
	private double drop()
	{
		return gameScale > 0 ? GAME_FONT_DROP : 0;
	}

	/** The most room a floating card gives its texts. */
	private double floatRoom()
	{
		return gameScale > 0 ? FLOAT_ROOM * GAME_FONT_ROOM : FLOAT_ROOM;
	}

	/** Where a card's edge goes: on a whole pixel in the game's font, so its lines do not shift against each other. */
	private double edgeAt(double at)
	{
		return gameScale > 0 ? Math.rint(at) : at;
	}

	/**
	 * Draws the card with its top left corner at the origin.
	 *
	 * @param graphics the graphics to draw on; left as it was
	 * @param m what to show
	 * @param scale the size, where 1 is {@link #W} by {@link #H}
	 * @param millis the time in milliseconds, for the flashing edge
	 * @param bars whether the warmth and time bars are on it; without them it is {@link #SHORT_H} high
	 */
	void paint(Graphics2D graphics, PanelModel m, double scale, long millis, boolean bars)
	{
		letter(scale, GAME_FONT_FROM);
		Graphics2D g = (Graphics2D) graphics.create();
		g.scale(scale, scale);
		smooth(g);

		card(g, m, bars ? H : SHORT_H, millis);
		if (m.isLobby())
			lobby(g, m);
		else
			round(g, m, millis);

		if (bars)
		{
			g.setColor(EDGE);
			g.fill(new Rectangle2D.Double(12, 50.5, 166, 1));
			rows(g, m, 61.5, BAR_W);
		}

		g.dispose();
	}

	/**
	 * Draws the warmth and time bars on a plate of their own, for above the player's head.
	 *
	 * @param graphics the graphics to draw on; left as it was
	 * @param m what to show
	 * @param x the plate's left edge
	 * @param y the plate's top edge
	 * @param scale the size
	 */
	void paintBars(Graphics2D graphics, PanelModel m, double x, double y, double scale)
	{
		letter(scale, GAME_FONT_BARS_FROM);
		Graphics2D g = (Graphics2D) graphics.create();
		g.translate(edgeAt(x), edgeAt(y));
		g.scale(scale, scale);
		smooth(g);
		Tone tone = m.isWarmthLow() ? Tone.DANGER : Tone.NEUTRAL;
		double inset = m.isWarmthLow() ? DANGER_EDGE / 2 : 0.5;
		Shape plate = new RoundRectangle2D.Double(0, 0, BARS_W, BARS_H, 14, 14);
		g.setColor(CARD);
		g.fill(plate);
		edge(g, plate, new RoundRectangle2D.Double(inset, inset, BARS_W - 2 * inset, BARS_H - 2 * inset, 14 - inset,
			14 - inset), tone);
		g.translate(-OVERHEAD_LEFT, 0);
		rows(g, m, 9.5, OVERHEAD_BAR_W);
		g.dispose();
	}

	/** The warmth bar and, 14 below it, the time bar: the energy in a round and the countdown between rounds. */
	private void rows(Graphics2D g, PanelModel m, double y, double width)
	{
		warmthRow(g, m, y, width);
		if (m.isLobby())
			countdownRow(g, m, y + 14, width);
		else
			energyRow(g, m, y + 14, width);
	}

	/**
	 * Draws the box with the rewards owed, which stands next to the card between rounds.
	 *
	 * @param graphics the graphics to draw on; left as it was
	 * @param owed the rewards owed
	 * @param earned the rewards the last round paid; 0 to leave them out
	 * @param x the box's left edge, next to the card's at 0
	 * @param y the box's top edge, next to the card's at 0
	 * @param scale the card's size
	 * @param height the card's height at scale 1, which the box shares; a low one has no room for the title
	 */
	void paintRewards(Graphics2D graphics, int owed, int earned, double x, double y, double scale, int height)
	{
		letter(scale, GAME_FONT_FROM);
		Graphics2D g = (Graphics2D) graphics.create();
		g.translate(edgeAt(x), edgeAt(y));
		g.scale(scale, scale);
		smooth(g);
		g.setColor(CARD);
		g.fill(new RoundRectangle2D.Double(0, 0, REWARDS_W, height, 18, 18));
		g.setStroke(new BasicStroke(1f));
		g.setColor(EDGE);
		g.draw(new RoundRectangle2D.Double(0.5, 0.5, REWARDS_W - 1, height - 1, 18, 18));

		double room = REWARDS_W - 12;
		String title = owed == 1 ? "Reward" : "Rewards";
		Font titleFont = fit(title, regular, 10f, 8f, room);
		boolean low = height < H;
		if (!low)
			text(g, title, (REWARDS_W - width(title, titleFont)) / 2, 17, titleFont, SUB);

		icon(g, PanelIcon.REWARD, REWARDS_W / 2.0, low ? 17 : 39, low ? 0.75 : 0.95, 1f);
		String number = Integer.toString(owed);
		Font numberFont = fit(number, bold, 16f, 10f, room);
		text(g, number, (REWARDS_W - width(number, numberFont)) / 2, height - (low ? 6 : 12), numberFont,
			owed > 0 ? AMBER : SUB);
		if (earned > 0)
			earned(g, "+" + earned, low ? 15 : 44);

		g.dispose();
	}

	/**
	 * Draws a pyromancer's health in the style of the card's warmth bar, on a small plate with a tail.
	 *
	 * @param graphics the graphics to draw on; left as it was
	 * @param share her health, 0 to 1; the bar is empty at 0
	 * @param old the health may no longer be true, so the bar is grey
	 * @param tipX where the tail points, across
	 * @param tipY where the tail points, down
	 * @param scale the size
	 * @param aside how far the plate is moved to the right, while its tail still points at the same spot
	 */
	void paintHealth(Graphics2D graphics, double share, boolean old, double tipX, double tipY, double scale,
			double aside)
	{
		Graphics2D g = (Graphics2D) graphics.create();
		g.translate(tipX + aside, tipY);
		g.scale(scale, scale);
		g.translate(-HEALTH_W / 2, -HEALTH_H - HEALTH_TAIL);
		smooth(g);
		Area shape = balloon(HEALTH_W, HEALTH_H, 12, 4, HEALTH_TAIL, HEALTH_W / 2 - aside / scale);
		g.setColor(CARD);
		g.fill(shape);
		g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(EDGE);
		g.draw(shape);
		bar(g, 6, HEALTH_H / 2, HEALTH_W - 12, share > 0 ? share : -1,
			old ? OLD_HEALTH : blend(WARMTH, share * DEEPER), old ? OLD_HEALTH : blend(WARMTH, share));
		g.dispose();
	}

	/**
	 * A rounded plate with a tail below it.
	 *
	 * @param w the plate's width
	 * @param h the plate's height
	 * @param corner how round its corners are, and how near to them the tail may start
	 * @param half half the width of the tail where it starts
	 * @param length the tail's length
	 * @param tip where the tail points, across
	 */
	private static Area balloon(double w, double h, double corner, double half, double length, double tip)
	{
		double root = Math.max(corner, Math.min(w - corner, tip));
		Path2D tail = new Path2D.Double();
		tail.moveTo(root - half, h - 1);
		tail.lineTo(tip, h + length);
		tail.lineTo(root + half, h - 1);
		tail.closePath();
		Area shape = new Area(new RoundRectangle2D.Double(0, 0, w, h, corner, corner));
		shape.add(new Area(tail));
		return shape;
	}

	/**
	 * How wide a floating card is, in units of its scale.
	 *
	 * @param m what it shows
	 * @param scale the size it is drawn at, which the game's font does not follow evenly
	 * @return the width at scale 1
	 */
	double floatWidth(FloatModel m, double scale)
	{
		letter(scale, 0);
		Font titleFont = fit(m.getTitle(), medium, 11.5f, 9f, floatRoom());
		Font numberFont = fit(m.getNumber(), bold, 16f, 10f, floatRoom());
		return TEXT_LEFT + 12 + Math.max(width(clip(m.getTitle(), titleFont, floatRoom()), titleFont),
			width(clip(m.getNumber(), numberFont, floatRoom()), numberFont));
	}

	/**
	 * Draws a small card with a tail, its tip at a point.
	 *
	 * @param graphics the graphics to draw on; left as it was
	 * @param m what to show
	 * @param tipX where the tail points, across
	 * @param tipY where the tail points, down
	 * @param scale the size
	 * @param aside how far the card is moved to the right, while its tail still points at the same spot
	 */
	void paintFloat(Graphics2D graphics, FloatModel m, double tipX, double tipY, double scale, double aside)
	{
		paintFloat(graphics, m, tipX, tipY, scale, aside, System.currentTimeMillis());
	}

	/** Draws the floating card as it looks at a moment, which matters only while its edge flashes. */
	void paintFloat(Graphics2D graphics, FloatModel m, double tipX, double tipY, double scale, double aside,
		long millis)
	{
		double w = floatWidth(m, scale);
		Font titleFont = fit(m.getTitle(), medium, 11.5f, 9f, floatRoom());
		Font numberFont = fit(m.getNumber(), bold, 16f, 10f, floatRoom());
		String title = clip(m.getTitle(), titleFont, floatRoom());
		String number = clip(m.getNumber(), numberFont, floatRoom());

		Graphics2D g = (Graphics2D) graphics.create();
		g.translate(edgeAt(tipX + aside - w / 2 * scale), edgeAt(tipY - (FLOAT_H + FLOAT_TAIL) * scale));
		g.scale(scale, scale);
		smooth(g);

		Area shape = balloon(w, FLOAT_H, 18, 7, FLOAT_TAIL, w / 2 - aside / scale);
		g.setColor(CARD);
		g.fill(shape);
		edge(g, shape, shape, m.getTone());
		if (m.isFlashing())
		{
			g.setStroke(new BasicStroke(2.5f));
			g.setColor(alpha(m.getTone() == Tone.DANGER ? danger : AMBER, (int) Math.round(255 * pulse(millis))));
			g.draw(shape);
		}

		if (m.isRing())
			ring(g, m.getSolid(), m.getFaint(), m.getTone(), m.isSecured());

		icon(g, m.getIcon(), 25, 25, m.isRing() ? 0.68 : 0.95, 1f);
		text(g, title, TEXT_LEFT, 20, titleFont, TEXT);
		text(g, number, TEXT_LEFT, 38, numberFont, color(m.getTone()));
		g.dispose();
	}

	/**
	 * The strength of the flashing edge at a moment, 0 to 1 and back once every {@link #FLASH_MILLIS}.
	 *
	 * @param millis the time in milliseconds
	 * @return the strength
	 */
	static double pulse(long millis)
	{
		double phase = (double) Math.floorMod(millis, FLASH_MILLIS) / FLASH_MILLIS;

		return 0.5 - 0.5 * Math.cos(2 * Math.PI * phase);
	}

	/**
	 * Loads a bundled font, or gives the system's sans-serif when it cannot be read.
	 *
	 * @param resource the font file, next to this class
	 * @param fallbackStyle the style of the stand-in
	 * @return the font, at any size once derived
	 */
	static Font load(String resource, int fallbackStyle)
	{
		try (InputStream in = PanelPainter.class.getResourceAsStream(resource))
		{
			if (in != null)
				return Font.createFont(Font.TRUETYPE_FONT, in);

			log.debug("Missing font {}", resource);
		}
		catch (IOException | FontFormatException e)
		{
			log.debug("Could not read font {}", resource, e);
		}

		return new Font(Font.SANS_SERIF, fallbackStyle, 12);
	}

	/**
	 * How wide a text is at scale 1.
	 *
	 * @param text the text
	 * @param font the font at its size
	 * @return the width
	 */
	static double width(String text, Font font)
	{
		return font.getStringBounds(text, MEASURE)
			.getWidth();
	}

	/**
	 * Cuts a text off with an ellipsis where it is wider than the room for it.
	 *
	 * @param text the text
	 * @param font the font it is drawn in
	 * @param room the width it has
	 * @return the text, or its start and an ellipsis; empty when not even that fits
	 */
	static String clip(String text, Font font, double room)
	{
		if (width(text, font) <= room)
			return text;

		for (int end = text.length() - 1; end > 0; end--)
		{
			String cut = text.substring(0, end)
				.trim() + "\u2026";
			if (width(cut, font) <= room)
				return cut;
		}

		return "";
	}

	private static void smooth(Graphics2D g)
	{
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
	}

	private void card(Graphics2D g, PanelModel m, int height, long millis)
	{
		g.setColor(CARD);
		g.fill(new RoundRectangle2D.Double(0, 0, W, height, 18, 18));
		double inset = m.getTone() == Tone.DANGER ? DANGER_EDGE / 2 : 0.5;
		edge(g, new RoundRectangle2D.Double(0, 0, W, height, 18, 18),
			new RoundRectangle2D.Double(inset, inset, W - 2 * inset, height - 2 * inset, 18 - inset, 18 - inset),
			m.getTone());
		if (!m.isFlashing())
			return;

		boolean cold = m.isWarmthLow() || m.getTone() == Tone.DANGER;
		g.setStroke(new BasicStroke(2f));
		g.setColor(alpha(cold ? danger : AMBER, (int) Math.round(255 * pulse(millis))));
		g.draw(new RoundRectangle2D.Double(1, 1, W - 2, height - 2, 17, 17));
	}

	/** The outline of a card. Low warmth also tints the card, so it stands out from every other step. */
	private void edge(Graphics2D g, Shape fill, Shape outline, Tone tone)
	{
		if (tone == Tone.DANGER)
		{
			g.setColor(alpha(danger, 48));
			g.fill(fill);
			g.setStroke(new BasicStroke((float) DANGER_EDGE));
			g.setColor(alpha(danger, 230));
		}
		else
		{
			g.setStroke(new BasicStroke(1f));
			g.setColor(tone == Tone.HEAL ? alpha(BLUE, 170) : EDGE);
		}

		g.draw(outline);
	}

	private void round(Graphics2D g, PanelModel m, long millis)
	{
		if (m.isCheering())
			cheer(g, pulse(millis));

		ring(g, m.getSolid(), m.getFaint(), m.getTone(), m.isSecured());
		icon(g, m.getIcon(), 25, 25, 0.68, 1f);

		double room = RIGHT - TEXT_LEFT;
		Font numberFont = fit(m.getNumber(), bold, 12f, 9f, 70);
		String number = clip(m.getNumber(), numberFont, 70);
		double numberRoom = number.isEmpty() ? 0 : numberWidth(m, number, numberFont) + 6;

		String line = m.getResult()
			.isEmpty() ? m.getLine() : m.getResult();
		double top = m.isNoPotion() ? room - NO_POTION_W - 4 : room;
		Font titleFont = fit(m.getTitle(), medium, TITLE, 10f, top);
		boolean numberUp = width(line, size(regular, 9.5f)) > room - numberRoom
			&& width(m.getTitle(), titleFont) <= top - numberRoom;

		double titleRoom = numberUp ? top - numberRoom : top;
		text(g, clip(m.getTitle(), titleFont, titleRoom), TEXT_LEFT, 22, titleFont, TEXT);

		double lineRoom = numberUp ? room : room - numberRoom;
		Font lineFont = fit(line, regular, 11f, 8.5f, lineRoom);
		if (m.getResult()
			.isEmpty() && !m.getShortLine()
			.isEmpty() && width(line, lineFont) > lineRoom)
		{
			line = m.getShortLine();
			lineFont = fit(line, regular, 11f, 8.5f, lineRoom);
		}

		Color lineColor = m.isSecured() ? GREEN : SUB;
		text(g, clip(line, lineFont, lineRoom), TEXT_LEFT, 38, lineFont, lineColor);
		textRight(g, number, numberUp ? TEXT_LEFT + top : RIGHT, numberUp ? 22 : 38, numberFont, color(m.getTone()));
		if (m.isNoPotion())
			noPotion(g);
	}

	/**
	 * The width kept for the number. Beside the rewards, a count always gets that of two digits, so that the line does
	 * not change its form or size when "10 left" becomes "9 left".
	 */
	private static double numberWidth(PanelModel m, String number, Font font)
	{
		int digits = 0;
		while (digits < number.length() && Character.isDigit(number.charAt(digits)))
			digits++;

		if (digits == 0 || digits > 2 || m.getShortLine()
			.isEmpty())
			return width(number, font);

		return Math.max(width(number, font), width("00" + number.substring(digits), font));
	}

	/** The potion that is missing, framed like a missing item between rounds but red. */
	private void noPotion(Graphics2D g)
	{
		Shape frame = new RoundRectangle2D.Double(RIGHT - NO_POTION_W, 7, NO_POTION_W, 19, 7, 7);
		g.setColor(alpha(color(Tone.DANGER), 60));
		g.fill(frame);
		g.setColor(color(Tone.DANGER));
		g.setStroke(new BasicStroke(1.2f));
		g.draw(frame);
		icon(g, PanelIcon.POTION, RIGHT - NO_POTION_W / 2, 16.5, 0.5, 1f);
	}

	/** A green glow around the ring. */
	private static void cheer(Graphics2D g, double strength)
	{
		for (int step = 1; step <= 3; step++)
		{
			g.setStroke(new BasicStroke(3.2f + 2.6f * step));
			g.setColor(alpha(GREEN, (int) Math.round(80 * strength)));
			g.draw(new Ellipse2D.Double(7, 7, 36, 36));
		}
	}

	/**
	 * The way to the next reward. Once the goal is scored the whole circle is a dim green, so it is seen to be green
	 * also where the way starts again.
	 */
	private void ring(Graphics2D g, double solid, double faint, Tone tone, boolean secured)
	{
		boolean green = secured && tone != Tone.DANGER;
		Color color = tone == Tone.DANGER ? danger : secured ? GREEN : AMBER;
		g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.setColor(green ? alpha(GREEN, 55) : FAINT);
		g.draw(new Ellipse2D.Double(7, 7, 36, 36));
		arc(g, faint, alpha(color, 120));
		arc(g, solid, color);
	}

	private static void arc(Graphics2D g, double share, Color color)
	{
		if (share <= 0)
			return;

		g.setColor(color);
		g.draw(new Arc2D.Double(7, 7, 36, 36, 90, -360 * Math.min(1, share), Arc2D.OPEN));
	}

	private void lobby(Graphics2D g, PanelModel m)
	{
		if (m.getResult()
			.isEmpty())
		{
			String warm = "Warm clothes " + (m.getWarmItems() < 0 ? PanelModels.UNKNOWN
				: Integer.toString(Math.min(4, m.getWarmItems()))) + "/4";
			if (m.getLine()
				.isEmpty())
				header(g, m.getTitle(), warm, m.getWarmItems() >= 0 && m.getWarmItems() < 4 ? AMBER : SUB);
			else
				header(g, m.getLine(), "", SUB);
		}
		else
		{
			int comma = m.getResult()
				.indexOf(", ");
			String points = comma < 0 ? m.getResult() : m.getResult()
				.substring(0, comma);
			String extra = comma < 0 ? "" : m.getResult()
				.substring(comma + 2);
			header(g, points, extra, extra.startsWith("no ") ? SUB : GREEN);
		}

		int count = 2 + (m.isShowTinderbox() ? 1 : 0) + (m.isShowHammer() ? 1 : 0) + (m.isShowKnife() ? 1 : 0);
		double cx = W / 2.0 - 36 * (count - 1) / 2.0;
		tool(g, PanelIcon.AXE, m.isAxe(), cx);
		cx += 36;
		if (m.isShowKnife())
		{
			tool(g, PanelIcon.KNIFE, m.isKnife(), cx);
			cx += 36;
		}

		if (m.isShowTinderbox())
		{
			tool(g, PanelIcon.TINDERBOX, m.isTinderbox(), cx);
			cx += 36;
		}

		if (m.isShowHammer())
		{
			tool(g, PanelIcon.HAMMER, m.isHammer(), cx);
			cx += 36;
		}

		potion(g, m, cx);
	}

	private void header(Graphics2D g, String left, String right, Color rightColor)
	{
		Font rightFont = fit(right, regular, 11f, 9f, 90);
		String shown = clip(right, rightFont, 90);
		double room = RIGHT - 12 - (shown.isEmpty() ? 0 : width(shown, rightFont) + 6);
		Font leftFont = fit(left, medium, 12f, 9.5f, room);
		text(g, clip(left, leftFont, room), 12, 16, leftFont, TEXT);
		textRight(g, shown, RIGHT, 16, rightFont, rightColor);
	}

	/** What the last round paid, on the lower right of the rewards box's crate. */
	private void earned(Graphics2D g, String text, double y)
	{
		Font font = size(bold, 12f);
		double width = width(text, font) + 8;
		double right = REWARDS_W - 5;
		g.setColor(BADGE);
		g.fill(new RoundRectangle2D.Double(right - width, y, width, 15, 8, 8));
		textRight(g, text, right - 4, y + 12, font, GREEN);
	}

	private void tool(Graphics2D g, PanelIcon icon, boolean has, double cx)
	{
		double cy = 35;
		if (!has)
		{
			g.setColor(alpha(AMBER, 50));
			g.fill(new RoundRectangle2D.Double(cx - 14, cy - 12, 28, 24, 8, 8));
			g.setColor(AMBER);
			g.setStroke(new BasicStroke(1.2f));
			g.draw(new RoundRectangle2D.Double(cx - 14, cy - 12, 28, 24, 8, 8));
		}

		icon(g, icon, cx, cy, 0.62, 1f);
		if (has && icon != PanelIcon.POTION)
			tick(g, cx + 10, cy + 7);
	}

	/** A small green tick on a dark disc, for something that is carried. */
	private static void tick(Graphics2D g, double x, double y)
	{
		g.setColor(BADGE);
		g.fill(new Ellipse2D.Double(x - 5, y - 5, 10, 10));
		Path2D p = new Path2D.Double();
		p.moveTo(x - 2.4, y + 0.2);
		p.lineTo(x - 0.6, y + 2);
		p.lineTo(x + 2.6, y - 2);
		g.setColor(GREEN);
		g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(p);
	}

	private void potion(Graphics2D g, PanelModel m, double cx)
	{
		boolean has = m.getDoses() >= m.getDosesWanted();
		tool(g, PanelIcon.POTION, has, cx);
		if (m.getDosesWanted() <= 0)
			return;

		String doses = m.getDoses() + "/" + m.getDosesWanted();
		Font font = size(bold, 9.5f);
		double width = Math.max(20, width(doses, font) + 4);
		double right = cx + 19;
		g.setColor(BADGE);
		g.fill(new RoundRectangle2D.Double(right - width, 37, width, 11, 6, 6));
		textRight(g, doses, right - 2, 46 + drop(), font, has ? GREEN : AMBER);
	}

	private void warmthRow(Graphics2D g, PanelModel m, double y, double width)
	{
		int warmth = m.getWarmth();
		double share = warmth / 100.0;
		flame(g, 15, y, warmth < 0 ? SUB : blend(WARMTH, share));
		bar(g, BAR_X, y, width, share, blend(WARMTH, share * DEEPER), blend(WARMTH, share));
		if (warmth >= 0 && m.getWarmthGain() > 0)
			gain(g, y, width, share, Math.min(1, share + m.getWarmthGain() / 100.0));

		mark(g, y, width, m.getWarmthMark() / 100.0);
		value(g, y, width, percent(warmth), m.isWarmthLow() ? danger : TEXT);
	}

	private void energyRow(Graphics2D g, PanelModel m, double y, double room)
	{
		flake(g, 15, y, ICE);
		int seconds = m.getSecondsLeft();
		String left = seconds < 0 ? "" : "~" + clockText(seconds);
		Font font = size(medium, 10.5f);
		double width = left.isEmpty() ? room : room - Math.max(TIME_W, width(left, font) + TIME_GAP);
		double share = m.getEnergy() / 100.0;
		bar(g, BAR_X, y, width, share, blend(ENERGY, share * DEEPER), blend(ENERGY, share));
		textRight(g, left, BAR_X + room, y + 3.8 + drop(), font, SUB);
		value(g, y, room, percent(m.getEnergy()), TEXT);
	}

	private static String clockText(int seconds)
	{
		return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
	}

	private void countdownRow(Graphics2D g, PanelModel m, double y, double width)
	{
		long left = m.getCountdown();
		clock(g, 15, y);
		bar(g, BAR_X, y, width, Math.min(1, left / COUNTDOWN_FULL), SUB, SUB);
		String text = left < 0 ? PanelModels.UNKNOWN : clockText((int) ((left + 999) / 1000));
		value(g, y, width, text, TEXT);
	}

	private static String percent(int value)
	{
		return value < 0 ? PanelModels.UNKNOWN : value + "%";
	}

	/**
	 * The colour at a place on the way through some colours.
	 *
	 * @param colors the colours, evenly spread from 0 to 1
	 * @param share  the place, held to 0 to 1
	 * @return the mix of the two nearest colours
	 */
	static Color blend(Color[] colors, double share)
	{
		double at = Math.max(0, Math.min(1, share)) * (colors.length - 1);
		int low = Math.min(colors.length - 2, (int) at);
		double part = at - low;
		Color from = colors[low];
		Color to = colors[low + 1];
		return new Color((int) Math.round(from.getRed() + (to.getRed() - from.getRed()) * part),
			(int) Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * part),
			(int) Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * part));
	}

	/** A bar's track and, unless the share is below 0, its fill, which never shrinks past a dot. */
	private void bar(Graphics2D g, double x, double y, double width, double share, Color left, Color right)
	{
		g.setColor(FAINT);
		g.fill(new RoundRectangle2D.Double(x, y - 2, width, 4, 4, 4));
		if (share < 0)
			return;

		double filled = Math.max(4, width * Math.min(1, share));
		g.setPaint(new GradientPaint((float) x, 0, left, (float) (x + filled), 0, right));
		g.fill(new RoundRectangle2D.Double(x, y - 2, filled, 4, 4, 4));
	}

	/** The part of the warmth bar that the hovered potion or food would fill, see-through next to what is there. */
	private static void gain(Graphics2D g, double y, double width, double from, double to)
	{
		double left = BAR_X + Math.max(4, width * from);
		double right = BAR_X + width * to;
		if (right <= left)
			return;

		Area ahead = new Area(new RoundRectangle2D.Double(BAR_X, y - 2, right - BAR_X, 4, 4, 4));
		ahead.intersect(new Area(new Rectangle2D.Double(left, y - 2, right - left, 4)));
		g.setColor(alpha(blend(WARMTH, to), GAIN_ALPHA));
		g.fill(ahead);
	}

	private void mark(Graphics2D g, double y, double width, double share)
	{
		if (share <= 0)
			return;

		double x = BAR_X + width * share;
		g.setColor(MARK_GAP);
		g.fill(new Rectangle2D.Double(x - 1.2, y - 3, 2.4, 6));
		g.setColor(TEXT);
		g.fill(new Rectangle2D.Double(x - 0.6, y - 3.5, 1.2, 7));
	}

	private void value(Graphics2D g, double y, double width, String text, Color color)
	{
		textRight(g, text, BAR_X + width + VALUE_W, y + 3.8 + drop(), size(medium, 10.5f), color);
	}

	private void icon(Graphics2D g, PanelIcon icon, double cx, double cy, double scale, float alpha)
	{
		List<BufferedImage> pictures = icons.get(icon);
		if (pictures == null)
			return;

		double wide = ICON_W * scale * g.getTransform().getScaleX();
		BufferedImage image = pictures.get(0);
		for (BufferedImage half : pictures)
		{
			if (half.getWidth() >= wide)
				image = half;
		}

		Composite before = g.getComposite();
		g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
		double size = ICON_W * scale / image.getWidth();
		double x = cx - image.getWidth() / 2.0 * size;
		double y = cy - image.getHeight() / 2.0 * size;
		g.drawImage(image, new AffineTransform(size, 0, 0, size, x, y), null);
		g.setComposite(before);
	}

	private static void flame(Graphics2D g, double x, double y, Color color)
	{
		Path2D p = new Path2D.Double();
		p.moveTo(x, y - 5.5);
		p.curveTo(x + 1, y - 2.5, x + 4.2, y - 1.5, x + 4, y + 1.8);
		p.curveTo(x + 3.8, y + 4.6, x + 1.8, y + 5.5, x, y + 5.5);
		p.curveTo(x - 1.8, y + 5.5, x - 3.8, y + 4.6, x - 4, y + 1.8);
		p.curveTo(x - 4, y + 0.2, x - 3, y - 0.8, x - 2.4, y - 1.8);
		p.curveTo(x - 1.8, y - 0.8, x - 1.2, y - 0.6, x - 0.8, y - 0.8);
		p.curveTo(x - 1.2, y - 2.6, x - 0.8, y - 4.2, x, y - 5.5);
		g.setColor(color);
		g.fill(p);
	}

	private static void flake(Graphics2D g, double x, double y, Color color)
	{
		g.setColor(color);
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		for (int arm = 0; arm < 3; arm++)
		{
			double angle = Math.PI / 3 * arm + Math.PI / 2;
			double dx = Math.cos(angle) * 5;
			double dy = Math.sin(angle) * 5;
			g.draw(new Line2D.Double(x - dx, y - dy, x + dx, y + dy));
			for (int end = -1; end <= 1; end += 2)
			{
				for (int side = -1; side <= 1; side += 2)
				{
					double bx = x + end * dx * 0.55;
					double by = y + end * dy * 0.55;
					double twig = angle + (end < 0 ? Math.PI : 0) + side * 0.8;
					g.draw(new Line2D.Double(bx, by, bx + Math.cos(twig) * 2, by + Math.sin(twig) * 2));
				}
			}
		}
	}

	private static void clock(Graphics2D g, double x, double y)
	{
		g.setColor(SUB);
		g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g.draw(new Ellipse2D.Double(x - 4.6, y - 4.6, 9.2, 9.2));
		g.draw(new Line2D.Double(x, y, x, y - 2.8));
		g.draw(new Line2D.Double(x, y, x + 2.2, y));
	}

	private Font size(Font base, float size)
	{
		if (gameScale > 0)
			return gameSize(base == bold || size >= TITLE, size);

		return sizes.computeIfAbsent(base, key -> new HashMap<>())
			.computeIfAbsent(size, base::deriveFont);
	}

	/** The game's font nearest to a size, at the size that is a whole number of pixels once the card is scaled. */
	private Font gameSize(boolean heavy, float size)
	{
		Font sharp = GameFont.nearest(heavy, size * gameScale);
		Map<Float, Font> kept = gameSizes.computeIfAbsent(sharp, key -> new HashMap<>());
		if (kept.size() > KEPT_SIZES)
			kept.clear();

		return kept.computeIfAbsent((float) (sharp.getSize2D() / gameScale), sharp::deriveFont);
	}

	/** The base font at the largest size, in half steps down to the smallest, at which the text fits. */
	private Font fit(String text, Font base, float largest, float smallest, double room)
	{
		float size = largest;
		while (size > smallest && width(text, size(base, size)) > room)
			size -= 0.5f;

		return size(base, size);
	}

	private void text(Graphics2D g, String text, double x, double y, Font font, Color color)
	{
		if (text.isEmpty())
			return;

		if (gameScale > 0)
		{
			sharpText(g, text, x, y, font, color);
			return;
		}

		g.setFont(font);
		g.setColor(color);
		g.drawString(text, (float) x, (float) y);
	}

	/** Draws a text in the game's font with every dot of its letters on whole pixels. */
	private static void sharpText(Graphics2D g, String text, double x, double y, Font font, Color color)
	{
		AffineTransform card = g.getTransform();
		Point2D at = card.transform(new Point2D.Double(x, y), null);
		Graphics2D dots = (Graphics2D) g.create();
		dots.setTransform(new AffineTransform());
		dots.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
		dots.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
		dots.setFont(font.deriveFont((float) Math.rint(font.getSize2D() * card.getScaleX())));
		dots.setColor(color);
		dots.drawString(text, (int) Math.round(at.getX()), (int) Math.round(at.getY()));
		dots.dispose();
	}

	private void textRight(Graphics2D g, String text, double right, double y, Font font, Color color)
	{
		text(g, text, right - width(text, font), y, font, color);
	}

	private static Color alpha(Color color, int alpha)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
	}

	private Color color(Tone tone)
	{
		switch (tone)
		{
			case ACTION:
				return AMBER;
			case SECURED:
				return GREEN;
			case HEAL:
				return BLUE;
			case DANGER:
				return danger;
			default:
				return TEXT;
		}
	}
}
