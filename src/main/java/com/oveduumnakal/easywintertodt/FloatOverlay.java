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
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;
import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.TileObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Draws the small cards that hover in the scene: what is left to do over the roots or the brazier, and the rewards
 * owed over the reward cart. It is handed finished models each tick and only finds the place on screen.
 */
@Singleton
final class FloatOverlay extends Overlay
{
	/** How far from the reward cart its card still shows, in tiles. */
	private static final int CART_RANGE = 25;

	/** The gap between the top of an object and the card's tip, in the game's height units. */
	private static final int GAP = 10;

	/** The roots' height. The heights are those of the game's models: the game itself gives a wrong one for some. */
	private static final int ROOTS_HEIGHT = 114;

	/** The height of a burning brazier's flames, without the embers above them. */
	private static final int BRAZIER_HEIGHT = 185;

	private static final int UNLIT_BRAZIER_HEIGHT = 105;
	private static final int BROKEN_BRAZIER_HEIGHT = 135;

	private static final int CART_HEIGHT = 195;
	private static final int PILED_CART_HEIGHT = 252;

	/** The rewards from which the cart is piled higher. */
	private static final int PILED_CART_REWARDS = 50;

	/** The zoom at which a card is drawn at its own size. */
	private static final double NORMAL_ZOOM = 512;

	/** One slow rise and fall. */
	private static final long BOB_MILLIS = 2400;

	private static final double BOB_PIXELS = 3;

	/** The player's height in the game's units. */
	private static final int PLAYER_HEIGHT = 200;

	/** How much of their tile's width on the screen the player takes up. */
	private static final double PLAYER_WIDTH = 0.7;

	private final Client client;
	private final EasyWintertodtConfig config;
	private final ArenaTracker arena;
	private final Countdown countdown;
	private final RelightWindow relight;
	private final PanelPainter painter;
	private FloatModel step;

	/** The time the flashing edge is drawn for. */
	LongSupplier clock = System::currentTimeMillis;
	private Target target;
	private boolean atPlayer;
	private boolean waiting;
	private boolean relighting;
	private FloatModel rewards;
	private int cartHeight;

	/** Where the step's card is moved to, so it covers neither the player nor the tile to stand on. */
	private final CardPlace place = new CardPlace();
	private TileObject placedAt;
	private final StandTile stand;
	private final BarsOverlay bars;

	@Inject
	FloatOverlay(Client client, EasyWintertodtConfig config, PanelPainter painter, ArenaTracker arena,
			Countdown countdown, RelightWindow relight, StandTile stand, BarsOverlay bars)
	{
		this.client = client;
		this.config = config;
		this.painter = painter;
		this.arena = arena;
		this.countdown = countdown;
		this.relight = relight;
		this.stand = stand;
		this.bars = bars;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
		setPriority(PRIORITY_HIGH);
	}

	/**
	 * Sets the card for the current step.
	 *
	 * @param model    the card, or {@code null} for none
	 * @param over     what it hovers over
	 * @param chopping the player is chopping, so the card goes over the roots they are at
	 */
	void setStep(FloatModel model, Target over, boolean chopping)
	{
		step = model;
		target = over;
		atPlayer = chopping;
	}

	/**
	 * Sets whether the last seconds before a round are counted down over the player's brazier.
	 *
	 * @param wanted true between rounds
	 */
	void setCountdown(boolean wanted)
	{
		waiting = wanted;
	}

	/**
	 * Sets whether the time to relight the player's brazier is counted down over it.
	 *
	 * @param wanted true while the player can still go and light it
	 */
	void setRelight(boolean wanted)
	{
		relighting = wanted;
	}

	/**
	 * Sets the card over the reward cart.
	 *
	 * @param owed the rewards owed, or below 0 for no card
	 */
	void setRewards(int owed)
	{
		rewards = owed < 0 ? null : FloatModel.rewards(owed);
		cartHeight = cartHeight(owed);
	}

	/** Takes every card down, and forgets what the step's card hung over. */
	void clear()
	{
		setStep(null, null, false);
		waiting = false;
		relighting = false;
		rewards = null;
		placedAt = null;
		place.reset();
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		painter.setDanger(config.dangerColor());
		painter.setTextStyle(config.textStyle());
		boolean overRoots = target == Target.ROOTS;
		FloatModel out = relighting ? FloatModel.relight(relight.left(System.currentTimeMillis())) : null;
		TileObject outBrazier = out == null ? null : arena.object(Target.MY_BRAZIER);
		boolean stopped = step != null && step.isFlashing() && !config.showPanel();
		if (outBrazier != null)
			draw(graphics, out.toBuilder()
					.flashing(stopped)
					.build(), outBrazier, brazierHeight(outBrazier.getId()), false);

		if (step != null && (outBrazier == null || overRoots))
		{
			TileObject object = overRoots && atPlayer ? arena.nearestRoots() : arena.object(target);
			if (object != placedAt)
				place.reset();

			placedAt = object;
			if (object != null)
				draw(graphics, step.toBuilder()
						.flashing(stopped)
						.build(), object, overRoots ? ROOTS_HEIGHT : brazierHeight(object.getId()), true);
		}

		TileObject brazier = waiting ? arena.object(Target.MY_BRAZIER) : null;
		FloatModel start = FloatModel.start(countdown.left(System.currentTimeMillis()));
		if (brazier != null && start != null)
			draw(graphics, start, brazier, brazierHeight(brazier.getId()), false);

		if (rewards != null && isNear(arena.rewardCart()))
			draw(graphics, rewards, arena.rewardCart(), cartHeight, false);

		return null;
	}

