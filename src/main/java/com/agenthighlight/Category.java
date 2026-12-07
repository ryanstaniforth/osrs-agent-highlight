package com.agenthighlight;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The lists a highlights file can contain, with the JSON key each is stored under.
 */
@Getter
@RequiredArgsConstructor
public enum Category
{
	NPCS("npcs", "NPCs"),
	OBJECTS("objects", "Objects"),
	TILES("tiles", "Tiles"),
	GROUND_ITEMS("groundItems", "Ground items"),
	BANK_ITEMS("bankItems", "Bank items"),
	INVENTORY_ITEMS("inventoryItems", "Inventory items");

	private final String key;
	private final String displayName;
}
