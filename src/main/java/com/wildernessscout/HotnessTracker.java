package com.wildernessscout;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.LongSupplier;
import lombok.Value;

/**
 * Tracks player sightings within a configurable rolling time window and computes
 * average encounter intervals and Wilderness {@link HotnessLevel}.
 */
public class HotnessTracker
{
	static final long DEFAULT_REENTRY_COOLDOWN_MS = 60_000L;
	private static final long MAX_TICK_DELTA_MS = 5_000L;

	private final LongSupplier clockMs;
	private final long reentryCooldownMs;
	private final Deque<Long> windowSightingsMs = new ArrayDeque<>();
	private final Set<String> currentlyInside = new HashSet<>();
	private final Map<String, Long> lastExitMs = new HashMap<>();

	private int totalSessionSightings;
	private long activeWildernessMs;
	private long lastTickMs = -1L;
	private long lastSeenMs = -1L;

	public HotnessTracker()
	{
		this(System::currentTimeMillis, DEFAULT_REENTRY_COOLDOWN_MS);
	}

	public HotnessTracker(LongSupplier clockMs)
	{
		this(clockMs, DEFAULT_REENTRY_COOLDOWN_MS);
	}

	public HotnessTracker(LongSupplier clockMs, long reentryCooldownMs)
	{
		this.clockMs = clockMs;
		this.reentryCooldownMs = Math.max(0L, reentryCooldownMs);
	}

	/**
	 * Advances active scouting time and records newly entering players inside the hotness radius.
	 *
	 * @param playersInHotnessRadius normalized player names currently within the hotness radius
	 * @param rollingWindowMinutes   rolling window size in minutes
	 */
	public synchronized void onWildernessTick(Set<String> playersInHotnessRadius, int rollingWindowMinutes)
	{
		long now = clockMs.getAsLong();
		if (lastTickMs >= 0L)
		{
			long delta = now - lastTickMs;
			if (delta > 0L)
			{
				activeWildernessMs += Math.min(delta, MAX_TICK_DELTA_MS);
			}
		}
		lastTickMs = now;

		Iterator<String> insideIter = currentlyInside.iterator();
		while (insideIter.hasNext())
		{
			String existing = insideIter.next();
			if (!playersInHotnessRadius.contains(existing))
			{
				insideIter.remove();
				lastExitMs.put(existing, now);
			}
		}

		for (String name : playersInHotnessRadius)
		{
			if (!currentlyInside.contains(name))
			{
				currentlyInside.add(name);
				Long exitedAt = lastExitMs.get(name);
				if (exitedAt == null || (now - exitedAt) >= reentryCooldownMs)
				{
					windowSightingsMs.addLast(now);
					totalSessionSightings++;
				}
			}
		}

		if (!playersInHotnessRadius.isEmpty())
		{
			lastSeenMs = now;
		}

		prune(now, rollingWindowMinutes);
	}

	/**
	 * Pauses active wilderness time accumulation (e.g., when leaving the Wilderness or logging out)
	 * while preserving existing rolling-window sightings and exit cooldowns.
	 */
	public synchronized void pauseTracking()
	{
		long now = clockMs.getAsLong();
		for (String name : currentlyInside)
		{
			lastExitMs.put(name, now);
		}
		currentlyInside.clear();
		lastTickMs = -1L;
	}

	/**
	 * Clears all rolling-window and session statistics.
	 */
	public synchronized void reset()
	{
		windowSightingsMs.clear();
		currentlyInside.clear();
		lastExitMs.clear();
		totalSessionSightings = 0;
		activeWildernessMs = 0L;
		lastTickMs = -1L;
		lastSeenMs = -1L;
	}

	/**
	 * Returns seconds elapsed since a tracked player was last seen, or empty if none has been seen yet.
	 */
	public synchronized OptionalLong getSecondsSinceLastSeen()
	{
		if (lastSeenMs < 0L)
		{
			return OptionalLong.empty();
		}
		return OptionalLong.of(Math.max(0L, (clockMs.getAsLong() - lastSeenMs) / 1000L));
	}

	public synchronized int getWindowSightingCount()
	{
		return windowSightingsMs.size();
	}

	public synchronized int getTotalSessionSightings()
	{
		return totalSessionSightings;
	}

	public synchronized long getActiveWildernessMs()
	{
		return activeWildernessMs;
	}

	/**
	 * Returns the effective observation duration capped at the configured rolling window.
	 */
	public synchronized long getEffectiveWindowMs(int rollingWindowMinutes)
	{
		long windowMs = Math.max(1L, rollingWindowMinutes) * 60_000L;
		return Math.min(activeWildernessMs, windowMs);
	}

