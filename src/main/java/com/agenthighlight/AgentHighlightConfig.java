package com.agenthighlight;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(AgentHighlightConfig.GROUP)
public interface AgentHighlightConfig extends Config
{
	String GROUP = "agent-highlight";

	enum Style
	{
		OUTLINE,
		HULL,
		TILE,
	}

	@ConfigSection(name = "Highlights", description = "Which kinds of highlight to show", position = 0)
	String highlightsSection = "highlights";

	@ConfigSection(name = "Colours", description = "Colours used when an entry has no colour of its own", position = 1)
	String coloursSection = "colours";

	@ConfigSection(name = "Shortest Path", description = "Routes sent to the Shortest Path plugin", position = 2)
	String pathSection = "path";

	@ConfigItem(keyName = "showNpcs", name = "NPCs", description = "Highlight NPCs from the file", section = highlightsSection, position = 0)
	default boolean showNpcs()
	{
		return true;
	}

	@ConfigItem(keyName = "npcStyle", name = "NPC style", description = "How highlighted NPCs are drawn", section = highlightsSection, position = 1)
	default Style npcStyle()
	{
		return Style.OUTLINE;
	}

	@ConfigItem(keyName = "showObjects", name = "Objects", description = "Highlight objects from the file", section = highlightsSection, position = 2)
	default boolean showObjects()
	{
		return true;
	}

	@ConfigItem(keyName = "objectStyle", name = "Object style", description = "How highlighted objects are drawn", section = highlightsSection, position = 3)
	default Style objectStyle()
	{
		return Style.OUTLINE;
	}

	@ConfigItem(keyName = "showTiles", name = "Tiles", description = "Highlight tiles from the file", section = highlightsSection, position = 4)
	default boolean showTiles()
	{
		return true;
	}

	@ConfigItem(keyName = "tilesOnMinimap", name = "Tiles on minimap", description = "Also mark highlighted tiles on the minimap", section = highlightsSection, position = 5)
	default boolean tilesOnMinimap()
	{
		return true;
	}

	@ConfigItem(keyName = "showGroundItems", name = "Ground items", description = "Highlight ground items from the file", section = highlightsSection, position = 6)
	default boolean showGroundItems()
	{
		return true;
	}

	@ConfigItem(keyName = "showBankItems", name = "Bank items", description = "Highlight bank items from the file", section = highlightsSection, position = 7)
	default boolean showBankItems()
	{
		return true;
	}

	@ConfigItem(keyName = "showInventoryItems", name = "Inventory items", description = "Highlight inventory items from the file", section = highlightsSection, position = 8)
	default boolean showInventoryItems()
	{
		return true;
	}

	@ConfigItem(keyName = "showLabels", name = "Labels", description = "Show each entry's label in the game world", section = highlightsSection, position = 9)
	default boolean showLabels()
	{
		return true;
	}

	@Alpha
	@ConfigItem(keyName = "npcColor", name = "NPCs", description = "Default NPC colour", section = coloursSection, position = 0)
	default Color npcColor()
	{
		return new Color(255, 200, 0);
	}

	@Alpha
	@ConfigItem(keyName = "objectColor", name = "Objects", description = "Default object colour", section = coloursSection, position = 1)
	default Color objectColor()
	{
		return new Color(0, 220, 255);
	}

	@Alpha
	@ConfigItem(keyName = "tileColor", name = "Tiles", description = "Default tile colour", section = coloursSection, position = 2)
	default Color tileColor()
	{
		return new Color(255, 0, 220);
	}

	@Alpha
	@ConfigItem(keyName = "groundItemColor", name = "Ground items", description = "Default ground item colour", section = coloursSection, position = 3)
	default Color groundItemColor()
	{
		return new Color(0, 255, 120);
	}

	@Alpha
	@ConfigItem(keyName = "itemColor", name = "Bank & inventory items", description = "Default bank and inventory item colour", section = coloursSection, position = 4)
	default Color itemColor()
	{
		return new Color(255, 140, 0);
	}

	@ConfigItem(
		keyName = "forwardPaths",
		name = "Send routes",
		description = "Send the file's path to the Shortest Path plugin when its id changes",
		section = pathSection,
		position = 0
	)
	default boolean forwardPaths()
	{
		return true;
	}
}
