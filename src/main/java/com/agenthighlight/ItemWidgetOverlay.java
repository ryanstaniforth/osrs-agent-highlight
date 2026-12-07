package com.agenthighlight;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.runelite.api.widgets.WidgetItem;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.overlay.WidgetItemOverlay;

/**
 * Outlines matching items in the bank or the inventory.
 */
public class ItemWidgetOverlay extends WidgetItemOverlay
{
	private final Category category;
	private final SceneTracker tracker;
	private final ItemManager itemManager;
	private final BooleanSupplier enabled;
	private final Supplier<Color> defaultColor;

	ItemWidgetOverlay(Category category, SceneTracker tracker, ItemManager itemManager,
		BooleanSupplier enabled, Supplier<Color> defaultColor)
	{
		this.category = category;
		this.tracker = tracker;
		this.itemManager = itemManager;
		this.enabled = enabled;
		this.defaultColor = defaultColor;
		if (category == Category.BANK_ITEMS)
		{
			showOnBank();
		}
		else
		{
			showOnInventory();
		}
	}

	@Override
	public void renderItemOverlay(Graphics2D graphics, int itemId, WidgetItem widgetItem)
	{
		if (!enabled.getAsBoolean())
		{
			return;
		}
		Optional<HighlightEntry> entry = tracker.matchItem(category, itemId);
		if (entry.isEmpty())
		{
			return;
		}
		Color color = WorldOverlay.colorOf(entry.get(), defaultColor.get());
		BufferedImage outline = itemManager.getItemOutline(itemId, widgetItem.getQuantity(), color);
		Rectangle bounds = widgetItem.getCanvasBounds();
		graphics.drawImage(outline, (int) bounds.getX(), (int) bounds.getY(), null);
	}
}
