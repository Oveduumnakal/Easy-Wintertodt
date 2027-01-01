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

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

/**
 * The line with the points and rewards, as it is really drawn: with the title and the count that share the card with
 * it, which decide how much room it gets.
 */
public class RewardsLineTest
{
	/** Every title a round card can have. */
	private static final String[] TITLES = {"Chop", "Chop and burn", "Fletch", "Feed", "Feed now", "Light brazier",
		"Relight brazier", "Fix brazier", "Heal pyromancer", "Use lit brazier", "Wait for brazier", "Round ending",
		"Drink potion", "Eat food", "Go to brazier", "Go to safe area", "Get a potion", "Get a tinderbox",
		"Get a hammer", "Make space", "Can't read round"};

	/** No count, the other short texts, and counts of one and two digits. */
	private static final String[] NUMBERS = {"", "+25", "43%", "9 left", "28 left"};

	private static final AdvisorSettings SETTINGS = AdvisorSettings.builder()
		.dosesWanted(4)
		.build();

	private final PanelPainter painter = FaceFixtures.painter(Collections.emptyMap());
	private final List<String> texts = new ArrayList<>();

	/** Records the texts that reach it and draws nothing. */
	private final Graphics2D graphics = mock(Graphics2D.class, withSettings().stubOnly()
		.defaultAnswer(call ->
		{
			String name = call.getMethod()
				.getName();
			if (name.equals("create"))
				return call.getMock();

			if (name.equals("drawString"))
				texts.add(call.getArgument(0));

			return name.equals("getTransform") ? new AffineTransform() : null;
		}));

	private List<String> drawn(PanelModel model)
	{
		texts.clear();
		painter.paint(graphics, model, 1, 0, false);

		return new ArrayList<>(texts);
	}

	private static PanelModel card(int points, String title, String number, boolean noPotion)
	{
		Advice advice = FaceFixtures.advice(Step.FEED)
			.toBuilder()
			.title(title)
			.number(number)
			.noPotion(noPotion)
			.build();

		return PanelModels.of(FaceFixtures.active()
			.toBuilder()
			.points(points)
			.build(), advice, SETTINGS, false, "");
	}

	private static String full(int points)
	{
		return points + " \u00b7 " + RoundResult.rewards(points);
	}

	private static String shortened(int points)
	{
		return full(points).replace(" rewards", "");
	}

	/**
	 * Every score to 1500, which has every percentage beside scores of three and of four digits, then fewer to 2000
	 * and some large ones.
	 */
	private static List<Integer> scores()
	{
		List<Integer> scores = new ArrayList<>();
		for (int points = 500; points <= 2000; points += points < 1500 ? 5 : 25)
			scores.add(points);

		for (int points = 2495; points <= 13_495; points += 500)
			scores.add(points);

		return scores;
	}

	/** The drawn card, if neither the full line nor the short one is on it whole. */
	private List<String> cut(int points, String title, String number, boolean noPotion)
	{
		List<String> shown = drawn(card(points, title, number, noPotion));
		if (shown.contains(full(points)) || shown.contains(shortened(points)))
			return Collections.emptyList();

		return List.of(points + " " + title + " " + number + " " + noPotion + " " + shown);
	}

	/** The red potion takes room from the title only, so fewer scores are tried with it. */
	@Test
	public void thePercentageIsNeverCutOff()
	{
		List<String> wrong = new ArrayList<>();
		List<Integer> scores = scores();
		for (int i = 0; i < scores.size(); i++)
		{
			for (String title : TITLES)
			{
				for (String number : NUMBERS)
				{
					wrong.addAll(cut(scores.get(i), title, number, false));
					if (i % 8 == 0)
						wrong.addAll(cut(scores.get(i), title, number, true));
				}
			}
		}

		assertTrue(wrong.size() + " cards, such as " + wrong.subList(0, Math.min(5, wrong.size())), wrong.isEmpty());
	}

