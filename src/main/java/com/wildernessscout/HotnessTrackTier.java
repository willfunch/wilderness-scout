package com.wildernessscout;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Controls which escalating alarm tiers count toward Wilderness hotness tracking.
 */
@Getter
@RequiredArgsConstructor
public enum HotnessTrackTier
{
	HIGH_ONLY("High (Danger) Only"),
	MEDIUM_AND_HIGH("Medium & High"),
	ALL_TIERS("All Tiers (Low+)");

	private final String displayName;

	/**
	 * Returns {@code true} if a player at the given {@link AlarmTier} should be counted
	 * toward the hotness tracker.
	 */
	public boolean includes(AlarmTier tier)
	{
		if (tier == null || tier == AlarmTier.NONE)
		{
			return false;
		}
		switch (this)
		{
			case HIGH_ONLY:
				return tier == AlarmTier.HIGH;
			case MEDIUM_AND_HIGH:
				return tier == AlarmTier.MEDIUM || tier == AlarmTier.HIGH;
			case ALL_TIERS:
				return true;
			default:
				return false;
		}
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}