	/**
	 * Computes the average number of seconds between player sightings in the current rolling window.
	 */
	public synchronized OptionalDouble getAverageSecondsBetweenPlayers(int rollingWindowMinutes)
	{
		return getAverageSecondsBetweenPlayers(HotnessWindowMode.ROLLING_WINDOW, rollingWindowMinutes);
	}

	/**
	 * Computes the average number of seconds between player sightings for the given timeframe mode.
	 */
	public synchronized OptionalDouble getAverageSecondsBetweenPlayers(
		HotnessWindowMode mode,
		int rollingWindowMinutes)
	{
		if (mode == HotnessWindowMode.FULL_SESSION)
		{
			if (totalSessionSightings == 0 || activeWildernessMs <= 0L)
			{
				return OptionalDouble.empty();
			}
			return OptionalDouble.of((activeWildernessMs / 1000.0) / totalSessionSightings);
		}

		int count = windowSightingsMs.size();
		if (count == 0)
		{
			return OptionalDouble.empty();
		}
		long effectiveMs = getEffectiveWindowMs(rollingWindowMinutes);
		if (effectiveMs <= 0L)
		{
			return OptionalDouble.empty();
		}
		return OptionalDouble.of((effectiveMs / 1000.0) / count);
	}

	/**
	 * Atomic read-only snapshot of tracker state for overlay rendering.
	 */
	@Value
	public static class Snapshot
	{
		int windowSightingCount;
		int totalSessionSightings;
		long activeWildernessMs;
		OptionalDouble averageSecondsBetweenPlayers;
		HotnessLevel hotnessLevel;
		boolean playerCurrentlyTracked;
		OptionalLong secondsSinceLastSeen;
	}

	/**
	 * Evaluates the current {@link HotnessLevel} against configured minute thresholds using a rolling window.
	 */
	public synchronized HotnessLevel getHotnessLevel(int rollingWindowMinutes, int hotThresholdMinutes, int quietThresholdMinutes)
	{
		return getHotnessLevel(
			HotnessWindowMode.ROLLING_WINDOW,
			rollingWindowMinutes,
			hotThresholdMinutes,
			quietThresholdMinutes
		);
	}

	/**
	 * Evaluates the current {@link HotnessLevel} against configured minute thresholds.
	 *
	 * @param mode                  whether to evaluate over the rolling window or full session
	 * @param rollingWindowMinutes  rolling window duration in minutes (used in {@link HotnessWindowMode#ROLLING_WINDOW})
	 * @param hotThresholdMinutes   average interval strictly below this (in minutes) is {@link HotnessLevel#HOT}
	 * @param quietThresholdMinutes average interval strictly above this (in minutes) is {@link HotnessLevel#QUIET}
	 * @return computed {@link HotnessLevel}
	 */
	public synchronized HotnessLevel getHotnessLevel(
		HotnessWindowMode mode,
		int rollingWindowMinutes,
		int hotThresholdMinutes,
		int quietThresholdMinutes)
	{
		OptionalDouble avgSec = getAverageSecondsBetweenPlayers(mode, rollingWindowMinutes);
		if (avgSec.isEmpty())
		{
			return HotnessLevel.QUIET;
		}
		double avgMinutes = avgSec.getAsDouble() / 60.0;
		int normalizedQuiet = Math.max(hotThresholdMinutes, quietThresholdMinutes);
		if (avgMinutes < hotThresholdMinutes)
		{
			return HotnessLevel.HOT;
		}
		if (avgMinutes <= normalizedQuiet)
		{
			return HotnessLevel.BUSY;
		}
		return HotnessLevel.QUIET;
	}

	/**
	 * Returns an atomic snapshot of all hotness metrics for consistent multi-line HUD rendering.
	 */
	public synchronized Snapshot getSnapshot(
		HotnessWindowMode mode,
		int rollingWindowMinutes,
		int hotThresholdMinutes,
		int quietThresholdMinutes)
	{
		OptionalDouble avgSec = getAverageSecondsBetweenPlayers(mode, rollingWindowMinutes);
		HotnessLevel level = getHotnessLevel(mode, rollingWindowMinutes, hotThresholdMinutes, quietThresholdMinutes);
		return new Snapshot(
			windowSightingsMs.size(),
			totalSessionSightings,
			activeWildernessMs,
			avgSec,
			level,
			!currentlyInside.isEmpty(),
			getSecondsSinceLastSeen()
		);
	}

	private void prune(long now, int rollingWindowMinutes)
	{
		long windowMs = Math.max(1L, rollingWindowMinutes) * 60_000L;
		while (!windowSightingsMs.isEmpty() && (now - windowSightingsMs.peekFirst()) > windowMs)
		{
			windowSightingsMs.removeFirst();
		}

		lastExitMs.entrySet().removeIf(entry -> (now - entry.getValue()) > reentryCooldownMs);
	}
}
