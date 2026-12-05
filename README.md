# Wilderness Scout (RuneLite Plugin)

![Wilderness Scout at Calvar'ion](images/preview.png)

A lightweight RuneLite plugin built for OSRS alt wilderness scout accounts to replace noisy all-or-nothing player alarms and track how hot a world is around Wilderness boss entrances.

## Features

- **Boss Entrance Auto-Detection (with Scout Fallback):**
  - Automatically detects nearby Wilderness boss cave entrances in the scene (**Artio**, **Spindel**, **Calvar'ion**, **Callisto**, **Venenatis**, **Vet'ion**) and measures player distances from the cave entrance rather than your scout's exact tile.
  - Falls back to your scout's position automatically if no boss entrance is within 25 tiles (or when **Tracking Mode** is set to `Scout Position`).
- **3-Tier Escalating Proximity Alarm (all tile radii configurable):**
  - **Low (`11–18` tiles default):** Subtle low-glare viewport border glow when a player enters edge of view (outside spell range).
  - **Medium (`4–10` tiles default):** Pulsing orange screen tint when a player enters spell/TB cast range (`<= 10` tiles).
  - **High (`<= 3` tiles default):** Bright red full-screen strobe + optional RuneLite notification and in-game bell sound when a player is right next to the boss entrance.
- **Rolling-Window / Full-Session Activity Tracker:**
  - Defaults to **High (Danger) Only** (`<= 3` tiles) so edge/passerby players don't inflate traffic—configurable in settings to **High (Danger) Only**, **Medium & High**, or **All Tiers (Low+)**.
  - Choose between **Rolling Window** (default `60` minutes) and **Full Session** timeframe modes in **Activity Timeframe**.
  - Every HUD row (**Mode**, **Threat**, **Activity**, **Players**, **Avg time**, **Session**) can be individually toggled on/off under **Overlay Display**.
    - **HOT** (Red): averaging `< 10` minutes between players
    - **BUSY** (Yellow): averaging `10–20` minutes between players
    - **QUIET** (Green): averaging `> 20` minutes between players (or `0` sightings)
  - Deduplicates lingering players and applies a 60-second re-entry cooldown so pacing at the edge of radius does not inflate counts.
  - Auto-resets on world hop and when moving to a different boss entrance (both configurable), and supports right-click **Reset** on the HUD panel.
- **Friendly Filtering:**
  - Ignores Friends, Clan Chat members, and Friends Chat members (all enabled by default).

## Running & Testing

Run the unit tests and build the plugin:

```bash
./gradlew clean test build
```

Launch RuneLite in developer mode with **Wilderness Scout** sideloaded:

```bash
./gradlew run
```
