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

import javax.inject.Inject;
import javax.inject.Singleton;

import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.wintertodt.WintertodtConfig;
import net.runelite.client.plugins.wintertodt.WintertodtPlugin;
import net.runelite.client.plugins.wintertodt.config.WintertodtNotifyDamage;

/**
 * Says once, in the chat box, that RuneLite's own Wintertodt plugin is on too, so the player does not wonder about two
 * displays and double alerts. It only reads that plugin's settings. Client thread only.
 */
@Singleton
class OverlapNote
{
	/** The key that says the note has been shown. */
	static final String SHOWN_KEY = "overlapNoteShown";

	/** The note. */
	static final String MESSAGE = "Easy Wintertodt: RuneLite's Wintertodt plugin is on too, so both show and "
			+ "sound for the same things. You can turn off its overlay and notifications in its settings.";

	private final EasyWintertodtConfig config;
	private final ConfigManager configManager;
	private final PluginManager pluginManager;
	private final ChatMessageManager chat;

	/** This visit has been looked at. */
	private boolean checked;

	@Inject
	OverlapNote(EasyWintertodtConfig config, ConfigManager configManager, PluginManager pluginManager,
			ChatMessageManager chat)
	{
		this.config = config;
		this.configManager = configManager;
		this.pluginManager = pluginManager;
		this.chat = chat;
	}

	/** Call each tick in the Wintertodt area; only the first of a visit does anything. */
	void visit()
	{
		if (checked)
			return;

		checked = true;
		if (config.overlapNoteShown() || !isOtherOn())
			return;

		chat.queue(QueuedMessage.builder()
				.type(ChatMessageType.CONSOLE)
				.runeLiteFormattedMessage(MESSAGE)
				.build());
		configManager.setConfiguration(EasyWintertodtConfig.GROUP, SHOWN_KEY, true);
	}

	/** The player left the area, so the next visit is looked at again. */
	void leave()
	{
		checked = false;
	}

	/** Whether RuneLite's Wintertodt plugin is running with its overlay or any of its notifications on. */
	private boolean isOtherOn()
	{
		boolean running = pluginManager.getPlugins()
				.stream()
				.anyMatch(plugin -> plugin instanceof WintertodtPlugin && pluginManager.isPluginActive(plugin));
		if (!running)
			return false;

		WintertodtConfig other = configManager.getConfig(WintertodtConfig.class);
		return other.showOverlay()
				|| other.roundNotification() > 0
				|| other.notifyCold() != WintertodtNotifyDamage.OFF
				|| other.notifySnowfall() != WintertodtNotifyDamage.OFF
				|| other.notifyBrazierDamage() != WintertodtNotifyDamage.OFF
				|| other.notifyFullInv()
				|| other.notifyEmptyInv()
				|| other.notifyBrazierOut();
	}
}
