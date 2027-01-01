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
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Test;

import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Notification;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * That what RuneLite stores for the player stays the same from one release to the next: the config group, every
 * setting's key, type and default, and the names of every enum used as a setting. A renamed key or enum constant
 * silently puts the player's choice back to the default.
 *
 * <p>The record is {@code src/test/resources/com/oveduumnakal/easywintertodt/persisted-schema.snapshot}. After adding a
 * setting, or changing one on purpose, write it anew and commit it:
 *
 * <pre>
 * ./gradlew test --tests '*PersistedSchemaTest' -PupdateSchema
 * </pre>
 *
 * <p>A pull request that changes the file needs a {@code Schema-Change:} line in its body. A value stored by hand
 * through {@code ConfigManager} is not seen here and has to be added to {@link #current()}.
 */
public class PersistedSchemaTest
{
	private static final String NAME = "persisted-schema.snapshot";

	private static final Path FILE = Paths.get("src/test/resources/com/oveduumnakal/easywintertodt", NAME);

	@Test
	public void whatIsStoredForThePlayerIsUnchanged() throws Exception
	{
		List<String> current = current();
		if (Boolean.getBoolean("updateSchema"))
			Files.write(FILE, current, StandardCharsets.UTF_8);

		List<String> recorded = recorded();
		List<String> lost = missing(recorded, current);
		assertTrue("A player's choice would be lost: these stored settings changed or are gone: " + lost
				+ ". Keep the old key, type, default and enum names. If it is on purpose, see PersistedSchemaTest.",
				lost.isEmpty());

		List<String> added = missing(current, recorded);
		assertTrue("Not yet in " + NAME + ": " + added
				+ ". Run ./gradlew test --tests '*PersistedSchemaTest' -PupdateSchema and commit the file.",
				added.isEmpty());
	}

	/** The lines of the first list that the second does not have. */
	private static List<String> missing(List<String> from, List<String> in)
	{
		return from.stream()
				.filter(line -> !in.contains(line))
				.collect(Collectors.toList());
	}

	private static List<String> recorded() throws IOException
	{
		try (InputStream stream = PersistedSchemaTest.class.getResourceAsStream(NAME))
		{
			if (Boolean.getBoolean("updateSchema"))
				return Files.readAllLines(FILE, StandardCharsets.UTF_8);

			assertNotNull(NAME + " is missing; see PersistedSchemaTest", stream);

			return Arrays.stream(new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("\\R"))
					.collect(Collectors.toList());
		}
	}

	private static List<String> current() throws ReflectiveOperationException
	{
		EasyWintertodtConfig defaults = new EasyWintertodtConfig()
		{
		};
		List<String> settings = new ArrayList<>();
		Set<String> constants = new LinkedHashSet<>();
		for (Method setting : EasyWintertodtConfig.class.getMethods())
		{
			ConfigItem item = setting.getAnnotation(ConfigItem.class);
			if (item == null)
				continue;

			Class<?> type = setting.getReturnType();
			settings.add("setting " + item.keyName() + " " + type.getSimpleName() + " "
					+ written(setting.invoke(defaults)));
			if (type.isEnum())
				for (Object constant : type.getEnumConstants())
					constants.add("enum " + type.getSimpleName() + " " + ((Enum<?>) constant).name());
		}

		List<String> lines = new ArrayList<>();
		lines.add("group " + EasyWintertodtConfig.class.getAnnotation(ConfigGroup.class)
				.value());
		settings.stream()
				.sorted()
				.forEach(lines::add);
		constants.stream()
				.sorted()
				.forEach(lines::add);

		return lines;
	}

	/** A default in words that do not change with RuneLite's version. */
	private static String written(Object value)
	{
		if (value instanceof Color)
			return String.format("#%08x", ((Color) value).getRGB());

		if (value instanceof Notification)
			return ((Notification) value).isEnabled() ? "on" : "off";

		if (value instanceof Enum)
			return ((Enum<?>) value).name();

		return String.valueOf(value);
	}
}
