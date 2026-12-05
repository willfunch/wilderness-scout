# Wilderness Scout

![Wilderness Scout at Calvar'ion](images/preview.png)

RuneLite plugin built for OSRS alt wilderness scout accounts that scales alerts based on players proximity to boss entrances.

## Features

- **Boss Entrance Detection (with Scout Fallback):**
  - Automatically detects nearby Wilderness boss cave entrances (**Artio**, **Spindel**, **Calvar'ion**, **Callisto**, **Venenatis**, **Vet'ion**) and measures player distance from the entrance rather than your scout's tile.
  - Falls back to your scout's position automatically if no entrance is within 25 tiles (or when **Tracking Mode** is set to `Scout Position`).
- **Player Filtering:**
  - Ignores Friends, Clan Chat, and Friends Chat members by default.
- **3-Tier Escalating Proximity Alarm (all radii configurable):**
  - **Low (`11–18` tiles default):** Subtle viewport border glow when a player enters edge of view (outside spell range).
  - **Medium (`4–10` tiles default):** Pulsing orange tint when a player enters spell/TB range.
  - **High (`<= 3` tiles default):** Bright red strobe + optional RuneLite notification and in-game alert sound when a player reaches the boss entrance.
- **Activity Tracker:**
  - Tracks nearby encounters (defaults to **High (Danger) Only** so passersby at the edge of view are ignored; configurable to **Medium & High** or **All Tiers**).
  - Supports **Rolling Window** (default `60` minutes) or **Full Session** timeframes, with `60s` per-player deduplication and optional auto-reset on world hop or boss change.
  - Color-coded **Activity** rating: **HOT** (red, `< 10m` avg), **BUSY** (yellow, `10–20m` avg), **QUIET** (green, `> 20m` avg or `0` players).
- **Overlay Display:**
  - Every HUD row (**Mode**, **Threat**, **Activity**, **Players**, **Avg time**, **Session**) can be toggled on/off individually.

## Tips

- Hold **Alt + drag** to reposition the infobox anywhere on your screen.
- **Right-click → Reset** on the infobox to manually clear the current session's activity stats.
- Click the **gear icon** next to **High Tier Notification** in plugin settings to customize tray popups, flash, or sound alerts when minimized.
