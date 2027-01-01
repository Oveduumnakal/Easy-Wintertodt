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

import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/** The plugin's settings. */
@ConfigGroup(EasyWintertodtConfig.GROUP)
public interface EasyWintertodtConfig extends Config
{
	/** The config group every setting is stored under. */
	String GROUP = "easywintertodt";

	/** The next-step highlight and the panel. */
	@ConfigSection(
		name = "Guidance",
		description = "The next-step highlight and the panel.",
		position = 0
	)
	String guidanceSection = "guidance";

	/** Other players. */
	@ConfigSection(
		name = "Crowd",
		description = "Other players in the Wintertodt area.",
		position = 1
	)
	String crowdSection = "crowd";

	/** The game's own Wintertodt display. */
	@ConfigSection(
		name = "Game display",
		description = "The game's own Wintertodt display.",
		position = 2
	)
	String gameDisplaySection = "gameDisplay";

	/** Tools and potions. */
	@ConfigSection(
		name = "Supplies",
		description = "Tools and rejuvenation potions.",
		position = 3
	)
	String suppliesSection = "supplies";

	/** Braziers, pyromancers and warmth. */
	@ConfigSection(
		name = "Cues",
		description = "Braziers, pyromancers and warmth.",
		position = 4
	)
	String cuesSection = "cues";

	/** The plugin's sounds and the notification. */
	@ConfigSection(
		name = "Sounds",
		description = "The plugin's sounds and the RuneLite notification.",
		position = 5
	)
	String soundsSection = "sounds";

	@ConfigItem(
		keyName = "goal",
		name = "Goal",
		description = "500, then burn: fletch just enough for 500 points, then burn plain roots.<br>"
				+ "Keep fletching: fletch every root for more points and rewards.<br>"
				+ "Never fletch: burn plain roots only.<br>"
				+ "You do not need a knife.",
		position = 0,
		section = guidanceSection
	)
	default Goal goal()
	{
		return Goal.REWARD_THEN_BURN;
	}

