package com.agenthighlight;

import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

/**
 * Marks highlighted tiles on the minimap.
 */
public class MinimapOverlay extends Overlay
{
	private final Client client;
	private final SceneTracker tracker;
	private final AgentHighlightConfig config;

	@Inject
	MinimapOverlay(Client client, SceneTracker tracker, AgentHighlightConfig config)
	{
		this.client = client;
		this.tracker = tracker;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showTiles() || !config.tilesOnMinimap())
		{
			return null;
		}
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return null;
		}
		for (HighlightEntry entry : tracker.getState().get(Category.TILES))
		{
			for (WorldPoint point : WorldPoint.toLocalInstance(wv, entry.getPoint()))
			{
				if (point.getPlane() != wv.getPlane())
				{
					continue;
				}
				LocalPoint lp = LocalPoint.fromWorld(wv, point);
				if (lp == null)
				{
					continue;
				}
				Point mini = Perspective.localToMinimap(client, lp);
				if (mini != null)
				{
					OverlayUtil.renderMinimapLocation(graphics, mini, WorldOverlay.colorOf(entry, config.tileColor()));
				}
			}
		}
		return null;
	}
}
