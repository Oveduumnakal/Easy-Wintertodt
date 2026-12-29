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

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The round cycle, the last round's points and the warmth value. */
public class PhaseTrackerTest
{
	private final PhaseTracker tracker = new PhaseTracker();

	@Test
	public void phaseComesFromTheWaitAndTheEnergy()
	{
		assertEquals(RoundPhase.WAITING, PhaseTracker.phaseOf(50, -1));
		assertEquals(RoundPhase.WAITING, PhaseTracker.phaseOf(0, 0));
		assertEquals(RoundPhase.ACTIVE, PhaseTracker.phaseOf(0, 3));
		assertEquals(RoundPhase.UNKNOWN, PhaseTracker.phaseOf(0, -1));
	}

	@Test
	public void lastRoundsPointsCountAsZeroUntilTheLabelChanges()
	{
		tracker.update(RoundPhase.WAITING, 612);

		assertEquals(0, tracker.update(RoundPhase.ACTIVE, 612));
		assertTrue(tracker.isRoundStart());
		assertTrue(tracker.sawStart());
		assertEquals(0, tracker.update(RoundPhase.ACTIVE, 612));
		assertFalse(tracker.isRoundStart());
		assertEquals(25, tracker.update(RoundPhase.ACTIVE, 25));
		assertEquals(612, tracker.update(RoundPhase.ACTIVE, 612));
	}

	@Test
	public void joiningARoundKeepsThePoints()
	{
		assertEquals(150, tracker.update(RoundPhase.ACTIVE, 150));
		assertTrue(tracker.isRoundStart());
		assertFalse(tracker.sawStart());
	}

	@Test
	public void unreadableTickDoesNotStartARoundAgain()
	{
		tracker.update(RoundPhase.ACTIVE, 100);

		assertEquals(-1, tracker.update(RoundPhase.UNKNOWN, -1));
		assertEquals(100, tracker.update(RoundPhase.ACTIVE, 100));
		assertFalse(tracker.isRoundStart());
	}

	@Test
	public void unreadablePointsStayUnknownAtTheStart()
	{
		tracker.update(RoundPhase.WAITING, 500);

		assertEquals(-1, tracker.update(RoundPhase.ACTIVE, -1));
		assertEquals(0, tracker.update(RoundPhase.ACTIVE, 500));
	}

	@Test
	public void leftoverPointsAreCaughtWhenTheLabelCannotBeReadBetweenRounds()
	{
		tracker.update(RoundPhase.ACTIVE, 700);
		tracker.update(RoundPhase.WAITING, -1);

		assertEquals(0, tracker.update(RoundPhase.ACTIVE, 700));
	}

	@Test
	public void warmthZeroOutsideARoundIsUnknown()
	{
		assertEquals(-1, SnapshotReader.warmth(0, RoundPhase.WAITING));
		assertEquals(0, SnapshotReader.warmth(0, RoundPhase.ACTIVE));
		assertEquals(52, SnapshotReader.warmth(525, RoundPhase.ACTIVE));
		assertEquals(100, SnapshotReader.warmth(1000, RoundPhase.WAITING));
		assertEquals(-1, SnapshotReader.warmth(-1, RoundPhase.ACTIVE));
		assertEquals(-1, SnapshotReader.warmth(1001, RoundPhase.ACTIVE));
	}

	@Test
	public void gameDisplayIsHiddenOnlyWhenOursCanStandIn()
	{
		RoundSnapshot active = RoundSnapshot.builder()
				.phase(RoundPhase.ACTIVE)
				.points(0)
				.warmth(80)
				.energy(50)
				.build();
		RoundSnapshot noPoints = active.toBuilder()
				.points(-1)
				.build();
		RoundSnapshot noWarmth = active.toBuilder()
				.warmth(-1)
				.build();
		RoundSnapshot noEnergy = active.toBuilder()
				.energy(-1)
				.build();
		RoundSnapshot waiting = noEnergy.toBuilder()
				.phase(RoundPhase.WAITING)
				.secondsToStart(30)
				.build();
		RoundSnapshot outside = active.toBuilder()
				.phase(RoundPhase.OUTSIDE)
				.build();

		assertTrue(GameDisplayHider.isWanted(true, true, active));
		assertTrue(GameDisplayHider.isWanted(true, true, waiting));
		assertFalse(GameDisplayHider.isWanted(false, true, active));
		assertFalse(GameDisplayHider.isWanted(true, false, active));
		assertFalse(GameDisplayHider.isWanted(true, true, noPoints));
		assertFalse(GameDisplayHider.isWanted(true, true, noWarmth));
		assertFalse(GameDisplayHider.isWanted(true, true, noEnergy));
		assertFalse(GameDisplayHider.isWanted(true, true, outside));
	}

	/** The display reloads around a round's start, so it cannot be read for a moment but must not flash up. */
	@Test
	public void displayStaysHiddenThroughAShortGap()
	{
		GameDisplayHider hider = new GameDisplayHider(null, null);
		RoundSnapshot gap = Snapshots.active()
				.toBuilder()
				.points(-1)
				.energy(-1)
				.build();
		hider.update(true, true, gap);
		assertFalse(hider.isHiding());

		hider.update(true, true, Snapshots.active());
		for (int i = 0; i < GameDisplayHider.GRACE_TICKS; i++)
		{
			hider.update(true, true, gap);
			assertTrue(hider.isHiding());
		}

		hider.update(true, true, gap);
		assertFalse(hider.isHiding());

		hider.update(true, true, Snapshots.active());
		hider.update(false, true, gap);
		assertFalse(hider.isHiding());
	}
}
