package com.wildernessscout;

/**
 * Evaluates the escalating {@link AlarmTier} for a given tile distance.
 */
public final class AlarmEvaluator
{
	private AlarmEvaluator()
	{
	}

	/**
	 * Evaluates which alarm tier applies to the closest detected player.
	 * Checks highest severity first so overlapping radii never downgrade a closer threat.
	 *
	 * @param closestDistance tile distance from anchor, or {@code < 0} when no player is in range
	 * @param highRadius      maximum distance (inclusive) for {@link AlarmTier#HIGH}
	 * @param mediumRadius    maximum distance (inclusive) for {@link AlarmTier#MEDIUM}
	 * @param lowRadius       maximum distance (inclusive) for {@link AlarmTier#LOW}
	 * @return evaluated {@link AlarmTier}
	 */
	public static AlarmTier evaluate(int closestDistance, int highRadius, int mediumRadius, int lowRadius)
	{
		if (closestDistance < 0)
		{
			return AlarmTier.NONE;
		}
		if (closestDistance <= highRadius)
		{
			return AlarmTier.HIGH;
		}
		if (closestDistance <= mediumRadius)
		{
			return AlarmTier.MEDIUM;
		}
		if (closestDistance <= lowRadius)
		{
			return AlarmTier.LOW;
		}
		return AlarmTier.NONE;
	}
}
