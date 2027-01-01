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
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import javax.imageio.ImageIO;

import com.google.inject.Guice;
import com.google.inject.Injector;
import org.junit.Before;
import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.plugins.itemstats.ItemStatChanges;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The floating cards, drawn over a make-believe brazier in the middle of the screen. */
public class FloatOverlayTest
{
	private static final WorldPoint AT = new WorldPoint(1622, 3996, 0);

	private final Client client = mock(Client.class);
	private Color danger = Color.GREEN;
	private BarsPosition barsPosition = BarsPosition.UI;
	private boolean panel;
	private Injector injector;

	/** The panel is switched off. */
	private final EasyWintertodtConfig config = new EasyWintertodtConfig()
	{
		@Override
		public boolean showPanel()
		{
			return panel;
		}

		@Override
		public BarsPosition barsPosition()
		{
			return barsPosition;
		}

		@Override
		public Color dangerColor()
		{
			return danger;
		}
	};

	@Before
	public void start()
	{
		camera();
		injector = Guice.createInjector(binder ->
		{
			binder.bind(Client.class)
				.toInstance(client);
			binder.bind(EasyWintertodtConfig.class)
				.toInstance(config);
			binder.bind(ClientThread.class)
				.toInstance(mock(ClientThread.class));
			binder.bind(ItemStatChanges.class)
				.toInstance(mock(ItemStatChanges.class));
			binder.bind(EasyWintertodtPlugin.class)
				.toProvider(() -> new EasyWintertodtPlugin());
		});
		injector.getInstance(PanelPainter.class)
			.prepare(Collections.emptyMap());

		GameObject brazier = mock(GameObject.class);
		when(brazier.getId()).thenReturn(WintertodtIds.BRAZIER_LIT);
		when(brazier.getWorldLocation()).thenReturn(AT);
		when(brazier.getLocalLocation()).thenReturn(new LocalPoint(6464, 6464, 0));
		GameObjectSpawned spawned = new GameObjectSpawned();
		spawned.setGameObject(brazier);
		ArenaTracker arena = injector.getInstance(ArenaTracker.class);
		arena.onGameObjectSpawned(spawned);
		arena.update(AT, Activity.IDLE, false, false);
	}

	/** A camera that looks level at the brazier from a little way off. */
	private void camera()
	{
		WorldView view = mock(WorldView.class);
		when(view.getSizeX()).thenReturn(104);
		when(view.getSizeY()).thenReturn(104);
		when(view.getTileHeights()).thenReturn(new int[4][105][105]);
		when(view.getTileSettings()).thenReturn(new byte[4][105][105]);
		when(client.getTopLevelWorldView()).thenReturn(view);
		when(client.getWorldView(anyInt())).thenReturn(view);
		when(client.getCameraX()).thenReturn(6464);
		when(client.getCameraY()).thenReturn(6464 - 512);
		when(client.getCameraZ()).thenReturn(-190);
		when(client.getScale()).thenReturn(512);
		when(client.getViewportWidth()).thenReturn(400);
		when(client.getViewportHeight()).thenReturn(300);
	}

	/** Draws a frame as the game does, the panel first. */
	private BufferedImage frame(Tone tone)
	{
		FloatOverlay cards = injector.getInstance(FloatOverlay.class);
		cards.setStep(FloatModel.builder()
			.title("Drink potion")
			.number("23%")
			.tone(tone)
			.ring(true)
			.solid(1)
			.build(), Target.MY_BRAZIER, false);

		BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		injector.getInstance(StepPanel.class)
			.render(g);
		cards.render(g);
		g.dispose();

		return image;
	}

	/** How many pixels are clearly of one colour channel, such as the strong red of the default danger colour. */
	private static int pixels(BufferedImage image, int channel)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				Color c = new Color(image.getRGB(x, y), true);
				int[] parts = {c.getRed(), c.getGreen(), c.getBlue()};
				int others = Math.max(parts[(channel + 1) % 3], parts[(channel + 2) % 3]);
				if (c.getAlpha() > 100 && parts[channel] > 180 && others < 110)
					count++;
			}
		}

		return count;
	}

	@Test
	public void aFloatingCardUsesTheChosenDangerColourWithThePanelOff()
	{
		BufferedImage green = frame(Tone.DANGER);
		assertTrue("the chosen green", pixels(green, 1) > 200);
		assertEquals("no default red", 0, pixels(green, 0));

		barsPosition = BarsPosition.OVERHEAD;
		danger = Color.BLUE;
		BufferedImage blue = frame(Tone.DANGER);
		assertTrue("a new colour at once", pixels(blue, 2) > 200);
		assertEquals(0, pixels(blue, 1));

		danger = HighlightState.DANGER;
		assertTrue("the default red", pixels(frame(Tone.DANGER), 0) > 200);
	}

	@Test
	public void otherCardsDoNotTakeTheDangerColour()
	{
		BufferedImage amber = frame(Tone.ACTION);
		assertEquals(0, pixels(amber, 1));
		int solid = 0;
		for (int y = 0; y < amber.getHeight(); y++)
			for (int x = 0; x < amber.getWidth(); x++)
				if (new Color(amber.getRGB(x, y), true).getAlpha() > 100)
					solid++;

		assertTrue("a card is drawn", solid > 1000);
	}

	/** Draws a frame with a stopped player's card at the brightest moment of the flash, or at its darkest. */
	private BufferedImage stopped(boolean flashing, long millis)
	{
		FloatOverlay cards = injector.getInstance(FloatOverlay.class);
		cards.clock = () -> millis;
		cards.setStep(FloatModel.builder()
			.title("Feed now")
			.number("12 left")
			.tone(Tone.NEUTRAL)
			.flashing(flashing)
			.build(), Target.MY_BRAZIER, false);

		BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		cards.render(g);
		g.dispose();

		return image;
	}

	/** Pixels of the strong amber of the flashing edge. */
	private static int amber(BufferedImage image)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				Color c = new Color(image.getRGB(x, y), true);
				if (c.getRed() > 200 && c.getGreen() > 120 && c.getGreen() < 210 && c.getBlue() < 90)
					count++;
			}
		}

		return count;
	}

	@Test
	public void theCardFlashesWhileStoppedWithThePanelOff() throws IOException
	{
		int still = amber(stopped(false, 300));
		BufferedImage bright = stopped(true, 300);
		ImageIO.write(bright, "png", new File(System.getProperty("user.home"), "flash.png"));
		assertTrue(amber(bright) > still + 200);
		assertEquals("the pulse's low point", still, amber(stopped(true, 0)));
		assertEquals("working again", still, amber(stopped(false, 300)));

		panel = true;
		assertEquals("the panel flashes instead", still, amber(stopped(true, 300)));
	}
}
