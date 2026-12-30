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

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.junit.Test;

import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * That the settings' tooltips are easy to read. RuneLite shows them as HTML, where only a {@code br} tag starts a line
 * and a line feed is no more than a space.
 */
public class TooltipTest
{
	private static final int WIDEST = 120;

	@Test
	public void everySentenceStartsOnItsOwnLineAndNoLineIsTooLong()
	{
		int checked = 0;
		for (Method setting : EasyWintertodtConfig.class.getMethods())
		{
			ConfigItem item = setting.getAnnotation(ConfigItem.class);
			if (item == null)
				continue;

			checked++;
			check(item.name(), item.description());
		}

		assertTrue("settings found: " + checked, checked > 20);
	}

	@Test
	public void theSectionsToo()
	{
		int checked = 0;
		for (Field section : EasyWintertodtConfig.class.getFields())
		{
			ConfigSection about = section.getAnnotation(ConfigSection.class);
			if (about == null)
				continue;

			checked++;
			check(about.name(), about.description());
		}

		assertTrue("sections found: " + checked, checked >= 5);
	}

	private static void check(String name, String description)
	{
		assertFalse(name + " has a line feed, which does not show", description.contains("\n"));
		for (String line : description.split("<br>"))
		{
			assertFalse(name + ": " + line, line.contains(". "));
			assertTrue(name + ": " + line, line.length() <= WIDEST);
			assertTrue(name + " has a stray space: " + line, line.equals(line.trim()) && !line.isEmpty());
		}
	}
}
