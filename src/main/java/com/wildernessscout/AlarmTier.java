package com.wildernessscout;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Escalating proximity alarm levels based on distance from the anchor point.
 */
@Getter
@RequiredArgsConstructor
public enum AlarmTier
{
	NONE("Clear"),
	LOW("Watch"),
	MEDIUM("Warning"),
	HIGH("DANGER");

	private final String label;
}
