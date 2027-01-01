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
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import net.runelite.api.GameObject;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

import static com.oveduumnakal.easywintertodt.DrawnArena.bounds;
import static com.oveduumnakal.easywintertodt.DrawnArena.painted;
import static com.oveduumnakal.easywintertodt.DrawnArena.same;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Each setting that changes the screen, switched both ways, on the overlays that the real plugin draws with. */
public class DisplaySettingsTest
{
	private static final Color CHOSEN = new Color(255, 0, 255);
	private static final Color COLD = new Color(0, 255, 0);

	private final DrawnArena game = new DrawnArena();
	private final EasyWintertodtConfig config = game.config;

	/** A lit brazier beside the player and roots a few tiles east. */
	private GameObject brazier()
	{
		return game.object(WintertodtIds.BRAZIER_LIT, DrawnArena.MINE);
	}

	private GameObject roots()
	{
		return game.object(WintertodtIds.ROOTS, DrawnArena.ROOTS);
	}

	/** A round with these in the bag, two ticks old. */
	private void playing(int roots, int kindling, int points)
	{
		game.round(90, points);
		game.tools(roots, kindling);
		game.ticks(2);
	}

	private String title()
	{
		return game.injector.getInstance(StepPanel.class)
				.getModel()
				.getTitle();
	}

	private Dimension panelSize()
	{
		Graphics2D g = new BufferedImage(DrawnArena.WIDTH, DrawnArena.HEIGHT, BufferedImage.TYPE_INT_ARGB)
				.createGraphics();
		return game.injector.getInstance(StepPanel.class)
				.render(g);
	}

	@Test
	public void showPanel()
	{
		brazier();
		playing(23, 0, 200);
		assertTrue("drawn", painted(game.draw(StepPanel.class)) > 5000);
		assertTrue(game.words(StepPanel.class).contains("Fletch"));

		doReturn(false).when(config)
				.showPanel();
		game.ticks(1);
		assertNull(panelSize());
		assertEquals(0, painted(game.draw(StepPanel.class)));
		assertTrue("the floating card stays", painted(game.draw(FloatOverlay.class)) > 1000);
	}

	/** The bars are on the card or above the head, never both. */
	@Test
	public void barsPosition()
	{
		brazier();
		playing(23, 0, 200);
		double scale = PanelResize.DEFAULT_SCALE;
		assertEquals((int) Math.round(PanelPainter.H * scale), panelSize().height);
		assertTrue(bounds(game.draw(StepPanel.class)).height > PanelPainter.SHORT_H * scale + 20);
		assertTrue(game.words(StepPanel.class).contains("90%"));
		assertEquals(0, painted(game.draw(BarsOverlay.class)));
		assertTrue("the game's warmth bar stays", game.pictures.isEmpty());

		doReturn(BarsPosition.OVERHEAD).when(config)
				.barsPosition();
		game.ticks(1);
		assertEquals((int) Math.round(PanelPainter.SHORT_H * scale), panelSize().height);
		assertTrue(bounds(game.draw(StepPanel.class)).height <= PanelPainter.SHORT_H * scale + 1);
		assertFalse("not on the card too", game.words(StepPanel.class).contains("90%"));
		assertTrue(game.words(BarsOverlay.class).contains("90%"));
		assertEquals("the game's warmth bar is hidden", 2, game.pictures.size());

		Player player = game.client.getLocalPlayer();
		Point head = Perspective.localToCanvas(game.client, player.getLocalLocation(), 0, 200);
		Rectangle bars = bounds(game.draw(BarsOverlay.class));
		assertTrue("above the head", bars.getMaxY() < head.getY());
		assertTrue("and close to it", bars.getMaxY() > head.getY() - 25);
		assertEquals(head.getX(), bars.getCenterX(), 2);

		BufferedImage card = game.draw(FloatOverlay.class);
		assertTrue(painted(card) > 1000);
		BufferedImage under = card.getSubimage(bars.x, bars.y, bars.width, bars.height);
		assertTrue("only the floating card's tail may reach the bars", painted(under) < bars.width * bars.height / 8);
	}

