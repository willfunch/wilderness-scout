package com.wildernessscout;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Determines the reference point from which player proximity is measured.
 */
@Getter
@RequiredArgsConstructor
public enum AnchorMode
{
	AUTO_BOSS_ENTRANCE("Auto (Boss Entrance)"),
	SCOUT_POSITION("Scout Position");

	private final String displayName;

	@Override
	public String toString()
	{
		return displayName;
	}
}
