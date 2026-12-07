package com.agenthighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.google.gson.JsonParser;
import java.awt.Color;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class HighlightParserTest
{
	private static HighlightState parse(String json)
	{
		return HighlightParser.parse(new JsonParser().parse(json).getAsJsonObject());
	}

	@Test
	public void emptyFile()
	{
		HighlightState state = parse("{}");
		assertTrue(state.isEmpty());
		assertTrue(state.getWarnings().isEmpty());
	}

	@Test
	public void fullFile()
	{
		HighlightState state = parse("{"
			+ "\"npcs\": [{\"name\": \"Ankou\", \"label\": \"Task\", \"color\": \"#FF4040\"}],"
			+ "\"objects\": [{\"id\": 10355}],"
			+ "\"tiles\": [{\"x\": 1430, \"y\": 2975, \"label\": \"Toci\"}],"
			+ "\"groundItems\": [{\"name\": \"Bones\"}],"
			+ "\"bankItems\": [{\"name\": \"Diamond\"}, {\"id\": 1617}],"
			+ "\"inventoryItems\": [{\"id\": 4587, \"color\": \"#8000FF00\"}],"
			+ "\"path\": {\"id\": \"p1\", \"target\": {\"x\": 1430, \"y\": 2975, \"plane\": 0}},"
			+ "\"note\": \"unknown keys are ignored\""
			+ "}");

		assertTrue(state.getWarnings().isEmpty());
		assertEquals(1, state.get(Category.NPCS).size());
		HighlightEntry ankou = state.get(Category.NPCS).get(0);
		assertEquals("Task", ankou.getLabel());
		assertEquals(new Color(0xFF4040), ankou.getColor());
		assertEquals(Integer.valueOf(10355), state.get(Category.OBJECTS).get(0).getId());
		assertEquals(new WorldPoint(1430, 2975, 0), state.get(Category.TILES).get(0).getPoint());
		assertEquals(2, state.get(Category.BANK_ITEMS).size());
		assertEquals(0x80, state.get(Category.INVENTORY_ITEMS).get(0).getColor().getAlpha());
		assertEquals("p1", state.getPath().getId());
		assertEquals(new WorldPoint(1430, 2975, 0), state.getPath().getTarget());
	}

	@Test
	public void nameMatchingIgnoresCaseAndIdWins()
	{
		HighlightState state = parse("{\"npcs\": [{\"name\": \"ankou\"}, {\"id\": 7257, \"name\": \"Not used\"}]}");
		assertNotNull(state.find(Category.NPCS, 1, "Ankou"));
		assertNotNull(state.find(Category.NPCS, 7257, "Something else"));
		assertNull(state.find(Category.NPCS, 2, "Not used"));
	}

	@Test
	public void badEntriesAreSkippedWithWarnings()
	{
		HighlightState state = parse("{"
			+ "\"npcs\": [{\"label\": \"no id or name\"}, {\"name\": \"Ankou\"}, 5],"
			+ "\"tiles\": [{\"x\": 1}, {\"x\": 1, \"y\": 2, \"plane\": 9}],"
			+ "\"bankItems\": {\"name\": \"not an array\"},"
			+ "\"objects\": [{\"name\": \"Booth\", \"color\": \"red\"}]"
			+ "}");
		assertEquals(1, state.get(Category.NPCS).size());
		assertEquals(1, state.get(Category.NPCS).get(0).getIndex());
		assertTrue(state.get(Category.TILES).isEmpty());
		assertTrue(state.get(Category.BANK_ITEMS).isEmpty());
		assertTrue(state.get(Category.OBJECTS).isEmpty());
		assertEquals(6, state.getWarnings().size());
	}

	@Test
	public void pathNeedsIdAndTarget()
	{
		assertNull(parse("{\"path\": {\"target\": {\"x\": 1, \"y\": 2}}}").getPath());
		assertNull(parse("{\"path\": {\"id\": \"a\"}}").getPath());
		PathSpec clear = parse("{\"path\": {\"id\": \"a\", \"target\": null}}").getPath();
		assertNotNull(clear);
		assertNull(clear.getTarget());
		assertFalse(parse("{\"path\": {\"id\": \"a\", \"target\": null}}").isEmpty());
	}

	@Test
	public void parseColor()
	{
		assertEquals(new Color(0x12, 0x34, 0x56), HighlightParser.parseColor("#123456"));
		assertEquals(new Color(0x12, 0x34, 0x56, 0x80), HighlightParser.parseColor("#80123456"));
		assertNull(HighlightParser.parseColor("#12345"));
		assertNull(HighlightParser.parseColor("blue"));
	}

	@Test
	public void numbersMustBeWhole()
	{
		HighlightState state = parse("{\"npcs\": [{\"id\": 1.5}]}");
		assertTrue(state.get(Category.NPCS).isEmpty());
		assertEquals(1, state.getWarnings().size());
	}
}
