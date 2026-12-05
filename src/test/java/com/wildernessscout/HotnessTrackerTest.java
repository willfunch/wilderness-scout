package com.wildernessscout;

import java.util.Collections;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HotnessTrackerTest
{
	private static final long ONE_MIN = 60_000L;

	private static void advanceTimeWithTicks(
		HotnessTracker tracker,
		AtomicLong clock,
		long totalMs,
		int windowMinutes)
	{
		long step = 3_000L;
		long elapsed = 0L;
		while (elapsed < totalMs)
		{
			long delta = Math.min(step, totalMs - elapsed);
			clock.addAndGet(delta);
			tracker.onWildernessTick(Collections.emptySet(), windowMinutes);
			elapsed += delta;
		}
	}

	@Test
	public void testZeroSightingsIsQuietWithEmptyAverage()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		tracker.onWildernessTick(Collections.emptySet(), 60);
		advanceTimeWithTicks(tracker, clock, 15 * ONE_MIN, 60);

		assertEquals(0, tracker.getWindowSightingCount());
		assertEquals(0, tracker.getTotalSessionSightings());
		assertFalse(tracker.getAverageSecondsBetweenPlayers(60).isPresent());
		assertEquals(HotnessLevel.QUIET, tracker.getHotnessLevel(60, 10, 20));
	}

	@Test
	public void testHotBusyAndQuietThresholds()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		// Start tick at t=0, scout for 18 minutes with 2 sightings -> avg = 9m (< 10m) => HOT
		tracker.onWildernessTick(Collections.emptySet(), 60);
		clock.addAndGet(1_000L);
		tracker.onWildernessTick(Set.of("pker1"), 60);
		advanceTimeWithTicks(tracker, clock, 9 * ONE_MIN, 60);
		tracker.onWildernessTick(Set.of("pker2"), 60);
		advanceTimeWithTicks(tracker, clock, 9 * ONE_MIN - 1_000L, 60);

		OptionalDouble avgSec = tracker.getAverageSecondsBetweenPlayers(60);
		assertTrue(avgSec.isPresent());
		assertEquals(9 * 60.0, avgSec.getAsDouble(), 0.5);
		assertEquals(HotnessLevel.HOT, tracker.getHotnessLevel(60, 10, 20));

		// Advance to 30m total with same 2 sightings -> avg = 15m (10-20m) => BUSY
		advanceTimeWithTicks(tracker, clock, 12 * ONE_MIN, 60);
		assertEquals(HotnessLevel.BUSY, tracker.getHotnessLevel(60, 10, 20));

		// Advance to 42m total with same 2 sightings -> avg = 21m (> 20m) => QUIET
		advanceTimeWithTicks(tracker, clock, 12 * ONE_MIN, 60);
		assertEquals(HotnessLevel.QUIET, tracker.getHotnessLevel(60, 10, 20));
	}

	@Test
	public void testExactThresholdBoundaries()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		// Exact 10m average (20m elapsed, 2 sightings) => BUSY (HOT requires strictly < 10m)
		tracker.onWildernessTick(Set.of("a"), 60);
		advanceTimeWithTicks(tracker, clock, 10 * ONE_MIN, 60);
		tracker.onWildernessTick(Set.of("b"), 60);
		advanceTimeWithTicks(tracker, clock, 10 * ONE_MIN, 60);
		assertEquals(HotnessLevel.BUSY, tracker.getHotnessLevel(60, 10, 20));

		// Exact 20m average (40m elapsed, 2 sightings) => BUSY (QUIET requires strictly > 20m)
		advanceTimeWithTicks(tracker, clock, 20 * ONE_MIN, 60);
		assertEquals(HotnessLevel.BUSY, tracker.getHotnessLevel(60, 10, 20));

		// Just over 20m average => QUIET
		advanceTimeWithTicks(tracker, clock, 10_000L, 60);
		assertEquals(HotnessLevel.QUIET, tracker.getHotnessLevel(60, 10, 20));
	}

	@Test
	public void testRollingWindowCoolsDownWhileKeepingSessionTotal()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		tracker.onWildernessTick(Collections.emptySet(), 60);
		for (int i = 0; i < 8; i++)
		{
			clock.addAndGet(1_000L);
			tracker.onWildernessTick(Set.of("pker" + i), 60);
		}
		advanceTimeWithTicks(tracker, clock, 20 * ONE_MIN, 60);
		assertEquals(8, tracker.getWindowSightingCount());
		assertEquals(HotnessLevel.HOT, tracker.getHotnessLevel(60, 10, 20));

		// Advance another 45 minutes (> 60m after sightings) so all 8 age out of the rolling window
		advanceTimeWithTicks(tracker, clock, 45 * ONE_MIN, 60);
		assertEquals(0, tracker.getWindowSightingCount());
		assertEquals(8, tracker.getTotalSessionSightings());
		assertEquals(HotnessLevel.QUIET, tracker.getHotnessLevel(60, 10, 20));
	}

	@Test
	public void testDeduplicationAndReentryCooldown()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get, 60_000L);

		// Staying inside across multiple ticks counts once
		tracker.onWildernessTick(Set.of("pker"), 60);
		clock.addAndGet(600L);
		tracker.onWildernessTick(Set.of("pker"), 60);
		clock.addAndGet(600L);
		tracker.onWildernessTick(Set.of("pker"), 60);
		assertEquals(1, tracker.getWindowSightingCount());

		// Leaving and re-entering within 60s cooldown does NOT increment
		clock.addAndGet(1_000L);
		tracker.onWildernessTick(Collections.emptySet(), 60);
		clock.addAndGet(30_000L);
		tracker.onWildernessTick(Set.of("pker"), 60);
		assertEquals(1, tracker.getWindowSightingCount());

		// Leaving and re-entering after 60s cooldown DOES increment
		clock.addAndGet(1_000L);
		tracker.onWildernessTick(Collections.emptySet(), 60);
		clock.addAndGet(60_000L);
		tracker.onWildernessTick(Set.of("pker"), 60);
		assertEquals(2, tracker.getWindowSightingCount());
	}

	@Test
	public void testPauseAndReset()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		tracker.onWildernessTick(Set.of("pker"), 60);
		advanceTimeWithTicks(tracker, clock, 5 * ONE_MIN, 60);
		long activeBeforePause = tracker.getActiveWildernessMs();

		tracker.pauseTracking();
		clock.addAndGet(10 * ONE_MIN);
		tracker.onWildernessTick(Collections.emptySet(), 60);
		assertEquals(activeBeforePause, tracker.getActiveWildernessMs());

		tracker.reset();
		assertEquals(0, tracker.getWindowSightingCount());
		assertEquals(0, tracker.getTotalSessionSightings());
		assertEquals(0L, tracker.getActiveWildernessMs());
	}

	@Test
	public void testFullSessionModeUsesAllSessionSightings()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get);

		tracker.onWildernessTick(Collections.emptySet(), 60);
		for (int i = 0; i < 8; i++)
		{
			clock.addAndGet(1_000L);
			tracker.onWildernessTick(Set.of("pker" + i), 60);
		}
		// Advance 65 minutes so all 8 sightings age past the 60m rolling window
		advanceTimeWithTicks(tracker, clock, 65 * ONE_MIN, 60);

		assertEquals(0, tracker.getWindowSightingCount());
		assertEquals(8, tracker.getTotalSessionSightings());
		assertFalse(tracker.getAverageSecondsBetweenPlayers(HotnessWindowMode.ROLLING_WINDOW, 60).isPresent());
		assertEquals(HotnessLevel.QUIET, tracker.getHotnessLevel(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20));

		// Full session mode: 8 sightings over ~65.1m => ~8.1m average => HOT
		OptionalDouble fullAvg = tracker.getAverageSecondsBetweenPlayers(HotnessWindowMode.FULL_SESSION, 60);
		assertTrue(fullAvg.isPresent());
		assertEquals(HotnessLevel.HOT, tracker.getHotnessLevel(HotnessWindowMode.FULL_SESSION, 60, 10, 20));
	}

	@Test
	public void testLastSeenTimerTracksPresenceElapsedTimeAndReset()
	{
		AtomicLong clock = new AtomicLong(1_000_000L);
		HotnessTracker tracker = new HotnessTracker(clock::get, 60_000L);

		HotnessTracker.Snapshot initial = tracker.getSnapshot(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20);
		assertFalse(initial.isPlayerCurrentlyTracked());
		assertFalse(initial.getSecondsSinceLastSeen().isPresent());

		// Player enters tracked tier
		tracker.onWildernessTick(Set.of("pker"), 60);
		HotnessTracker.Snapshot present = tracker.getSnapshot(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20);
		assertTrue(present.isPlayerCurrentlyTracked());
		assertEquals(OptionalLong.of(0L), present.getSecondsSinceLastSeen());

		// Player leaves 1s later and another 45s pass (46s total since last seen)
		clock.addAndGet(1_000L);
		tracker.onWildernessTick(Collections.emptySet(), 60);
		clock.addAndGet(45_000L);
		HotnessTracker.Snapshot afterLeave = tracker.getSnapshot(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20);
		assertFalse(afterLeave.isPlayerCurrentlyTracked());
		assertEquals(OptionalLong.of(46L), afterLeave.getSecondsSinceLastSeen());

		// Re-enters within 60s dedupe cooldown: count stays 1, but Last seen updates
		tracker.onWildernessTick(Set.of("pker"), 60);
		assertEquals(1, tracker.getTotalSessionSightings());
		HotnessTracker.Snapshot reentered = tracker.getSnapshot(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20);
		assertTrue(reentered.isPlayerCurrentlyTracked());
		assertEquals(OptionalLong.of(0L), reentered.getSecondsSinceLastSeen());

		// Reset clears Last seen
		tracker.reset();
		HotnessTracker.Snapshot afterReset = tracker.getSnapshot(HotnessWindowMode.ROLLING_WINDOW, 60, 10, 20);
		assertFalse(afterReset.isPlayerCurrentlyTracked());
		assertFalse(afterReset.getSecondsSinceLastSeen().isPresent());
	}
}
