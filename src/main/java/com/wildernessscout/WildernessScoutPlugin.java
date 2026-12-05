package com.wildernessscout;

import com.google.inject.Provides;
import java.util.HashSet;
import java.util.Set;
import javax.inject.Inject;
import lombok.Getter;
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.Notifier;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.OverlayMenuClicked;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.Text;

@PluginDescriptor(
	name = "Wilderness Scout",
	description = "Escalating proximity alarms and wilderness activity tracking for boss scout accounts",
	tags = {"wilderness", "scout", "alarm", "boss", "pvp"}
)
public class WildernessScoutPlugin extends Plugin
{
	private static final BossEntranceDetector.AnchorInfo DEFAULT_ANCHOR =
		new BossEntranceDetector.AnchorInfo(null, "Scout", false);

	/**
	 * Atomic snapshot of active threat alarm state for overlay rendering.
	 */
	@Value
	public static class AlarmState
	{
		public static final AlarmState CLEAR = new AlarmState(AlarmTier.NONE, -1, null);

		AlarmTier tier;
		int closestDistance;
		String closestPlayerName;
	}

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private WildernessScoutConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private WildernessScoutOverlay hudOverlay;

	@Inject
	private WildernessScoutAlarmOverlay alarmOverlay;

	@Inject
	private Notifier notifier;

	@Getter
	private final HotnessTracker hotnessTracker = new HotnessTracker();

	private final BossEntranceDetector bossEntranceDetector = new BossEntranceDetector();
	private final Set<String> playersInHotnessRadius = new HashSet<>();

	@Getter
	private volatile AlarmState alarmState = AlarmState.CLEAR;

	@Getter
	private volatile BossEntranceDetector.AnchorInfo currentAnchor = DEFAULT_ANCHOR;

	@Getter
	private volatile boolean inWilderness;

	private volatile boolean running;

	private int lastWorld = -1;
	private long lastHighAlertMs = 0L;
	private String lastBossAnchorLabel;

