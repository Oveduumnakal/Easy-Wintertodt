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

/**
 * Turns chat messages, animations, movement and bag changes into one activity a tick, and says when an action was
 * interrupted. A tick's events arrive first; {@link #tick} then settles it. The model counts its own ticks, so events
 * belong to the tick that has not been settled yet.
 */
final class ActivityModel
{
	/**
	 * Ticks an action is kept after the last sign of it, so the gap between two feeds or fletches is not idle.
	 * Unconfirmed in game.
	 */
	static final int GRACE_TICKS = 3;

	/**
	 * The most ticks fletching goes without a new kindling. A root takes 3 with the fletching knife and 4 with a knife,
	 * and clicking again halfway starts it over: 6 was the longest seen in game.
	 */
	static final int STALL_TICKS = 6;

	private Activity activity = Activity.IDLE;

	/** The last tick settled. */
	private int now;

	/** The tick of the last sign of the current action. */
	private int evidenceTick;

	/** Animations up to this tick are left over from an action that has ended. */
	private int ignoreUntilTick;

	/** The ticks since the last sign of an action that ran out on this tick. */
	private int lapsedTicks;

	private boolean pendingInterrupt;
	private boolean interrupted;

	/** The last tick on which fletching began, made a kindling or was done walking. */
	private int fletchedTick;

	/** The last tick ended with the player fletching. */
	private boolean fletching;

	/** Fletching came to nothing, and its animation is still playing. */
	private boolean stalled;

	private int roots;
	private int kindling;
	private int freeSlots;
	private int unfinishedPotions;
	private int doses;
	private boolean bagKnown;

	/**
	 * A game message.
	 *
	 * @param message the message without tags
	 */
	void message(String message)
	{
		int upcoming = now + 1;
		if (message.startsWith(WintertodtIds.CHAT_FLETCH))
		{
			stalled = false;
			set(upcoming, Activity.FLETCHING);
			return;
		}

		if (message.startsWith(WintertodtIds.CHAT_COLD) || message.startsWith(WintertodtIds.CHAT_SNOWFALL)
				|| message.startsWith(WintertodtIds.CHAT_SHRAPNEL))
		{
			if (activity != Activity.CHOPPING)
				interrupt(upcoming);

			return;
		}

		if (message.startsWith(WintertodtIds.CHAT_NO_ROOTS) || message.startsWith(WintertodtIds.CHAT_BAG_FULL))
		{
			interrupt(upcoming);
			return;
		}

		if (message.startsWith(WintertodtIds.CHAT_BRAZIER_OUT))
		{
			if (activity == Activity.FEEDING)
				interrupt(upcoming);

			return;
		}

		if (message.startsWith(WintertodtIds.CHAT_FIXED) || message.startsWith(WintertodtIds.CHAT_LIT))
			finish(upcoming);
	}

	/**
	 * The local player started an animation.
	 *
	 * @param shown what the animation means, or {@code null}
	 */
	void animation(Activity shown)
	{
		int upcoming = now + 1;
		if (shown != null && upcoming >= ignoreUntilTick && !isPickup(shown))
		{
			stalled = false;
			set(upcoming, shown);
		}
	}

