package com.wildernessscout;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Value;
import net.runelite.api.ObjectComposition;
import net.runelite.api.coords.WorldPoint;

/**
 * Tracks Wilderness boss cave entrance objects in the loaded scene and resolves
 * the active proximity anchor (nearest boss entrance within range, or scout fallback).
 */
public class BossEntranceDetector
{
	/**
	 * Maximum Chebyshev distance (in tiles) between the scout and a boss entrance
	 * for automatic boss-entrance anchoring to engage.
	 */
	public static final int MAX_ENTRANCE_DISTANCE = 25;

	private static final Set<Integer> VETION_FAMILY_IDS = Set.of(46925, 46995, 47000);
	private static final Set<Integer> VENENATIS_FAMILY_IDS = Set.of(47077, 47078, 47175);
	private static final Set<Integer> CALLISTO_FAMILY_IDS = Set.of(47122, 47140, 47141, 47147, 47148);

	private final Map<WorldPoint, String> trackedEntrances = new ConcurrentHashMap<>();

	/**
	 * Resolved anchor point and human-readable label for overlays.
	 */
	@Value
	public static class AnchorInfo
	{
		WorldPoint location;
		String label;
		boolean bossEntrance;
	}

	/**
	 * Checks whether an object ID matches a known Wilderness boss cave entrance.
	 */
	public static boolean isKnownBossEntranceId(int objectId)
	{
		return VETION_FAMILY_IDS.contains(objectId)
			|| VENENATIS_FAMILY_IDS.contains(objectId)
			|| CALLISTO_FAMILY_IDS.contains(objectId);
	}

	/**
	 * Fallback detection for Wilderness boss cave entrances that expose both
	 * {@code Enter} and {@code Peek} actions.
	 */
	public static boolean hasEnterAndPeekActions(ObjectComposition composition)
	{
		if (composition == null)
		{
			return false;
		}
		String[] actions = composition.getActions();
		if (actions == null)
		{
			return false;
		}
		boolean hasEnter = false;
		boolean hasPeek = false;
		for (String action : actions)
		{
			if (action == null)
			{
				continue;
			}
			if ("Enter".equalsIgnoreCase(action))
			{
				hasEnter = true;
			}
			else if ("Peek".equalsIgnoreCase(action))
			{
				hasPeek = true;
			}
		}
		return hasEnter && hasPeek;
	}

	/**
	 * Determines a friendly boss name for a detected entrance location and object ID.
	 */
	public static String resolveBossLabel(WorldPoint location, int objectId)
	{
		if (location != null)
		{
			if (VETION_FAMILY_IDS.contains(objectId))
			{
				return location.getY() < 3730 ? "Calvar'ion" : "Vet'ion";
			}
			if (VENENATIS_FAMILY_IDS.contains(objectId))
			{
				return location.getX() < 3250 ? "Spindel" : "Venenatis";
			}
			if (CALLISTO_FAMILY_IDS.contains(objectId))
			{
				return location.getY() < 3750 ? "Artio" : "Callisto";
			}

			int x = location.getX();
			int y = location.getY();
			if (y >= 3520 && y <= 4000 && x >= 2940 && x <= 3390)
			{
				if (x <= 3145 && y < 3730)
				{
					return "Artio";
				}
				if (x <= 3240 && y < 3715)
				{
					return "Calvar'ion";
				}
				if (x <= 3250 && y < 3770)
				{
					return "Spindel";
				}
				if (x <= 3260)
				{
					return "Vet'ion";
				}
				if (y < 3820)
				{
					return "Venenatis";
				}
				return "Callisto";
			}
		}
		return "Boss Entrance";
	}

	public void registerEntrance(WorldPoint location, String label)
	{
		if (location != null && label != null)
		{
			trackedEntrances.put(location, label);
		}
	}

	public void removeEntrance(WorldPoint location)
	{
		if (location != null)
		{
			trackedEntrances.remove(location);
		}
	}

	public void clear()
	{
		trackedEntrances.clear();
	}

	public boolean isTracked(WorldPoint location)
	{
		return location != null && trackedEntrances.containsKey(location);
	}

	public int getTrackedCount()
	{
		return trackedEntrances.size();
	}

	/**
	 * Resolves the active anchor point from the scout's location and configured mode.
	 */
	public AnchorInfo resolveAnchor(WorldPoint scoutLocation, AnchorMode mode)
	{
		if (scoutLocation == null)
		{
			return new AnchorInfo(null, "Scout", false);
		}
		if (mode == AnchorMode.SCOUT_POSITION || trackedEntrances.isEmpty())
		{
			return new AnchorInfo(scoutLocation, "Scout", false);
		}

		WorldPoint nearestPoint = null;
		String nearestLabel = null;
		int nearestDist = Integer.MAX_VALUE;

		for (Map.Entry<WorldPoint, String> entry : trackedEntrances.entrySet())
		{
			WorldPoint candidate = entry.getKey();
			if (candidate.getPlane() != scoutLocation.getPlane())
			{
				continue;
			}
			int dist = scoutLocation.distanceTo(candidate);
			if (dist <= MAX_ENTRANCE_DISTANCE && dist < nearestDist)
			{
				nearestDist = dist;
				nearestPoint = candidate;
				nearestLabel = entry.getValue();
			}
		}

		if (nearestPoint != null)
		{
			return new AnchorInfo(nearestPoint, nearestLabel, true);
		}
		return new AnchorInfo(scoutLocation, "Scout", false);
	}
}
