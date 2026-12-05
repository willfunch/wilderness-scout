package com.wildernessscout;

import java.awt.Color;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Color-coded Wilderness activity rating derived from the average time between player sightings.
 */
@Getter
@RequiredArgsConstructor
public enum HotnessLevel
{
	QUIET("Quiet", new Color(0, 210, 90)),
	BUSY("Busy", new Color(255, 210, 50)),
	HOT("Hot", new Color(255, 70, 70));

	private final String label;
	private final Color color;
}
