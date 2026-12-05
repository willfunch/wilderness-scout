package com.wildernessscout;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Notification;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup("wildernessscout")
public interface WildernessScoutConfig extends Config
{
	@ConfigSection(
		name = "Tracking",
		description = "Configure how proximity distances are anchored",
		position = 0
	)
	String trackingSection = "trackingSection";

	@ConfigSection(
		name = "Player Filtering",
		description = "Ignore friendly players for both alarms and activity tracking",
		position = 1
	)
	String filteringSection = "filteringSection";

	@ConfigSection(
		name = "Escalating Alarm",
		description = "Configure distance thresholds, colors, and alerts for each threat tier",
		position = 2
	)
	String alarmSection = "alarmSection";

	@ConfigSection(
		name = "Activity Tracker",
		description = "Configure rolling-window or full-session player activity tracking",
		position = 3
	)
	String hotnessSection = "hotnessSection";

	@ConfigSection(
		name = "Overlay Display",
		description = "Choose which lines appear in the Wilderness Scout HUD panel",
		position = 4
	)
	String overlaySection = "overlaySection";

	// --- Tracking ---

	@ConfigItem(
		keyName = "anchorMode",
		name = "Tracking Mode",
		description = "Measure distances from the nearest detected Wilderness boss cave entrance, or from the scout's tile",
		section = trackingSection,
		position = 0
	)
	default AnchorMode anchorMode()
	{
		return AnchorMode.AUTO_BOSS_ENTRANCE;
	}

	// --- Player Filtering ---

	@ConfigItem(
		keyName = "ignoreFriends",
		name = "Ignore Friends",
		description = "Ignore players on your Friends list for both alarms and activity tracking",
		section = filteringSection,
		position = 0
	)
	default boolean ignoreFriends()
	{
		return true;
	}

	@ConfigItem(
		keyName = "ignoreClan",
		name = "Ignore Clan Chat",
		description = "Ignore players in your Clan Chat for both alarms and activity tracking",
		section = filteringSection,
		position = 1
	)
	default boolean ignoreClan()
	{
		return true;
	}

	@ConfigItem(
		keyName = "ignoreFriendsChat",
		name = "Ignore Friends Chat",
		description = "Ignore players in your Friends Chat for both alarms and activity tracking",
		section = filteringSection,
		position = 2
	)
	default boolean ignoreFriendsChat()
	{
		return true;
	}

	// --- Escalating Alarm ---

	@Range(min = 1, max = 30)
	@Units(" tiles")
	@ConfigItem(
		keyName = "lowRadius",
		name = "Low Alarm Radius",
		description = "Subtle border alert when a player is outside spell range (11+ tiles up to this distance from anchor)",
		section = alarmSection,
		position = 0
	)
	default int lowRadius()
	{
		return 18;
	}

	@Range(min = 1, max = 30)
	@Units(" tiles")
	@ConfigItem(
		keyName = "mediumRadius",
		name = "Medium Alarm Radius",
		description = "Pulsing orange warning when a player enters spell cast range (default 10 tiles or closer)",
		section = alarmSection,
		position = 1
	)
	default int mediumRadius()
	{
		return 10;
	}

	@Range(min = 1, max = 30)
	@Units(" tiles")
	@ConfigItem(
		keyName = "highRadius",
		name = "High Alarm Radius",
		description = "Full-scale strobe alarm when a player is right next to the boss entrance (default 3 tiles or closer)",
		section = alarmSection,
		position = 2
	)
	default int highRadius()
	{
		return 3;
	}

	@Alpha
	@ConfigItem(
		keyName = "lowColor",
		name = "Low Tier Color",
		description = "Border glow color for Low tier alerts",
		section = alarmSection,
		position = 3
	)
	default Color lowColor()
	{
		return new Color(255, 220, 80, 110);
	}

	@Alpha
	@ConfigItem(
		keyName = "mediumColor",
		name = "Medium Tier Color",
		description = "Pulsing tint color for Medium tier alerts",
		section = alarmSection,
		position = 4
	)
	default Color mediumColor()
	{
		return new Color(255, 140, 0, 100);
	}

	@Alpha
	@ConfigItem(
		keyName = "highColor",
		name = "High Tier Color",
		description = "Strobe color for High tier danger alerts",
		section = alarmSection,
		position = 5
	)
	default Color highColor()
	{
		return new Color(255, 25, 25, 150);
	}

	@ConfigItem(
		keyName = "highTierNotification",
		name = "High Tier Notification",
		description = "Send a RuneLite notification when a player enters the High alarm radius",
		section = alarmSection,
		position = 6
	)
	default Notification highTierNotification()
	{
		return Notification.ON;
	}

	@ConfigItem(
		keyName = "highTierSound",
		name = "High Tier Sound",
		description = "Play an in-game alert sound when a player enters the High alarm radius",
		section = alarmSection,
		position = 7
	)
	default boolean highTierSound()
	{
		return true;
	}

