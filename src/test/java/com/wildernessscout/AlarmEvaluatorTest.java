package com.wildernessscout;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AlarmEvaluatorTest
{
	private static final int HIGH_RADIUS = 3;
	private static final int MEDIUM_RADIUS = 10;
	private static final int LOW_RADIUS = 18;

	@Test
	public void testNoPlayerInRange()
	{
		assertEquals(AlarmTier.NONE, AlarmEvaluator.evaluate(-1, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
		assertEquals(AlarmTier.NONE, AlarmEvaluator.evaluate(19, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
	}

	@Test
	public void testBoundaryDistancesWithSpellRangeDefaults()
	{
		assertEquals(AlarmTier.HIGH, AlarmEvaluator.evaluate(0, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
		assertEquals(AlarmTier.HIGH, AlarmEvaluator.evaluate(3, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));

		assertEquals(AlarmTier.MEDIUM, AlarmEvaluator.evaluate(4, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
		assertEquals(AlarmTier.MEDIUM, AlarmEvaluator.evaluate(10, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));

		assertEquals(AlarmTier.LOW, AlarmEvaluator.evaluate(11, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
		assertEquals(AlarmTier.LOW, AlarmEvaluator.evaluate(18, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));

		assertEquals(AlarmTier.NONE, AlarmEvaluator.evaluate(19, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS));
	}

	@Test
	public void testOverlappingRadiiPreferHighestSeverity()
	{
		assertEquals(AlarmTier.HIGH, AlarmEvaluator.evaluate(5, 6, 4, 2));
		assertEquals(AlarmTier.MEDIUM, AlarmEvaluator.evaluate(5, 2, 6, 4));
	}

	@Test
	public void testHotnessTrackTierFiltering()
	{
		assertFalse(HotnessTrackTier.HIGH_ONLY.includes(AlarmTier.NONE));
		assertFalse(HotnessTrackTier.HIGH_ONLY.includes(AlarmTier.LOW));
		assertFalse(HotnessTrackTier.HIGH_ONLY.includes(AlarmTier.MEDIUM));
		assertTrue(HotnessTrackTier.HIGH_ONLY.includes(AlarmTier.HIGH));

		assertFalse(HotnessTrackTier.MEDIUM_AND_HIGH.includes(AlarmTier.NONE));
		assertFalse(HotnessTrackTier.MEDIUM_AND_HIGH.includes(AlarmTier.LOW));
		assertTrue(HotnessTrackTier.MEDIUM_AND_HIGH.includes(AlarmTier.MEDIUM));
		assertTrue(HotnessTrackTier.MEDIUM_AND_HIGH.includes(AlarmTier.HIGH));

		assertFalse(HotnessTrackTier.ALL_TIERS.includes(AlarmTier.NONE));
		assertTrue(HotnessTrackTier.ALL_TIERS.includes(AlarmTier.LOW));
		assertTrue(HotnessTrackTier.ALL_TIERS.includes(AlarmTier.MEDIUM));
		assertTrue(HotnessTrackTier.ALL_TIERS.includes(AlarmTier.HIGH));

		assertTrue(HotnessTrackTier.HIGH_ONLY.includes(
			AlarmEvaluator.evaluate(3, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS)));
		assertFalse(HotnessTrackTier.HIGH_ONLY.includes(
			AlarmEvaluator.evaluate(4, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS)));
		assertFalse(HotnessTrackTier.HIGH_ONLY.includes(
			AlarmEvaluator.evaluate(11, HIGH_RADIUS, MEDIUM_RADIUS, LOW_RADIUS)));
	}
}
