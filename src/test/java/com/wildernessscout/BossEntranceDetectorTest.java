package com.wildernessscout;

import net.runelite.api.coords.WorldPoint;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BossEntranceDetectorTest
{
	@Test
	public void testSelectsNearestEntranceWithinRange()
	{
		BossEntranceDetector detector = new BossEntranceDetector();
		WorldPoint calvarion = new WorldPoint(3181, 3681, 0);
		WorldPoint spindel = new WorldPoint(3180, 3743, 0);
		detector.registerEntrance(calvarion, "Calvar'ion");
		detector.registerEntrance(spindel, "Spindel");

		WorldPoint scout = new WorldPoint(3185, 3684, 0);
		BossEntranceDetector.AnchorInfo anchor = detector.resolveAnchor(scout, AnchorMode.AUTO_BOSS_ENTRANCE);

		assertTrue(anchor.isBossEntrance());
		assertEquals("Calvar'ion", anchor.getLabel());
		assertEquals(calvarion, anchor.getLocation());
	}

	@Test
	public void testFallsBackToScoutWhenTooFarOrDifferentPlane()
	{
		BossEntranceDetector detector = new BossEntranceDetector();
		detector.registerEntrance(new WorldPoint(3181, 3681, 0), "Calvar'ion");

		WorldPoint farScout = new WorldPoint(3220, 3681, 0); // 39 tiles away (> 25)
		BossEntranceDetector.AnchorInfo farAnchor = detector.resolveAnchor(farScout, AnchorMode.AUTO_BOSS_ENTRANCE);
		assertFalse(farAnchor.isBossEntrance());
		assertEquals("Scout", farAnchor.getLabel());
		assertEquals(farScout, farAnchor.getLocation());

		WorldPoint differentPlane = new WorldPoint(3181, 3681, 1);
		BossEntranceDetector.AnchorInfo planeAnchor = detector.resolveAnchor(differentPlane, AnchorMode.AUTO_BOSS_ENTRANCE);
		assertFalse(planeAnchor.isBossEntrance());
		assertEquals(differentPlane, planeAnchor.getLocation());
	}

	@Test
	public void testScoutModeOverridesBossEntrance()
	{
		BossEntranceDetector detector = new BossEntranceDetector();
		detector.registerEntrance(new WorldPoint(3181, 3681, 0), "Calvar'ion");

		WorldPoint scout = new WorldPoint(3183, 3681, 0);
		BossEntranceDetector.AnchorInfo anchor = detector.resolveAnchor(scout, AnchorMode.SCOUT_POSITION);

		assertFalse(anchor.isBossEntrance());
		assertEquals("Scout", anchor.getLabel());
		assertEquals(scout, anchor.getLocation());
	}

	@Test
	public void testResolvesAllSixBossNamesFromCoordinatesEvenWithUnknownObjectId()
	{
		assertEquals("Artio", BossEntranceDetector.resolveBossLabel(new WorldPoint(3116, 3677, 0), 99999));
		assertEquals("Calvar'ion", BossEntranceDetector.resolveBossLabel(new WorldPoint(3181, 3681, 0), 99999));
		assertEquals("Spindel", BossEntranceDetector.resolveBossLabel(new WorldPoint(3180, 3743, 0), 99999));
		assertEquals("Vet'ion", BossEntranceDetector.resolveBossLabel(new WorldPoint(3222, 3788, 0), 99999));
		assertEquals("Venenatis", BossEntranceDetector.resolveBossLabel(new WorldPoint(3321, 3794, 0), 99999));
		assertEquals("Callisto", BossEntranceDetector.resolveBossLabel(new WorldPoint(3291, 3848, 0), 99999));
		assertEquals("Boss Entrance", BossEntranceDetector.resolveBossLabel(new WorldPoint(3200, 9500, 0), 99999));
	}
}
