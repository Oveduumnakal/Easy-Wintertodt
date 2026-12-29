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
package com.oveduumnakal.wintertodtmass;

import java.util.Collections;
import java.util.EnumSet;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** One sound per tick, and what each sound level keeps. */
public class AlertPickerTest
{
	@Test
	public void theMostImportantWins()
	{
		assertEquals(AlertCause.LOW_WARMTH,
			AlertPicker.pick(EnumSet.allOf(AlertCause.class), SoundLevel.ALL));
		assertEquals(AlertCause.FLETCHED_ENOUGH,
			AlertPicker.pick(EnumSet.of(AlertCause.IDLE, AlertCause.FLETCHED_ENOUGH), SoundLevel.ALL));
	}

	@Test
	public void importantOnlyDropsJustTheIdleSound()
	{
		assertNull(AlertPicker.pick(EnumSet.of(AlertCause.IDLE), SoundLevel.IMPORTANT));
		assertEquals(AlertCause.ROUND_START,
			AlertPicker.pick(EnumSet.of(AlertCause.IDLE, AlertCause.ROUND_START), SoundLevel.IMPORTANT));
	}

	@Test
	public void offAndNothingDueAreSilent()
	{
		assertNull(AlertPicker.pick(EnumSet.allOf(AlertCause.class), SoundLevel.OFF));
		assertNull(AlertPicker.pick(Collections.emptySet(), SoundLevel.ALL));
	}

	@Test
	public void causesAreListedInTheOrderOfTheirSounds()
	{
		Alert previous = Alert.DANGER;
		for (AlertCause cause : AlertCause.values())
		{
			assertEquals(true, cause.alert()
				.compareTo(previous) >= 0);
			previous = cause.alert();
		}
	}
}