	/** The letters of the game's font have no soft edges, on the panel, the floating card and the bars. */
	@Test
	public void textStyle()
	{
		brazier();
		playing(23, 0, 200);
		Color number = new Color(255, 176, 64);
		BufferedImage panel = game.draw(StepPanel.class);
		BufferedImage card = game.draw(FloatOverlay.class);
		List<String> words = game.words(StepPanel.class);

		doReturn(TextStyle.GAME).when(config)
				.textStyle();
		assertTrue("the panel", differing(panel, game.draw(StepPanel.class)) > 100);
		assertTrue("the floating card", differing(card, game.draw(FloatOverlay.class)) > 100);
		assertEquals("the same words", words, game.words(StepPanel.class));
		assertTrue(painted(game.draw(FloatOverlay.class), number) > 50);

		doReturn(BarsPosition.OVERHEAD).when(config)
				.barsPosition();
		game.ticks(1);
		BufferedImage sharp = game.draw(BarsOverlay.class);
		doReturn(TextStyle.SMOOTH).when(config)
				.textStyle();
		assertTrue("the bars", differing(sharp, game.draw(BarsOverlay.class)) > 30);
	}

	private static int differing(BufferedImage one, BufferedImage other)
	{
		int count = 0;
		for (int y = 0; y < one.getHeight(); y++)
			for (int x = 0; x < one.getWidth(); x++)
				if (one.getRGB(x, y) != other.getRGB(x, y))
					count++;

		return count;
	}

	/** Not a setting, but the size the cards have until the player changes it. */
	@Test
	public void cardsAreLargerOnALargerCanvas()
	{
		brazier();
		playing(23, 0, 200);
		Dimension usual = panelSize();
		int card = bounds(game.draw(FloatOverlay.class)).width;

		when(game.client.getCanvasWidth()).thenReturn(2560);
		when(game.client.getCanvasHeight()).thenReturn(1440);
		when(game.client.getScale()).thenReturn(512 * 4 / 3);
		assertEquals(usual.width * 4 / 3.0, panelSize().width, 1);
		assertEquals(card * 4 / 3.0, bounds(game.draw(FloatOverlay.class)).width, 3);
	}

	@Test
	public void highlightColor()
	{
		GameObject brazier = brazier();
		GameObject roots = roots();
		playing(0, 0, 200);
		assertEquals("Chop", title());
		Color usual = config.highlightColor();
		assertEquals(usual, game.outline(roots).color);
		assertTrue(painted(game.draw(StandOverlay.class), usual) > 100);
		assertEquals(0, painted(game.draw(StandOverlay.class), CHOSEN));

		doReturn(CHOSEN).when(config)
				.highlightColor();
		game.ticks(1);
		assertEquals(CHOSEN, game.outline(roots).color);
		assertTrue(painted(game.draw(StandOverlay.class), CHOSEN) > 100);
		assertNull(game.outline(brazier));

		game.tools(23, 0);
		game.bagOpen = false;
		game.ticks(1);
		assertEquals("Fletch", title());
		assertTrue("the knife and a root", painted(game.draw(BagOverlay.class), CHOSEN) > 100);
		assertTrue("the bag's tab", painted(game.draw(BagTabOverlay.class), CHOSEN) > 50);
	}

	@Test
	public void highlightColorOfTheArrow()
	{
		roots();
		playing(0, 0, 200);
		lookAway();
		doReturn(CHOSEN).when(config)
				.highlightColor();
		game.ticks(1);
		assertTrue(painted(game.draw(EdgeArrow.class), CHOSEN) > 100);
	}

	/** Turns the camera's place so that nothing in the arena is on the screen. */
	private void lookAway()
	{
		int x = DrawnArena.local(DrawnArena.START)
				.getX();
		when(game.client.getCameraX()).thenReturn(x - 6000);
	}

	@Test
	public void dangerColorOnTheCardAndTheBars()
	{
		brazier();
		playing(23, 0, 200);
		game.warmth(10);
		game.ticks(1);
		assertEquals(0, painted(game.draw(StepPanel.class), COLD));

		doReturn(COLD).when(config)
				.dangerColor();
		assertTrue("the card", painted(game.draw(StepPanel.class), COLD) > 200);

		doReturn(BarsPosition.OVERHEAD).when(config)
				.barsPosition();
		game.ticks(1);
		assertTrue("the overhead bars", painted(game.draw(BarsOverlay.class), COLD) > 100);
	}

