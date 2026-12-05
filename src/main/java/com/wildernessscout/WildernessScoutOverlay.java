package com.wildernessscout;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import javax.inject.Inject;
import net.runelite.api.MenuAction;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/**
 * Compact HUD overlay displaying the active anchor, threat level, and rolling Wilderness hotness metrics.
 */
public class WildernessScoutOverlay extends OverlayPanel
{
	public static final String RESET_OPTION = "Reset";

	private static final Color COLOR_LOW_TEXT = new Color(255, 220, 80);
	private static final Color COLOR_MEDIUM_TEXT = new Color(255, 150, 40);
	private static final Color COLOR_HIGH_TEXT = new Color(255, 70, 70);

	private final WildernessScoutPlugin plugin;
	private final WildernessScoutConfig config;

	@Inject
	public WildernessScoutOverlay(WildernessScoutPlugin plugin, WildernessScoutConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
		setPriority(Overlay.PRIORITY_HIGH);
		addMenuEntry(MenuAction.RUNELITE_OVERLAY, RESET_OPTION, "Wilderness Scout");
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showHotnessOverlay())
		{
			return null;
		}
		if (config.onlyShowInWilderness() && !plugin.isInWilderness())
		{
			return null;
		}
		if (!config.showMode()
			&& !config.showThreat()
			&& !config.showHotness()
			&& !config.showPlayerCount()
			&& !config.showAvgTime()
			&& !config.showLastSeen()
			&& !config.showSessionTime())
		{
			return null;
		}

		HotnessTracker tracker = plugin.getHotnessTracker();
		HotnessWindowMode windowMode = config.hotnessWindowMode();
		int windowMinutes = config.rollingWindowMinutes();
		HotnessTracker.Snapshot snapshot = tracker.getSnapshot(
			windowMode,
			windowMinutes,
			config.hotThresholdMinutes(),
			config.quietThresholdMinutes()
		);
		HotnessLevel hotness = snapshot.getHotnessLevel();

		panelComponent.getChildren().add(TitleComponent.builder()
			.text("Wilderness Scout")
			.color(Color.WHITE)
			.build());

		if (config.showMode())
		{
			BossEntranceDetector.AnchorInfo anchor = plugin.getCurrentAnchor();
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Mode:")
				.right(anchor != null ? anchor.getLabel() : "Scout")
				.rightColor(anchor != null && anchor.isBossEntrance() ? Color.CYAN : Color.LIGHT_GRAY)
				.build());
		}

		if (config.showThreat())
		{
			WildernessScoutPlugin.AlarmState alarmState = plugin.getAlarmState();
			AlarmTier tier = alarmState.getTier();
			int dist = alarmState.getClosestDistance();
			String threatText = tier == AlarmTier.NONE || dist < 0
				? AlarmTier.NONE.getLabel()
				: tier.getLabel() + " (" + dist + "t)";
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Threat:")
				.right(threatText)
				.rightColor(getTierColor(tier))
				.build());
		}

		if (config.showHotness())
		{
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Activity:")
				.right(hotness.getLabel().toUpperCase())
				.rightColor(hotness.getColor())
				.build());
		}

		if (config.showPlayerCount())
		{
			int windowCount = snapshot.getWindowSightingCount();
			int totalCount = snapshot.getTotalSessionSightings();
			if (windowMode == HotnessWindowMode.FULL_SESSION)
			{
				panelComponent.getChildren().add(LineComponent.builder()
					.left("Players:")
					.right(String.valueOf(totalCount))
					.build());
			}
			else
			{
				panelComponent.getChildren().add(LineComponent.builder()
					.left("Players (" + windowMinutes + "m):")
					.right(String.valueOf(windowCount))
					.build());

				if (totalCount != windowCount)
				{
					panelComponent.getChildren().add(LineComponent.builder()
						.left("Total:")
						.right(String.valueOf(totalCount))
						.rightColor(Color.LIGHT_GRAY)
						.build());
				}
			}
		}

		if (config.showAvgTime())
		{
			OptionalDouble avgSec = snapshot.getAverageSecondsBetweenPlayers();
			String avgText = avgSec.isPresent() ? formatDurationSeconds((long) Math.round(avgSec.getAsDouble())) : "--";
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Avg time:")
				.right(avgText)
				.rightColor(hotness.getColor())
				.build());
		}

		if (config.showLastSeen())
		{
			String lastSeenText;
			Color lastSeenColor;
			if (snapshot.isPlayerCurrentlyTracked())
			{
				lastSeenText = "Now";
				lastSeenColor = Color.YELLOW;
			}
			else
			{
				OptionalLong lastSeenSec = snapshot.getSecondsSinceLastSeen();
				lastSeenText = lastSeenSec.isPresent() ? formatDurationSeconds(lastSeenSec.getAsLong()) : "--";
				lastSeenColor = Color.LIGHT_GRAY;
			}
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Last seen:")
				.right(lastSeenText)
				.rightColor(lastSeenColor)
				.build());
		}

		if (config.showSessionTime())
		{
			long scoutedSeconds = snapshot.getActiveWildernessMs() / 1000L;
			panelComponent.getChildren().add(LineComponent.builder()
				.left("Session:")
				.right(formatDurationSeconds(scoutedSeconds))
				.rightColor(Color.LIGHT_GRAY)
				.build());
		}

		return super.render(graphics);
	}

	private static Color getTierColor(AlarmTier tier)
	{
		switch (tier)
		{
			case LOW:
				return COLOR_LOW_TEXT;
			case MEDIUM:
				return COLOR_MEDIUM_TEXT;
			case HIGH:
				return COLOR_HIGH_TEXT;
			default:
				return Color.LIGHT_GRAY;
		}
	}

	static String formatDurationSeconds(long totalSeconds)
	{
		if (totalSeconds < 0L)
		{
			return "--";
		}
		long hours = totalSeconds / 3600L;
		long minutes = (totalSeconds % 3600L) / 60L;
		long seconds = totalSeconds % 60L;
		if (hours > 0L)
		{
			return String.format("%dh %dm", hours, minutes);
		}
		if (minutes > 0L)
		{
			return String.format("%dm %ds", minutes, seconds);
		}
		return String.format("%ds", seconds);
	}
}
