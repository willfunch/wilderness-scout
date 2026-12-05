package com.wildernessscout;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Determines whether hotness metrics are calculated over a rolling time window
 * or across the entire current scouting session.
 */
@Getter
@RequiredArgsConstructor
public enum HotnessWindowMode
{
	ROLLING_WINDOW("Rolling Window"),
	FULL_SESSION("Full Session");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
