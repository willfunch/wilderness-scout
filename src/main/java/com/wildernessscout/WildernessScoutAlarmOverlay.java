package com.wildernessscout;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Stroke;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * Renders the 3-tier escalating visual alarm across the game viewport.
 */
public class WildernessScoutAlarmOverlay extends Overlay
{
	private static final int LOW_BORDER_PX = 8;
	private static final int MEDIUM_BORDER_PX = 12;
	private static final int HIGH_BORDER_PX = 16;

	private static final Stroke STROKE_LOW = new BasicStroke(LOW_BORDER_PX);
	private static final Stroke STROKE_MEDIUM = new BasicStroke(MEDIUM_BORDER_PX);
	private static final Stroke STROKE_HIGH = new BasicStroke(HIGH_BORDER_PX);

	private final Client client;
	private final WildernessScoutPlugin plugin;
	private final WildernessScoutConfig config;

	@Inject
	public WildernessScoutAlarmOverlay(
		Client client,
		WildernessScoutPlugin plugin,
		WildernessScoutConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ALWAYS_ON_TOP);
		setPriority(Overlay.PRIORITY_HIGH);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		AlarmTier tier = plugin.getAlarmState().getTier();
		if (tier == AlarmTier.NONE || !plugin.isInWilderness())
		{
			return null;
		}

		int width = client.getCanvasWidth();
		int height = client.getCanvasHeight();
		if (width <= 0 || height <= 0)
		{
			return null;
		}

		switch (tier)
		{
			case LOW:
				renderLowTier(graphics, width, height);
				break;
			case MEDIUM:
				renderMediumTier(graphics, width, height);
				break;
			case HIGH:
				renderHighTier(graphics, width, height);
				break;
			default:
				break;
		}

		return null;
	}

	private void renderLowTier(Graphics2D graphics, int width, int height)
	{
		Color base = config.lowColor();
		if (base == null || base.getAlpha() == 0)
		{
			return;
		}
		int faintWashAlpha = Math.max(1, base.getAlpha() / 6);
		graphics.setColor(withAlpha(base, faintWashAlpha));
		graphics.fillRect(0, 0, width, height);

		drawBorder(graphics, width, height, withAlpha(base, base.getAlpha()), STROKE_LOW, LOW_BORDER_PX);
	}

	private void renderMediumTier(Graphics2D graphics, int width, int height)
	{
		Color base = config.mediumColor();
		if (base == null || base.getAlpha() == 0)
		{
			return;
		}
		double wave = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 2.0 * Math.PI * 1.5 / 1000.0);
		double scale = 0.45 + 0.55 * wave;

		int washAlpha = clampAlpha((int) Math.round(base.getAlpha() * scale));
		graphics.setColor(withAlpha(base, washAlpha));
		graphics.fillRect(0, 0, width, height);

		int maxBorder = Math.min(255, (int) Math.round(base.getAlpha() * 1.8));
		int borderAlpha = clampAlpha((int) Math.round(maxBorder * (0.65 + 0.35 * wave)));
		drawBorder(graphics, width, height, withAlpha(base, borderAlpha), STROKE_MEDIUM, MEDIUM_BORDER_PX);
	}

	private void renderHighTier(Graphics2D graphics, int width, int height)
	{
		Color base = config.highColor();
		if (base == null || base.getAlpha() == 0)
		{
			return;
		}
		boolean strobeOn = ((System.currentTimeMillis() / 110L) % 2L) == 0L;

		int washAlpha = strobeOn ? clampAlpha(base.getAlpha()) : clampAlpha(base.getAlpha() / 4);
		graphics.setColor(withAlpha(base, washAlpha));
		graphics.fillRect(0, 0, width, height);

		int borderAlpha = strobeOn
			? Math.min(255, Math.max(base.getAlpha(), 235))
			: clampAlpha((int) Math.round(base.getAlpha() * 0.85));
		drawBorder(graphics, width, height, withAlpha(base, borderAlpha), STROKE_HIGH, HIGH_BORDER_PX);
	}

	private static void drawBorder(
		Graphics2D graphics,
		int width,
		int height,
		Color color,
		Stroke stroke,
		int thickness)
	{
		Stroke previousStroke = graphics.getStroke();
		graphics.setColor(color);
		graphics.setStroke(stroke);
		int inset = thickness / 2;
		graphics.drawRect(inset, inset, Math.max(1, width - thickness), Math.max(1, height - thickness));
		graphics.setStroke(previousStroke);
	}

	private static Color withAlpha(Color color, int alpha)
	{
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), clampAlpha(alpha));
	}

	private static int clampAlpha(int alpha)
	{
		return Math.max(0, Math.min(255, alpha));
	}
}