	@ConfigItem(
		keyName = "highlightNextStep",
		name = "Highlight next step",
		description = "Outline what to click next, in the arena and in your bag.<br>"
				+ "An arrow points to it while it is out of view, "
				+ "and the inventory tab is outlined while the bag is closed.",
		position = 1,
		section = guidanceSection
	)
	default boolean highlightNextStep()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPanel",
		name = "Show panel",
		description = "Show the card with the step, your points, warmth and the Wintertodt's energy.<br>"
				+ "Hold Alt to move it, or drag its edge to resize it.",
		position = 2,
		section = guidanceSection
	)
	default boolean showPanel()
	{
		return true;
	}

	@ConfigItem(
		keyName = "barsPosition",
		name = "Bars position",
		description = "Where the warmth and time bars are shown.<br>"
				+ "UI: on the panel.<br>"
				+ "Overhead: above your head, and the game's orange warmth bar is hidden there.",
		position = 3,
		section = guidanceSection
	)
	default BarsPosition barsPosition()
	{
		return BarsPosition.UI;
	}

	@ConfigItem(
		keyName = "textStyle",
		name = "Text style",
		description = "The letters on the panel and the floating cards.<br>"
				+ "Smooth: the plugin's own font.<br>"
				+ "Game font: RuneScape's letters, which stay sharp when Stretched Mode or your screen "
				+ "enlarges the game.",
		position = 4,
		section = guidanceSection
	)
	default TextStyle textStyle()
	{
		return TextStyle.SMOOTH;
	}

	@ConfigItem(
		keyName = "glowSpeed",
		name = "Glow speed",
		description = "How fast the highlight glows.<br>"
				+ "Low warmth glows faster.<br>"
				+ "Solid does not glow.",
		position = 5,
		section = guidanceSection
	)
	default GlowSpeed glowSpeed()
	{
		return GlowSpeed.SLOW;
	}

	@Alpha
	@ConfigItem(
		keyName = "highlightColor",
		name = "Highlight colour",
		description = "Colour of the next-step outline.<br>"
				+ "Heal stays blue, and low warmth has its own colour.",
		position = 6,
		section = guidanceSection
	)
	default Color highlightColor()
	{
		return new Color(255, 176, 64);
	}

	@ConfigItem(
		keyName = "dangerColor",
		name = "Danger colour",
		description = "Colour of low warmth and of a missing potion, on the panel and in the arena.",
		position = 7,
		section = guidanceSection
	)
	default Color dangerColor()
	{
		return HighlightState.DANGER;
	}

	@Range(min = 1, max = 12)
	@Units(Units.PIXELS)
	@ConfigItem(
		keyName = "outlineWidth",
		name = "Outline width",
		description = "How thick the next-step outline is, in the arena and in your bag.<br>"
				+ "In the bag it stops at 6, so it does not cover the next item.",
		position = 8,
		section = guidanceSection
	)
	default int outlineWidth()
	{
		return 3;
	}

	@ConfigItem(
		keyName = "floatingCount",
		name = "Floating count",
		description = "Show how many are left on a small card hovering over the roots or the brazier,<br>"
				+ "and count down over your brazier: the last 5 seconds before a round,<br>"
				+ "and the 2.4 seconds you have to relight it for the points.",
		position = 9,
		section = guidanceSection
	)
	default boolean floatingCount()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showRewards",
		name = "Show rewards owed",
		description = "Show the rewards you are owed over the reward cart in the camp, "
				+ "and in a box next to the panel between rounds.",
		position = 10,
		section = guidanceSection
	)
	default boolean showRewards()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showStandTile",
		name = "Show where to stand",
		description = "Outline the tile where snowfall and a breaking brazier are least likely to hit you, "
				+ "for what you are doing now.",
		position = 11,
		section = guidanceSection
	)
	default boolean showStandTile()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hidePlayers",
		name = "Hide other players",
		description = "Stop drawing every other player and their pets while you are in the Wintertodt area.",
		position = 0,
		section = crowdSection
	)
	default boolean hidePlayers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "keepFriendsVisible",
		name = "Keep friends and clan visible",
		description = "Keep drawing friends, friends chat members, clan members and their pets "
				+ "while other players are hidden.",
		position = 1,
		section = crowdSection
	)
	default boolean keepFriendsVisible()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideGameDisplay",
		name = "Hide the game's display",
		description = "Hide the game's brazier circle, warmth bar and energy bar while our panel is showing.<br>"
				+ "They come back by themselves if the panel cannot read them.",
		position = 0,
		section = gameDisplaySection
	)
	default boolean hideGameDisplay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightSupplies",
		name = "Highlight missing supplies",
		description = "Outline the crates, sprouting roots and bag items you still need.",
		position = 0,
		section = suppliesSection
	)
	default boolean highlightSupplies()
	{
		return true;
	}

	@Range(min = 0, max = 28)
	@ConfigItem(
		keyName = "dosesWanted",
		name = "Doses wanted",
		description = "Rejuvenation potion doses to carry into a round.<br>"
				+ "Fewer count as a missing supply.<br>"
				+ "0 asks for no potion and gives no no-potion warning.<br>"
				+ "Low warmth, or healing a downed pyromancer, can still send you for one.<br>"
				+ "So can being cold between rounds with nothing to drink or eat.",
		position = 1,
		section = suppliesSection
	)
	default int dosesWanted()
	{
		return 4;
	}

	@ConfigItem(
		keyName = "needHammer",
		name = "Need a hammer",
		description = "Count a hammer as a tool you need, to repair braziers.",
		position = 2,
		section = suppliesSection
	)
	default boolean needHammer()
	{
		return true;
	}

	@ConfigItem(
		keyName = "brazierCues",
		name = "Relight and repair",
		description = "Suggest relighting or repairing your brazier, and fetching the tool for it.<br>"
				+ "Off waits for someone else to do it, and asks for no hammer or tinderbox.",
		position = 0,
		section = cuesSection
	)
	default boolean brazierCues()
	{
		return true;
	}

	@ConfigItem(
		keyName = "healCue",
		name = "Pyromancer heal",
		description = "Suggest healing the downed pyromancer in your corner when you carry a dose.",
		position = 1,
		section = cuesSection
	)
	default boolean healCue()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPyromancerHealth",
		name = "Pyromancer health",
		description = "Show the health of the nearest pyromancer on a bar above her during a round.<br>"
				+ "The game's own bar over her is hidden between rounds.",
		position = 2,
		section = cuesSection
	)
	default boolean showPyromancerHealth()
	{
		return true;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "lowWarmth",
		name = "Low-warmth level",
		description = "You are told to drink when your warmth is below this.<br>"
				+ "0 works it out from your Firemaking level, warm clothing and the lit braziers.",
		position = 3,
		section = cuesSection
	)
	default int lowWarmth()
	{
		return 0;
	}

	@ConfigItem(
		keyName = "soundLevel",
		name = "Sounds",
		description = "All plays every sound.<br>"
				+ "Important only drops the idle sound.<br>"
				+ "Off plays none, but the RuneLite notification below is still sent if you switched it on.",
		position = 0,
		section = soundsSection
	)
	default SoundLevel soundLevel()
	{
		return SoundLevel.ALL;
	}

	@Range(min = 0, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "volume",
		name = "Volume",
		description = "Volume of the plugin's sounds.",
		position = 1,
		section = soundsSection
	)
	default int volume()
	{
		return 60;
	}

	@Range(min = 0, max = 30)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "roundStartSeconds",
		name = "Round-start warning",
		description = "Play a sound this long before the next round starts.<br>"
				+ "0 turns it off.",
		position = 2,
		section = soundsSection
	)
	default int roundStartSeconds()
	{
		return 5;
	}

	@Range(min = 4, max = 20)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "idleTicks",
		name = "Idle delay",
		description = "Game ticks of doing nothing before the idle sound.<br>"
				+ "A tick is 0.6 seconds.<br>"
				+ "Interrupted fletching and feeding sound at once, as does running out of roots or bag space.",
		position = 3,
		section = soundsSection
	)
	default int idleTicks()
	{
		return 5;
	}

	@ConfigItem(
		keyName = "notification",
		name = "RuneLite notification",
		description = "Also send a RuneLite notification for each cue, for a screen flash or pop-up.<br>"
				+ "It follows the sound choice above, but is still sent when sounds are Off.<br>"
				+ "It makes no sound of its own, and is sent while the game is focused too.",
		position = 4,
		section = soundsSection
	)
	default Notification notification()
	{
		return Notification.OFF;
	}
}