	/** The card's setting and the bars' each reach the painter on their own, so each is drawn first of a frame. */
	@Test
	public void dangerColorOnTheBarsAlone()
	{
		brazier();
		doReturn(COLD).when(config)
				.dangerColor();
		doReturn(BarsPosition.OVERHEAD).when(config)
				.barsPosition();
		playing(23, 0, 200);
		game.warmth(10);
		game.ticks(1);
		assertTrue(painted(game.draw(BarsOverlay.class), COLD) > 100);
	}

	@Test
	public void dangerColorInTheArenaAndTheBag()
	{
		GameObject crate = game.object(WintertodtIds.CRATE_POTION, new WorldPoint(1616, 3992, 0));
		brazier();
		doReturn(COLD).when(config)
				.dangerColor();
		game.round(90, 200);
		game.carry(23, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER);
		game.warmth(10);
		game.ticks(2);
		assertEquals(COLD, game.outline(crate).color);

		game.tools(23, 0);
		game.bagOpen = false;
		game.ticks(1);
		assertEquals("Drink potion", title());
		assertTrue("the potion", painted(game.draw(BagOverlay.class), COLD) > 50);
		assertTrue("the bag's tab", painted(game.draw(BagTabOverlay.class), COLD) > 50);
	}

	@Test
	public void outlineWidth()
	{
		GameObject roots = roots();
		brazier();
		playing(0, 0, 200);
		doReturn(1).when(config)
				.outlineWidth();
		assertEquals(1, game.outline(roots).width);
		int thin = painted(game.draw(StandOverlay.class));
		doReturn(8).when(config)
				.outlineWidth();
		assertEquals(8, game.outline(roots).width);
		assertTrue(painted(game.draw(StandOverlay.class)) > thin + 100);

		game.tools(23, 0);
		game.bagOpen = false;
		game.ticks(1);
		doReturn(1).when(config)
				.outlineWidth();
		int bag = painted(game.draw(BagOverlay.class));
		int tab = painted(game.draw(BagTabOverlay.class));
		doReturn(8).when(config)
				.outlineWidth();
		assertTrue(painted(game.draw(BagOverlay.class)) > bag + 100);
		assertTrue(painted(game.draw(BagTabOverlay.class)) > tab + 50);
	}

	@Test
	public void glowSpeed() throws InterruptedException
	{
		GameObject roots = roots();
		playing(0, 0, 200);
		assertEquals(255, game.outline(roots).color.getAlpha());

		doReturn(GlowSpeed.FAST).when(config)
				.glowSpeed();
		int alpha = 255;
		for (int frame = 0; frame < 50 && alpha > 250; frame++)
		{
			Thread.sleep(20);
			alpha = game.outline(roots).color.getAlpha();
		}

		assertTrue("it dims", alpha <= 250);
	}

	/** The next click is outlined in the arena, in the bag, on the bag's tab and pointed at by the arrow. */
	@Test
	public void highlightNextStep()
	{
		GameObject roots = roots();
		playing(0, 0, 200);
		assertNotNull(game.outline(roots));
		assertEquals("in view, so no arrow", 0, painted(game.draw(EdgeArrow.class)));
		lookAway();
		assertTrue(painted(game.draw(EdgeArrow.class)) > 100);

		doReturn(false).when(config)
				.highlightNextStep();
		game.ticks(1);
		assertNull(game.outline(roots));
		assertEquals(0, painted(game.draw(EdgeArrow.class)));

		game.tools(23, 0);
		game.bagOpen = false;
		game.ticks(1);
		assertEquals(0, painted(game.draw(BagOverlay.class)));
		assertEquals(0, painted(game.draw(BagTabOverlay.class)));

		doReturn(true).when(config)
				.highlightNextStep();
		game.ticks(1);
		assertTrue(painted(game.draw(BagOverlay.class)) > 100);
		assertTrue(painted(game.draw(BagTabOverlay.class)) > 50);
		game.bagOpen = true;
		assertEquals("the open bag shows the item itself", 0, painted(game.draw(BagTabOverlay.class)));
	}