	@Provides
	WildernessScoutConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(WildernessScoutConfig.class);
	}

	@Override
	protected void startUp()
	{
		running = true;
		overlayManager.add(alarmOverlay);
		overlayManager.add(hudOverlay);

		clientThread.invokeLater(() ->
		{
			if (!running)
			{
				return;
			}
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				lastWorld = client.getWorld();
				inWilderness = client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1;
				if (inWilderness && config.anchorMode() == AnchorMode.AUTO_BOSS_ENTRANCE)
				{
					scanSceneForBossEntrances();
				}
			}
		});
	}

	@Override
	protected void shutDown()
	{
		running = false;
		overlayManager.remove(alarmOverlay);
		overlayManager.remove(hudOverlay);
		bossEntranceDetector.clear();
		inWilderness = false;
		clearAlarmState();
		hotnessTracker.reset();
		lastWorld = -1;
		lastHighAlertMs = 0L;
		lastBossAnchorLabel = null;
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		if (!inWilderness || config.anchorMode() != AnchorMode.AUTO_BOSS_ENTRANCE)
		{
			return;
		}
		checkAndRegisterBossEntrance(event.getGameObject());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		GameObject gameObject = event.getGameObject();
		if (gameObject == null)
		{
			return;
		}
		WorldPoint location = gameObject.getWorldLocation();
		if (bossEntranceDetector.isTracked(location) && isBossEntranceObject(gameObject))
		{
			bossEntranceDetector.removeEntrance(location);
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		GameState state = event.getGameState();
		if (state == GameState.LOADING)
		{
			bossEntranceDetector.clear();
		}
		else if (state == GameState.HOPPING)
		{
			inWilderness = false;
			clearAlarmState();
			hotnessTracker.pauseTracking();
		}
		else if (state == GameState.LOGGED_IN)
		{
			int currentWorld = client.getWorld();
			if (lastWorld != -1 && currentWorld != lastWorld && config.resetOnWorldHop())
			{
				hotnessTracker.reset();
				lastBossAnchorLabel = null;
			}
			lastWorld = currentWorld;
			inWilderness = client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1;
			if (inWilderness && config.anchorMode() == AnchorMode.AUTO_BOSS_ENTRANCE)
			{
				scanSceneForBossEntrances();
			}
		}
		else if (state == GameState.LOGIN_SCREEN || state == GameState.CONNECTION_LOST)
		{
			inWilderness = false;
			clearAlarmState();
			hotnessTracker.pauseTracking();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			inWilderness = false;
			clearAlarmState();
			hotnessTracker.pauseTracking();
			return;
		}

		boolean wasInWilderness = inWilderness;
		inWilderness = client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1;
		if (!inWilderness)
		{
			clearAlarmState();
			hotnessTracker.pauseTracking();
			return;
		}

		if (config.anchorMode() == AnchorMode.AUTO_BOSS_ENTRANCE
			&& (!wasInWilderness || bossEntranceDetector.getTrackedCount() == 0))
		{
			scanSceneForBossEntrances();
		}

		Player localPlayer = client.getLocalPlayer();
		if (localPlayer == null)
		{
			clearAlarmState();
			hotnessTracker.pauseTracking();
			return;
		}

		WorldPoint scoutLocation = localPlayer.getWorldLocation();
		currentAnchor = bossEntranceDetector.resolveAnchor(scoutLocation, config.anchorMode());
		if (currentAnchor.isBossEntrance())
		{
			String bossLabel = currentAnchor.getLabel();
			if (lastBossAnchorLabel != null && !lastBossAnchorLabel.equals(bossLabel) && config.resetOnBossChange())
			{
				hotnessTracker.reset();
			}
			lastBossAnchorLabel = bossLabel;
		}
		WorldPoint anchorPoint = currentAnchor.getLocation();
		if (anchorPoint == null)
		{
			clearAlarmState();
			hotnessTracker.pauseTracking();
			return;
		}

		WorldView topLevel = client.getTopLevelWorldView();
		if (topLevel == null)
		{
			clearAlarmState();
			hotnessTracker.pauseTracking();
			return;
		}

		int minDistance = Integer.MAX_VALUE;
		String nearestName = null;
		playersInHotnessRadius.clear();

		for (Player player : topLevel.players())
		{
			if (shouldIgnorePlayer(player, localPlayer))
			{
				continue;
			}

			WorldPoint playerPoint = player.getWorldLocation();
			if (playerPoint == null || playerPoint.getPlane() != anchorPoint.getPlane())
			{
				continue;
			}

			int distance = anchorPoint.distanceTo(playerPoint);
			if (distance < minDistance)
			{
				minDistance = distance;
				nearestName = player.getName();
			}

			AlarmTier playerTier = AlarmEvaluator.evaluate(
				distance,
				config.highRadius(),
				config.mediumRadius(),
				config.lowRadius()
			);
			if (config.hotnessTrackTier().includes(playerTier))
			{
				String normalized = normalizePlayerName(player.getName());
				if (normalized != null)
				{
					playersInHotnessRadius.add(normalized);
				}
			}
		}

		int effectiveDistance = minDistance == Integer.MAX_VALUE ? -1 : minDistance;
		AlarmTier nextTier = AlarmEvaluator.evaluate(
			effectiveDistance,
			config.highRadius(),
			config.mediumRadius(),
			config.lowRadius()
		);

		alarmState = nextTier == AlarmTier.NONE
			? AlarmState.CLEAR
			: new AlarmState(nextTier, effectiveDistance, nearestName);

		if (nextTier == AlarmTier.HIGH)
		{
			maybeTriggerHighAlert(nearestName, effectiveDistance);
		}

		hotnessTracker.onWildernessTick(playersInHotnessRadius, config.rollingWindowMinutes());
	}

	@Subscribe
	public void onOverlayMenuClicked(OverlayMenuClicked event)
	{
		if (event.getOverlay() == hudOverlay
			&& WildernessScoutOverlay.RESET_OPTION.equals(event.getEntry().getOption()))
		{
			hotnessTracker.reset();
			lastBossAnchorLabel = null;
		}
	}

	private boolean shouldIgnorePlayer(Player player, Player localPlayer)
	{
		if (player == null || player == localPlayer)
		{
			return true;
		}
		if (config.ignoreFriends() && player.isFriend())
		{
			return true;
		}
		if (config.ignoreClan() && player.isClanMember())
		{
			return true;
		}
		if (config.ignoreFriendsChat() && player.isFriendsChatMember())
		{
			return true;
		}
		return false;
	}

	private void maybeTriggerHighAlert(String playerName, int distance)
	{
		long now = System.currentTimeMillis();
		long cooldownMs = Math.max(1L, config.highTierAlertCooldownSeconds()) * 1000L;
		if ((now - lastHighAlertMs) < cooldownMs)
		{
			return;
		}

		lastHighAlertMs = now;
		String who = playerName != null && !playerName.isBlank() ? Text.sanitize(playerName) : "Player";
		String where = currentAnchor.isBossEntrance() ? currentAnchor.getLabel() + " entrance" : "scout";
		notifier.notify(config.highTierNotification(), who + " is " + distance + "t from " + where + "!");
		if (config.highTierSound())
		{
			client.playSoundEffect(SoundEffectID.TOWN_CRIER_RING_BELL_UP);
		}
	}

	private void scanSceneForBossEntrances()
	{
		bossEntranceDetector.clear();
		WorldView topLevel = client.getTopLevelWorldView();
		if (topLevel == null)
		{
			return;
		}
		Scene scene = topLevel.getScene();
		if (scene == null)
		{
			return;
		}
		Tile[][][] tiles = scene.getTiles();
		if (tiles == null)
		{
			return;
		}
		int plane = topLevel.getPlane();
		if (plane < 0 || plane >= tiles.length || tiles[plane] == null)
		{
			return;
		}

		for (Tile[] column : tiles[plane])
		{
			if (column == null)
			{
				continue;
			}
			for (Tile tile : column)
			{
				if (tile == null)
				{
					continue;
				}
				GameObject[] objects = tile.getGameObjects();
				if (objects == null)
				{
					continue;
				}
				for (GameObject obj : objects)
				{
					if (obj != null && !bossEntranceDetector.isTracked(obj.getWorldLocation()))
					{
						checkAndRegisterBossEntrance(obj);
					}
				}
			}
		}
	}

	private void checkAndRegisterBossEntrance(GameObject gameObject)
	{
		if (!isBossEntranceObject(gameObject))
		{
			return;
		}

		WorldPoint location = gameObject.getWorldLocation();
		if (location != null)
		{
			bossEntranceDetector.registerEntrance(
				location,
				BossEntranceDetector.resolveBossLabel(location, gameObject.getId())
			);
		}
	}

	private boolean isBossEntranceObject(GameObject gameObject)
	{
		if (gameObject == null)
		{
			return false;
		}
		int id = gameObject.getId();
		if (BossEntranceDetector.isKnownBossEntranceId(id))
		{
			return true;
		}
		ObjectComposition comp = client.getObjectDefinition(id);
		if (comp != null && comp.getImpostorIds() != null)
		{
			comp = comp.getImpostor();
		}
		return BossEntranceDetector.hasEnterAndPeekActions(comp);
	}

	private void clearAlarmState()
	{
		alarmState = AlarmState.CLEAR;
		currentAnchor = DEFAULT_ANCHOR;
	}

	private static String normalizePlayerName(String rawName)
	{
		if (rawName == null || rawName.isBlank())
		{
			return null;
		}
		return Text.standardize(rawName);
	}
}