	@Range(min = 1, max = 60)
	@Units(Units.SECONDS)
	@ConfigItem(
		keyName = "highTierAlertCooldownSeconds",
		name = "High Alert Cooldown",
		description = "Minimum seconds between repeated High tier sound/notification alerts",
		section = alarmSection,
		position = 8
	)
	default int highTierAlertCooldownSeconds()
	{
		return 5;
	}

	// --- Activity Tracker ---

	@ConfigItem(
		keyName = "hotnessTrackTier",
		name = "Activity Tracking Tier",
		description = "Minimum alarm tier required for a player to count toward activity (defaults to High/Danger only so edge passersby are ignored)",
		section = hotnessSection,
		position = 0
	)
	default HotnessTrackTier hotnessTrackTier()
	{
		return HotnessTrackTier.HIGH_ONLY;
	}

	@ConfigItem(
		keyName = "hotnessWindowMode",
		name = "Activity Timeframe",
		description = "Calculate average encounter time and activity over a Rolling Window or the Full Session",
		section = hotnessSection,
		position = 1
	)
	default HotnessWindowMode hotnessWindowMode()
	{
		return HotnessWindowMode.ROLLING_WINDOW;
	}

	@Range(min = 5, max = 240)
	@Units(Units.MINUTES)
	@ConfigItem(
		keyName = "rollingWindowMinutes",
		name = "Rolling Window",
		description = "Rolling time window used when Activity Timeframe is set to Rolling Window",
		section = hotnessSection,
		position = 2
	)
	default int rollingWindowMinutes()
	{
		return 60;
	}

	@Range(min = 1, max = 120)
	@Units(Units.MINUTES)
	@ConfigItem(
		keyName = "hotThresholdMinutes",
		name = "Hot Threshold",
		description = "Area is marked HOT (red) if average time between players is faster than this many minutes",
		section = hotnessSection,
		position = 3
	)
	default int hotThresholdMinutes()
	{
		return 10;
	}

	@Range(min = 2, max = 240)
	@Units(Units.MINUTES)
	@ConfigItem(
		keyName = "quietThresholdMinutes",
		name = "Quiet Threshold",
		description = "Area is marked QUIET (green) if average time between players exceeds this many minutes (between Hot and Quiet is Busy)",
		section = hotnessSection,
		position = 4
	)
	default int quietThresholdMinutes()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "resetOnWorldHop",
		name = "Reset on World Hop",
		description = "Automatically reset activity stats when hopping worlds",
		section = hotnessSection,
		position = 5
	)
	default boolean resetOnWorldHop()
	{
		return true;
	}

	@ConfigItem(
		keyName = "resetOnBossChange",
		name = "Reset on Boss Change",
		description = "Automatically reset activity stats when moving to a different boss entrance",
		section = hotnessSection,
		position = 6
	)
	default boolean resetOnBossChange()
	{
		return true;
	}

	// --- Overlay Display ---

	@ConfigItem(
		keyName = "showHotnessOverlay",
		name = "Show Overlay",
		description = "Show the Wilderness Scout HUD panel",
		section = overlaySection,
		position = 0
	)
	default boolean showHotnessOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "onlyShowInWilderness",
		name = "Only Show in Wilderness",
		description = "Hide the HUD overlay when outside the Wilderness",
		section = overlaySection,
		position = 1
	)
	default boolean onlyShowInWilderness()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showMode",
		name = "Show Mode",
		description = "Display the active Mode (detected boss name or Scout) in the overlay",
		section = overlaySection,
		position = 2
	)
	default boolean showMode()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showThreat",
		name = "Show Threat",
		description = "Display the current Threat tier and closest player distance in the overlay",
		section = overlaySection,
		position = 3
	)
	default boolean showThreat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showHotness",
		name = "Show Activity",
		description = "Display the Activity rating (QUIET / BUSY / HOT) in the overlay",
		section = overlaySection,
		position = 4
	)
	default boolean showHotness()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPlayerCount",
		name = "Show Player Count",
		description = "Display the tracked player count in the overlay",
		section = overlaySection,
		position = 5
	)
	default boolean showPlayerCount()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showAvgTime",
		name = "Show Average Time",
		description = "Display the average time between player sightings in the overlay",
		section = overlaySection,
		position = 6
	)
	default boolean showAvgTime()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showLastSeen",
		name = "Show Last Seen",
		description = "Display how long ago a tracked player was last seen in the overlay",
		section = overlaySection,
		position = 7
	)
	default boolean showLastSeen()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showSessionTime",
		name = "Show Session Timer",
		description = "Display the active Wilderness session timer in the overlay",
		section = overlaySection,
		position = 8
	)
	default boolean showSessionTime()
	{
		return true;
	}
}