	/** The knife in slot 0 and the last root, in slot 27, until one of them is picked. */
	@Test
	public void onlyTheNextClickIsOutlinedInTheBag()
	{
		playing(23, 0, 200);
		assertEquals("Fletch", title());
		assertTrue(inSlot(0) > 50);
		assertEquals("the first root", 0, inSlot(5));
		assertTrue("the last root", inSlot(27) > 50);

		Widget picked = mock(Widget.class);
		when(picked.getItemId()).thenReturn(ItemID.KNIFE);
		when(game.client.isWidgetSelected()).thenReturn(true);
		when(game.client.getSelectedWidget()).thenReturn(picked);
		assertEquals("the knife is picked", 0, inSlot(0));
		assertTrue(inSlot(27) > 50);
	}

	/** The painted pixels in the middle of a bag slot. */
	private int inSlot(int slot)
	{
		return painted(game.draw(BagOverlay.class)
				.getSubimage(560 + slot % 4 * 42, 250 + slot / 4 * 36, 36, 32));
	}

	/** "Make space" shows the root to drop, in the open bag and on the closed bag's tab, until there is space. */
	@Test
	public void makeSpaceShowsTheRootToDrop()
	{
		game.lobby(50);
		game.carry(26, 0, ItemID.DRAGON_AXE, ItemID.TINDERBOX);
		game.ticks(1);
		assertEquals("Make space", title());
		assertTrue(painted(game.draw(BagOverlay.class)) > 50);
		assertEquals("the open bag shows the item itself", 0, painted(game.draw(BagTabOverlay.class)));
		game.bagOpen = false;
		assertTrue(painted(game.draw(BagTabOverlay.class)) > 50);

		doReturn(false).when(config)
				.highlightNextStep();
		game.ticks(1);
		assertEquals(0, painted(game.draw(BagOverlay.class)));
		assertEquals(0, painted(game.draw(BagTabOverlay.class)));

		doReturn(true).when(config)
				.highlightNextStep();
		game.carry(25, 0, ItemID.DRAGON_AXE, ItemID.TINDERBOX);
		game.ticks(1);
		assertEquals("Get ready", title());
		assertEquals(0, painted(game.draw(BagTabOverlay.class)));
		game.bagOpen = true;
		assertEquals(0, painted(game.draw(BagOverlay.class)));
	}

	@Test
	public void cardMenuOpensTheSettings()
	{
		StepPanel panel = game.injector.getInstance(StepPanel.class);
		assertSame(game.plugin, panel.getPlugin());
		assertEquals("Configure", panel.getMenuEntries()
				.get(0)
				.getOption());
		assertEquals(MenuAction.RUNELITE_OVERLAY_CONFIG, panel.getMenuEntries()
				.get(0)
				.getMenuAction());
		assertEquals("the stored place and size keep their name", "EasyWintertodtPanel", panel.getName());
		assertTrue(panel.isMovable());
		assertTrue(panel.isResizable());
	}

	@Test
	public void highlightSupplies()
	{
		GameObject crate = game.object(WintertodtIds.CRATE_HAMMER, new WorldPoint(1616, 4002, 0));
		GameObject roots = roots();
		game.round(90, 0);
		game.carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.WINT_POTION4);
		game.ticks(2);
		assertNotNull(game.outline(crate));

