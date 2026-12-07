package com.agenthighlight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Shape;
import java.awt.Stroke;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.ui.overlay.outline.ModelOutlineRenderer;
import net.runelite.client.util.ColorUtil;

/**
 * Draws tiles, objects, ground items and NPC labels in the game world.
 * NPC outlines themselves are drawn by RuneLite's NPC overlay service.
 */
public class WorldOverlay extends Overlay
{
	private static final Stroke STROKE = new BasicStroke(2);
	private static final int LINE_HEIGHT = 14;

	private final Client client;
	private final SceneTracker tracker;
	private final AgentHighlightConfig config;
	private final ModelOutlineRenderer outlineRenderer;

	@Inject
	WorldOverlay(Client client, SceneTracker tracker, AgentHighlightConfig config, ModelOutlineRenderer outlineRenderer)
	{
		this.client = client;
		this.tracker = tracker;
		this.config = config;
		this.outlineRenderer = outlineRenderer;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return null;
		}

		if (config.showTiles())
		{
			renderTiles(graphics, wv);
		}
		if (config.showObjects())
		{
			renderObjects(graphics, wv);
		}
		if (config.showGroundItems())
		{
			renderGroundItems(graphics, wv);
		}
		if (config.showNpcs() && config.showLabels())
		{
			renderNpcLabels(graphics);
		}
		return null;
	}

	private void renderTiles(Graphics2D graphics, WorldView wv)
	{
		for (HighlightEntry entry : tracker.getState().get(Category.TILES))
		{
			Color color = colorOf(entry, config.tileColor());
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
				Polygon poly = Perspective.getCanvasTilePoly(client, lp);
				if (poly != null)
				{
					OverlayUtil.renderPolygon(graphics, poly, color, fill(color), STROKE);
				}
				if (config.showLabels() && entry.getLabel() != null)
				{
					Point text = Perspective.getCanvasTextLocation(client, graphics, lp, entry.getLabel(), 0);
					if (text != null)
					{
						OverlayUtil.renderTextLocation(graphics, text, entry.getLabel(), color);
					}
				}
			}
		}
	}

	private void renderObjects(Graphics2D graphics, WorldView wv)
	{
		AgentHighlightConfig.Style style = config.objectStyle();
		for (SceneTracker.TrackedObject tracked : tracker.getObjects())
		{
			TileObject object = tracked.getObject();
			if (object.getPlane() != wv.getPlane())
			{
				continue;
			}
			HighlightEntry entry = tracked.getEntry();
			Color color = colorOf(entry, config.objectColor());

			switch (style)
			{
				case OUTLINE:
					outlineRenderer.drawOutline(object, 2, color, 4);
					break;
				case HULL:
					Shape hull = object instanceof GameObject ? ((GameObject) object).getConvexHull() : object.getClickbox();
					if (hull != null)
					{
						OverlayUtil.renderPolygon(graphics, hull, color, fill(color), STROKE);
					}
					break;
				case TILE:
					Polygon poly = object.getCanvasTilePoly();
					if (poly != null)
					{
						OverlayUtil.renderPolygon(graphics, poly, color, fill(color), STROKE);
					}
					break;
			}

			if (config.showLabels() && entry.getLabel() != null)
			{
				Point text = object.getCanvasTextLocation(graphics, entry.getLabel(), 0);
				if (text != null)
				{
					OverlayUtil.renderTextLocation(graphics, text, entry.getLabel(), color);
				}
			}
		}
	}

	private void renderGroundItems(Graphics2D graphics, WorldView wv)
	{
		// Several matching items can share a tile: outline the tile once and stack their text
		Map<Tile, Integer> linesOnTile = new HashMap<>();
		for (SceneTracker.TrackedItem tracked : tracker.getGroundItems())
		{
			Tile tile = tracked.getTile();
			if (tile.getPlane() != wv.getPlane())
			{
				continue;
			}
			LocalPoint lp = tile.getLocalLocation();
			if (lp == null)
			{
				continue;
			}
			HighlightEntry entry = tracked.getEntry();
			Color color = colorOf(entry, config.groundItemColor());

			int line = linesOnTile.merge(tile, 1, Integer::sum) - 1;
			if (line == 0)
			{
				Polygon poly = Perspective.getCanvasTilePoly(client, lp);
				if (poly != null)
				{
					OverlayUtil.renderPolygon(graphics, poly, color, fill(color), STROKE);
				}
			}

			String text = tracked.getName();
			int quantity = tracked.getItem().getQuantity();
			if (quantity > 1)
			{
				text += " (" + quantity + ")";
			}
			if (config.showLabels() && entry.getLabel() != null)
			{
				text += " – " + entry.getLabel();
			}
			Point location = Perspective.getCanvasTextLocation(client, graphics, lp, text, 0);
			if (location != null)
			{
				Point shifted = new Point(location.getX(), location.getY() - line * LINE_HEIGHT);
				OverlayUtil.renderTextLocation(graphics, shifted, text, color);
			}
		}
	}

	private void renderNpcLabels(Graphics2D graphics)
	{
		for (Map.Entry<NPC, HighlightEntry> e : tracker.getNpcs().entrySet())
		{
			String label = e.getValue().getLabel();
			if (label == null)
			{
				continue;
			}
			NPC npc = e.getKey();
			Point text = npc.getCanvasTextLocation(graphics, label, npc.getLogicalHeight() + 40);
			if (text != null)
			{
				OverlayUtil.renderTextLocation(graphics, text, label, colorOf(e.getValue(), config.npcColor()));
			}
		}
	}

	static Color colorOf(HighlightEntry entry, Color fallback)
	{
		return Objects.requireNonNullElse(entry.getColor(), fallback);
	}

	private static Color fill(Color color)
	{
		return ColorUtil.colorWithAlpha(color, color.getAlpha() / 8);
	}
}
