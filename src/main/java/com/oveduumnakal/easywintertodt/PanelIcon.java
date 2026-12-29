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

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

import lombok.extern.slf4j.Slf4j;

/** The pictures on the panel and the floating cards, drawn for this plugin after the game's items. */
@Slf4j
enum PanelIcon
{
	/** No picture. */
	NONE,

	/** Bruma roots. */
	ROOT,

	/** Bruma kindling. */
	KINDLING,

	/** A rejuvenation potion. */
	POTION,

	/** Food. */
	FOOD,

	/** A knife. */
	KNIFE,

	/** An axe. */
	AXE,

	/** A hammer. */
	HAMMER,

	/** A tinderbox. */
	TINDERBOX,

	/** A supply crate, for the rewards owed. */
	REWARD;

	/** Reads every picture there is. One that cannot be read is left out, and nothing is drawn in its place. */
	static Map<PanelIcon, BufferedImage> pictures()
	{
		Map<PanelIcon, BufferedImage> pictures = new EnumMap<>(PanelIcon.class);
		for (PanelIcon icon : values())
		{
			String name = icon.name().toLowerCase(Locale.ROOT);
			BufferedImage picture = icon == NONE ? null : read("icons/" + name + ".png");
			if (picture != null)
				pictures.put(icon, picture);
		}

		return pictures;
	}

	private static BufferedImage read(String resource)
	{
		try (InputStream in = PanelIcon.class.getResourceAsStream(resource))
		{
			if (in != null)
				return ImageIO.read(in);

			log.debug("Missing picture {}", resource);
		}
		catch (IOException e)
		{
			log.debug("Could not read picture {}", resource, e);
		}

		return null;
	}
}