	/**
	 * Settles one game tick.
	 *
	 * @param current       what the animation playing now means, or {@code null}
	 * @param moved         whether the player is on another spot than last tick
	 * @param nowRoots      roots in the bag
	 * @param nowKindling   kindling in the bag
	 * @param nowFreeSlots  empty slots in the bag
	 * @param nowUnfinished unfinished potions in the bag
	 * @param nowDoses      potion doses in the bag
	 */
	void tick(Activity current, boolean moved, int nowRoots, int nowKindling, int nowFreeSlots, int nowUnfinished,
			int nowDoses)
	{
		now++;
		lapsedTicks = 0;
		boolean mixed = false;
		boolean pickup = isPickup(current);
		boolean made = nowKindling > kindling;
		stalled &= current == Activity.FLETCHING;
		if (bagKnown)
		{
			boolean drank = nowDoses < doses && (activity == Activity.CHOPPING || activity == Activity.FLETCHING
					|| activity == Activity.FEEDING);
			if (drank || ranOut(nowRoots, nowKindling, nowFreeSlots))
				interrupt(now);

			mixed = nowUnfinished < unfinishedPotions && nowDoses > doses;
		}

		roots = nowRoots;
		kindling = nowKindling;
		freeSlots = nowFreeSlots;
		unfinishedPotions = nowUnfinished;
		doses = nowDoses;
		bagKnown = true;

		if (mixed)
			set(now, Activity.MIXING);
		else if (current != null && now > ignoreUntilTick && !pickup && !stalled)
			set(now, current);
		else if (moved)
			activity = Activity.MOVING;
		else if (activity == Activity.MOVING || now - evidenceTick > GRACE_TICKS)
			lapse();

		watchFletching(made || moved);
		interrupted = pendingInterrupt;
		pendingInterrupt = false;
	}

	/**
	 * What the player is doing, as of the last {@link #tick}.
	 *
	 * @return the activity
	 */
	Activity activity()
	{
		return activity;
	}

	/**
	 * How long an action that ran out by itself on the last {@link #tick} had shown no sign.
	 *
	 * @return the ticks, or 0 when none ran out on that tick
	 */
	int lapsedTicks()
	{
		return lapsedTicks;
	}

	/**
	 * Whether an action was cut short on the last {@link #tick}.
	 *
	 * @return true for that one tick
	 */
	boolean isInterrupted()
	{
		return interrupted;
	}

	/** Forgets everything. */
	void reset()
	{
		activity = Activity.IDLE;
		now = 0;
		evidenceTick = 0;
		ignoreUntilTick = 0;
		lapsedTicks = 0;
		pendingInterrupt = false;
		interrupted = false;
		fletchedTick = 0;
		fletching = false;
		stalled = false;
		bagKnown = false;
	}

	/**
	 * Ends fletching that makes nothing. A hit that lands just before the click takes effect cancels the fletching,
	 * but its animation plays on for several ticks.
	 */
	private void watchFletching(boolean progress)
	{
		boolean going = fletching;
		fletching = activity == Activity.FLETCHING;
		if (!fletching || !going || progress)
		{
			fletchedTick = now;
		}
		else if (now - fletchedTick > STALL_TICKS)
		{
			interrupt(now);
			fletching = false;
			stalled = true;
		}
	}

	/** The feeding animation with nothing to feed is only the player taking something, such as from a crate. */
	private boolean isPickup(Activity shown)
	{
		return shown == Activity.FEEDING && bagKnown && roots + kindling == 0;
	}

	private boolean ranOut(int nowRoots, int nowKindling, int nowFreeSlots)
	{
		if (activity == Activity.CHOPPING)
			return nowFreeSlots == 0 && freeSlots > 0;

		if (activity == Activity.FLETCHING)
			return nowRoots == 0 && roots > 0;

		if (activity == Activity.FEEDING)
			return nowRoots + nowKindling == 0 && roots + kindling > 0;

		return false;
	}

	private void set(int tick, Activity next)
	{
		activity = next;
		evidenceTick = tick;
	}

	/** Turns idle once an action has shown no sign for long enough, or once the walking stops. */
	private void lapse()
	{
		if (activity != Activity.MOVING && activity != Activity.IDLE)
			lapsedTicks = now - evidenceTick;

		activity = Activity.IDLE;
	}

	/** Ends a real action and flags it; does nothing while idle or walking. */
	private void interrupt(int tick)
	{
		if (activity == Activity.IDLE || activity == Activity.MOVING)
			return;

		pendingInterrupt = true;
		finish(tick);
	}

	/** Ends the current action without flagging it. Its animation may still play for a tick. */
	private void finish(int tick)
	{
		activity = Activity.IDLE;
		ignoreUntilTick = tick + 1;
	}
}