	@Test
	public void theWordRewardsGoesOnlyWhereTheFullLineDoesNotFit()
	{
		assertTrue(drawn(card(745, "Chop and burn", "12 left", false)).contains("745 \u00b7 2 +49%"));
		assertTrue(drawn(card(745, "Wait for brazier", "12 left", false)).contains("745 \u00b7 2 +49%"));
		assertTrue(drawn(card(745, "Feed", "12 left", false)).contains("745 \u00b7 2 rewards +49%"));
		assertTrue(drawn(card(745, "Chop and burn", "", false)).contains("745 \u00b7 2 rewards +49%"));
		assertTrue(drawn(card(745, "Relight brazier", "+25", false)).contains("745 \u00b7 2 rewards +49%"));
		assertTrue(drawn(card(500, "Feed", "12 left", false)).contains("500 \u00b7 2 rewards"));
	}

	/** From "28 left" down to "1 left" the line keeps its words, its size and its place. */
	@Test
	public void countingDownDoesNotChangeTheLine()
	{
		for (TextStyle style : TextStyle.values())
		{
			painter.setTextStyle(style);
			for (int points = 500; points < 2000; points += 35)
			{
				for (String title : TITLES)
				{
					String first = lineOf(points, title, 28);
					for (int left = 27; left > 0; left--)
						assertEquals(points + " " + title + " " + left, first, lineOf(points, title, left));
				}
			}
		}
	}

	/** The line's words, font size and place on the card. */
	private String lineOf(int points, String title, int left)
	{
		List<String> found = new ArrayList<>();
		float[] size = new float[1];
		Graphics2D spy = mock(Graphics2D.class, withSettings().stubOnly()
			.defaultAnswer(call ->
			{
				String name = call.getMethod()
					.getName();
				if (name.equals("create"))
					return call.getMock();

				if (name.equals("setFont"))
					size[0] = ((Font) call.getArgument(0)).getSize2D();

				if (name.equals("drawString") && call.getArgument(0)
					.toString()
					.startsWith(points + " "))
					found.add(size[0] + " " + Arrays.toString(call.getArguments()));

				return name.equals("getTransform") ? new AffineTransform() : null;
			}));
		painter.paint(spy, card(points, title, left + " left", false), PanelResize.DEFAULT_SCALE, 0, false);

		return found.toString();
	}

	/**
	 * Set against the same card with no short form to fall back on: where that shows the whole line, nothing at all
	 * is different, and the short form is only there where that cuts the line off. A count of one digit is left out, as
	 * it gets the line of a count of two: {@link #countingDownDoesNotChangeTheLine}.
	 */
	@Test
	public void whereTheFullLineFitsNothingChanges()
	{
		for (int points : new int[] {500, 505, 550, 745, 995, 1000, 1050, 1995, 13_495})
		{
			for (String title : TITLES)
			{
				for (String number : new String[] {"", "+25", "43%", "28 left"})
				{
					for (boolean noPotion : new boolean[] {false, true})
					{
						PanelModel model = card(points, title, number, noPotion);
						List<String> before = drawn(model.toBuilder()
							.shortLine("")
							.build());
						List<String> now = drawn(model);
						String which = points + " " + title + " " + number + " " + noPotion;
						if (before.contains(full(points)))
							assertEquals(which, before, now);
						else
							assertTrue(which + " " + now, now.contains(shortened(points)));
					}
				}
			}
		}
	}

	/** A hint, the result of a round and the card between rounds have no short form. */
	@Test
	public void onlyThePointsAndRewardsHaveAShortForm()
	{
		assertEquals("", card(495, "Feed", "12 left", false).getShortLine());
		Advice hint = FaceFixtures.advice(Step.HEAL)
			.toBuilder()
			.hint("Drop 1 root")
			.build();
		assertEquals("", PanelModels.of(FaceFixtures.active()
			.toBuilder()
			.points(745)
			.build(), hint, SETTINGS, false, "")
			.getShortLine());
		assertEquals("", PanelModels.of(FaceFixtures.waiting(20)
			.toBuilder()
			.points(745)
			.build(), FaceFixtures.advice(Step.READY), SETTINGS, false, "")
			.getShortLine());

		PanelModel result = card(745, "Chop and burn", "12 left", false).toBuilder()
			.result("745 points, 2 rewards +49%")
			.build();
		assertTrue(drawn(result).stream()
			.noneMatch(text -> text.equals("745 \u00b7 2 +49%")));
	}
}