	private void draw(Graphics2D graphics, FloatModel model, TileObject object, int height, boolean yielding)
	{
		if (object == null || object.getPlane() != client.getTopLevelWorldView().getPlane())
			return;

		Point tip = Perspective.localToCanvas(client, object.getLocalLocation(), object.getPlane(),
				height + GAP);
		if (tip == null)
			return;

		long now = System.currentTimeMillis();
		double scale = scale(client);
		double aside = 0;
		if (yielding)
		{
			double width = painter.floatWidth(model, scale) * scale;
			double tall = (PanelPainter.FLOAT_H + PanelPainter.FLOAT_TAIL) * scale;
			Rectangle2D card = new Rectangle2D.Double(tip.getX() - width / 2, tip.getY() - tall, width, tall);
			int left = client.getViewportXOffset();
			aside = place.update(card, keptInSight(), left, left + client.getViewportWidth(), now);
		}

		painter.paintFloat(graphics, model, tip.getX(), tip.getY() - bob(now), scale, aside, clock.getAsLong());
	}

	/** The player, the bars above them and, while they still have to go there, the tile to stand on. */
	List<Rectangle2D> keptInSight()
	{
		List<Rectangle2D> kept = new ArrayList<>();
		Player player = client.getLocalPlayer();
		if (player == null)
			return kept;

		Rectangle2D overhead = bars.box();
		if (overhead != null)
			kept.add(overhead);

		LocalPoint feet = player.getLocalLocation();
		Shape ground = Perspective.getCanvasTilePoly(client, feet);
		Point head = Perspective.localToCanvas(client, feet, client.getTopLevelWorldView().getPlane(), PLAYER_HEIGHT);
		if (ground != null && head != null)
			kept.add(body(ground.getBounds2D(), head.getY()));

		WorldPoint tile = stand.get();
		LocalPoint local = tile == null || tile.equals(player.getWorldLocation()) ? null
				: LocalPoint.fromWorld(client.getTopLevelWorldView(), tile);
		Shape shape = local == null ? null : Perspective.getCanvasTilePoly(client, local);
		if (shape != null)
			kept.add(shape.getBounds2D());

		return kept;
	}

	private boolean isNear(TileObject cart)
	{
		Player player = client.getLocalPlayer();
		return cart != null && player != null
				&& player.getWorldLocation().distanceTo(cart.getWorldLocation()) <= CART_RANGE;
	}

	/**
	 * The size of a card now. The game's zoom grows with the canvas too, so that part is taken out of it first.
	 *
	 * @param client the game
	 * @return the scale
	 */
	static double scale(Client client)
	{
		double canvas = CanvasSize.factor(client);

		return canvas * scale(client.getScale() / canvas);
	}

	/**
	 * The size of a card at a zoom: it grows and shrinks with the scene, but less, so it always stays readable.
	 *
	 * @param zoom the game's zoom on a canvas of the usual size
	 * @return the scale
	 */
	static double scale(double zoom)
	{
		return Math.max(0.85, Math.min(1.4, Math.sqrt(zoom / NORMAL_ZOOM)));
	}

	/**
	 * A box around the player. It is taken from their tile, not from their outline: that one changes with every swing
	 * of the axe, and the card would swing along.
	 *
	 * @param ground the bounds of the player's tile on the screen
	 * @param head   how high on the screen the player reaches
	 * @return the box
	 */
	static Rectangle2D body(Rectangle2D ground, double head)
	{
		double width = ground.getWidth() * PLAYER_WIDTH;
		return new Rectangle2D.Double(ground.getCenterX() - width / 2, head, width,
				Math.max(1, ground.getCenterY() - head));
	}

	/**
	 * How far a card is lifted at a moment, so it looks afloat.
	 *
	 * @param millis the time in milliseconds
	 * @return 0 to {@link #BOB_PIXELS}
	 */
	static double bob(long millis)
	{
		double phase = (double) Math.floorMod(millis, BOB_MILLIS) / BOB_MILLIS;
		return BOB_PIXELS * (0.5 - 0.5 * Math.cos(2 * Math.PI * phase));
	}

	/**
	 * A brazier's height, which is lower without flames.
	 *
	 * @param objectId the brazier's object ID
	 * @return the height in the game's units
	 */
	static int brazierHeight(int objectId)
	{
		if (objectId == WintertodtIds.BRAZIER_UNLIT)
			return UNLIT_BRAZIER_HEIGHT;

		return objectId == WintertodtIds.BRAZIER_BROKEN ? BROKEN_BRAZIER_HEIGHT : BRAZIER_HEIGHT;
	}

	/**
	 * The reward cart's height, which grows once it is piled up.
	 *
	 * @param owed the rewards owed
	 * @return the height in the game's units
	 */
	static int cartHeight(int owed)
	{
		return owed >= PILED_CART_REWARDS ? PILED_CART_HEIGHT : CART_HEIGHT;
	}
}