		doReturn(false).when(config)
				.highlightSupplies();
		game.ticks(1);
		assertNull(game.outline(crate));
		assertNotNull("the next click stays", game.outline(roots));
	}

	@Test
	public void needHammer()
	{
		GameObject crate = game.object(WintertodtIds.CRATE_HAMMER, new WorldPoint(1616, 4002, 0));
		game.lobby(50);
		game.carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.WINT_POTION4);
		game.ticks(1);
		assertNotNull(game.outline(crate));

		doReturn(false).when(config)
				.needHammer();
		game.ticks(1);
		assertNull(game.outline(crate));
	}

	@Test
	public void dosesWanted()
	{
		GameObject crate = game.object(WintertodtIds.CRATE_POTION, new WorldPoint(1616, 3992, 0));
		game.lobby(50);
		game.carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER);
		game.ticks(1);
		assertNotNull(game.outline(crate));
		assertTrue(game.words(StepPanel.class).contains("0/4"));

		doReturn(0).when(config)
				.dosesWanted();
		game.ticks(1);
		assertNull(game.outline(crate));
		assertFalse(game.words(StepPanel.class).contains("0/4"));
	}

	@Test
	public void brazierCues()
	{
		GameObject brazier = brazier();
		playing(23, 0, 525);
		GameObject out = game.object(WintertodtIds.BRAZIER_UNLIT, DrawnArena.MINE);
		game.ticks(1);
		assertNull("the lit one is gone", game.outline(brazier));
		assertNotNull(game.outline(out));
		assertTrue(game.words(FloatOverlay.class).contains("Relight +25"));

		doReturn(false).when(config)
				.brazierCues();
		game.ticks(1);
		assertTrue(game.words(StepPanel.class).contains("Wait for brazier"));
		assertFalse(game.words(StepPanel.class).contains("Relight brazier"));
		assertFalse(game.words(FloatOverlay.class).contains("Relight +25"));
	}

	/** Between rounds a tool that no cue will use is neither shown as missing nor pointed to. */
	@Test
	public void brazierCuesOffHidesTheMissingTools()
	{
		GameObject crate = game.object(WintertodtIds.CRATE_HAMMER, new WorldPoint(1616, 4002, 0));
		doReturn(false).when(config)
				.brazierCues();
		game.lobby(50);
		game.carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.TINDERBOX, ItemID.HAMMER, ItemID.WINT_POTION4);
		game.ticks(1);
		BufferedImage held = game.draw(StepPanel.class);
		game.carry(0, 0, ItemID.KNIFE, ItemID.DRAGON_AXE, ItemID.WINT_POTION4);
		game.ticks(1);
		assertEquals("Ready", title());
		assertNull(game.outline(crate));
		assertEquals("no amber box, as with both carried", amber(held), amber(game.draw(StepPanel.class)));

		doReturn(true).when(config)
				.brazierCues();
		game.ticks(1);
		assertTrue(amber(game.draw(StepPanel.class)) > amber(held) + 30);
		assertNotNull(game.outline(crate));
	}

	/** The pixels in the amber of a missing tool's box. */
	private static int amber(BufferedImage image)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				Color c = new Color(image.getRGB(x, y), true);
				if (c.getAlpha() > 200 && c.getRed() > 200 && c.getGreen() > 120 && c.getGreen() < 210
						&& c.getBlue() < 110)
					count++;
			}
		}

		return count;
	}

	@Test
	public void healCue()
	{
		brazier();
		NPC down = game.pyromancer(WintertodtIds.PYROMANCER_DOWN, new WorldPoint(1619, 3996, 0));
		playing(23, 0, 200);
		assertNotNull(game.outline(down));

		doReturn(false).when(config)
				.healCue();
		game.ticks(1);
		assertNull(game.outline(down));
	}

	@Test
	public void lowWarmth()
	{
		brazier();
		playing(23, 0, 200);
		game.warmth(55);
		game.ticks(1);
		assertEquals("Fletch", title());
		BufferedImage fine = game.draw(StepPanel.class);
		int usual = painted(fine, config.dangerColor());

		doReturn(60).when(config)
				.lowWarmth();
		game.ticks(1);
		assertEquals("Drink potion", title());
		assertTrue("a red edge", painted(game.draw(StepPanel.class), config.dangerColor()) > usual + 500);
	}

	@Test
	public void goal()
	{
		brazier();
		playing(23, 0, 200);
		assertTrue(game.words(StepPanel.class).contains("Fletch"));
		BufferedImage fletching = game.draw(StepPanel.class);

		doReturn(Goal.NEVER_FLETCH).when(config)
				.goal();
		game.ticks(1);
		assertTrue(game.words(StepPanel.class).contains("Feed"));
		assertFalse(same(fletching, game.draw(StepPanel.class)));
	}

	/** The card over the roots and the brazier, and both countdowns over the brazier. */
	@Test
	public void floatingCount()
	{
		brazier();
		roots();
		game.lobby(5);
		assertTrue(game.words(FloatOverlay.class).contains("Round starts in"));
		playing(0, 0, 200);
		assertTrue(game.words(FloatOverlay.class).contains("Chop"));
		assertTrue(painted(game.draw(FloatOverlay.class)) > 1000);
		playing(23, 0, 525);
		assertTrue(game.words(FloatOverlay.class).contains("Feed"));
		game.object(WintertodtIds.BRAZIER_UNLIT, DrawnArena.MINE);
		game.ticks(1);
		assertTrue(game.words(FloatOverlay.class).contains("Relight +25"));

		doReturn(false).when(config)
				.floatingCount();
		game.ticks(1);
		assertEquals("no relight countdown", 0, painted(game.draw(FloatOverlay.class)));
		game.lobby(5);
		assertEquals("no countdown to the round", 0, painted(game.draw(FloatOverlay.class)));
		playing(0, 0, 200);
		assertEquals("no card", 0, painted(game.draw(FloatOverlay.class)));
	}

	/** Too far from the brazier to be in time, the card stays the bag's and counts nothing down. */
	@Test
	public void noRelightCountdownFromTooFarAway()
	{
		brazier();
		playing(23, 0, 525);
		game.at = new WorldPoint(1634, 3998, 0);
		game.object(WintertodtIds.BRAZIER_UNLIT, DrawnArena.MINE);
		game.ticks(1);
		assertFalse(game.words(FloatOverlay.class).contains("Relight +25"));
	}

	/** Over the cart and in a box beside the card between rounds. */
	@Test
	public void showRewards()
	{
		game.varbits.put(VarbitID.WINT_REWARD_POOL, 7);
		game.object(ObjectID.WINT_REWARD_PILE_1, new WorldPoint(1618, 4002, 0));
		game.lobby(50);
		assertTrue(game.words(FloatOverlay.class).contains("Rewards"));
		assertTrue(game.words(StepPanel.class).contains("7"));
		int withBox = bounds(game.draw(StepPanel.class)).width;

		doReturn(false).when(config)
				.showRewards();
		game.ticks(1);
		assertEquals(0, painted(game.draw(FloatOverlay.class)));
		assertFalse(game.words(StepPanel.class).contains("7"));
		assertTrue(bounds(game.draw(StepPanel.class)).width < withBox - PanelPainter.REWARDS_W);
	}

	@Test
	public void theCartsCardShowsOnlyNearTheCart()
	{
		WorldPoint cart = new WorldPoint(1648, 3998, 0);
		game.object(ObjectID.WINT_REWARD_PILE_1, cart);
		game.lookAt(cart);
		game.lobby(50);
		assertEquals(0, painted(game.draw(FloatOverlay.class)));
		game.at = new WorldPoint(1630, 3996, 0);
		game.ticks(1);
		assertTrue(game.words(FloatOverlay.class).contains("Rewards"));
	}

	@Test
	public void showStandTile()
	{
		brazier();
		roots();
		playing(0, 0, 200);
		assertTrue(painted(game.draw(StandOverlay.class)) > 100);

		doReturn(false).when(config)
				.showStandTile();
		game.ticks(1);
		assertEquals(0, painted(game.draw(StandOverlay.class)));

		doReturn(true).when(config)
				.showStandTile();
		game.ticks(1);
		assertTrue(painted(game.draw(StandOverlay.class)) > 100);
		game.at = new WorldPoint(1598, 3996, 0);
		game.ticks(1);
		assertEquals("gone on leaving", 0, painted(game.draw(StandOverlay.class)));
	}

	@Test
	public void showPyromancerHealth()
	{
		NPC npc = game.pyromancer(WintertodtIds.PYROMANCER, new WorldPoint(1624, 3996, 0));
		game.lobby(50);
		PlayerHider hider = game.injector.getInstance(PlayerHider.class);
		assertFalse("the game's bar is hidden between rounds", hider.addEntity(npc, true));
		game.at = new WorldPoint(1598, 3996, 0);
		game.ticks(1);
		assertTrue("shown again outside", hider.addEntity(npc, true));
		game.at = DrawnArena.START;
		game.lobby(50);
		playing(23, 0, 200);
		assertTrue(hider.addEntity(npc, true));
		BufferedImage full = game.draw(PyromancerOverlay.class);
		assertTrue(painted(full) > 300);
		Point head = Perspective.localToCanvas(game.client, npc.getLocalLocation(), 0, 200);
		assertTrue("above her", bounds(full).getMaxY() < head.getY());

		when(npc.getHealthRatio()).thenReturn(6);
		when(npc.getHealthScale()).thenReturn(30);
		game.ticks(1);
		assertFalse("less of it", same(full, game.draw(PyromancerOverlay.class)));
		assertTrue("the fill is shorter", warm(game.draw(PyromancerOverlay.class)) < warm(full) - 100);

		doReturn(false).when(config)
				.showPyromancerHealth();
		game.ticks(1);
		assertEquals(0, painted(game.draw(PyromancerOverlay.class)));
		game.lobby(50);
		assertTrue("the game's bar stays", hider.addEntity(npc, true));
	}

	/** Pixels of the warm colours a health bar is filled with. */
	private static int warm(BufferedImage image)
	{
		return DrawnArena.count(image, argb ->
		{
			Color c = new Color(argb, true);
			return c.getAlpha() > 100 && c.getRed() > 150 && c.getRed() - c.getBlue() > 100;
		});
	}

	@Test
	public void hidePlayers()
	{
		PlayerHider hider = game.injector.getInstance(PlayerHider.class);
		Player other = mock(Player.class);
		playing(23, 0, 200);
		assertTrue(hider.addEntity(other, false));

		doReturn(true).when(config)
				.hidePlayers();
		game.ticks(1);
		assertFalse(hider.addEntity(other, false));
		assertTrue(hider.addEntity(game.client.getLocalPlayer(), false));
		game.at = new WorldPoint(1598, 3996, 0);
		game.ticks(1);
		assertTrue("drawn again outside", hider.addEntity(other, false));
	}

	/** The game's display goes only while the card is there to stand in for it. */
	@Test
	public void hideGameDisplay()
	{
		playing(23, 0, 200);
		assertTrue(game.isDisplayHidden());

		doReturn(false).when(config)
				.hideGameDisplay();
		game.ticks(1);
		assertFalse(game.isDisplayHidden());

		doReturn(true).when(config)
				.hideGameDisplay();
		doReturn(false).when(config)
				.showPanel();
		game.ticks(1);
		assertFalse("nothing stands in for it", game.isDisplayHidden());
	}

	/** After so many ticks of doing nothing the card's edge flashes. */
	@Test
	public void idleTicks() throws InterruptedException
	{
		roots();
		doReturn(20).when(config)
				.idleTicks();
		playing(0, 0, 200);
		game.ticks(10);
		int still = painted(game.draw(StepPanel.class), config.highlightColor());

		doReturn(4).when(config)
				.idleTicks();
		game.ticks(1);
		int flashing = still;
		for (int frame = 0; frame < 100 && flashing <= still + 200; frame++)
		{
			Thread.sleep(20);
			flashing = painted(game.draw(StepPanel.class), config.highlightColor());
		}

		assertTrue("an amber edge", flashing > still + 200);
	}

	/** Not settings, but drawing that nothing else looks at: what the mouse rests on, and the time left. */
	@Test
	public void aHoveredPotionShowsOnBothWarmthBars()
	{
		brazier();
		playing(23, 0, 200);
		game.warmth(40);
		game.ticks(1);
		BufferedImage card = game.draw(StepPanel.class);
		game.hover(ItemID.KNIFE);
		assertTrue("a knife restores nothing", same(card, game.draw(StepPanel.class)));
		game.hover(ItemID.WINT_POTION4);
		assertFalse(same(card, game.draw(StepPanel.class)));

		doReturn(BarsPosition.OVERHEAD).when(config)
				.barsPosition();
		game.ticks(1);
		BufferedImage bars = game.draw(BarsOverlay.class);
		game.hover(ItemID.KNIFE);
		BufferedImage without = game.draw(BarsOverlay.class);
		assertFalse(same(bars, without));
	}

	@Test
	public void theTimeLeftIsDrawnOnceItIsMeasured()
	{
		brazier();
		for (int tick = 0; tick < 60; tick++)
		{
			game.round(90 - tick / 6, 200);
			game.ticks(1);
		}

		List<String> times = new ArrayList<>();
		for (String word : game.words(StepPanel.class))
		{
			if (word.startsWith("~"))
				times.add(word);
		}

		assertEquals(1, times.size());
	}
}
