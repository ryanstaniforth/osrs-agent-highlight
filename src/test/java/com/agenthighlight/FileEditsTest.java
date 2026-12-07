package com.agenthighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

public class FileEditsTest
{
	private static JsonObject obj(String json)
	{
		return new JsonParser().parse(json).getAsJsonObject();
	}

	@Test
	public void removesTheEntryAtItsIndex()
	{
		JsonObject root = obj("{\"npcs\": [{\"name\": \"A\"}, {\"name\": \"B\"}, {\"name\": \"A\"}]}");
		HighlightEntry second = HighlightParser.parse(root).get(Category.NPCS).get(2);
		assertTrue(FileEdits.removeEntry(root, Category.NPCS, second.getIndex(), second.getRaw()));
		assertEquals(obj("{\"npcs\": [{\"name\": \"A\"}, {\"name\": \"B\"}]}"), root);
	}

	@Test
	public void findsTheEntryIfTheFileChangedUnderneath()
	{
		JsonObject before = obj("{\"npcs\": [{\"name\": \"A\"}, {\"name\": \"B\"}]}");
		HighlightEntry b = HighlightParser.parse(before).get(Category.NPCS).get(1);

		// The agent inserted an entry at the start since the panel last refreshed
		JsonObject now = obj("{\"npcs\": [{\"name\": \"New\"}, {\"name\": \"A\"}, {\"name\": \"B\"}]}");
		assertTrue(FileEdits.removeEntry(now, Category.NPCS, b.getIndex(), b.getRaw()));
		assertEquals(obj("{\"npcs\": [{\"name\": \"New\"}, {\"name\": \"A\"}]}"), now);
	}

	@Test
	public void doesNothingIfTheEntryIsGone()
	{
		JsonObject root = obj("{\"npcs\": [{\"name\": \"A\"}]}");
		assertFalse(FileEdits.removeEntry(root, Category.NPCS, 0, obj("{\"name\": \"Z\"}")));
		assertEquals(obj("{\"npcs\": [{\"name\": \"A\"}]}"), root);
	}

	@Test
	public void removingTheLastEntryRemovesTheKey()
	{
		JsonObject root = obj("{\"tiles\": [{\"x\": 1, \"y\": 2}], \"other\": 1}");
		assertTrue(FileEdits.removeEntry(root, Category.TILES, 0, obj("{\"x\": 1, \"y\": 2}")));
		assertEquals(obj("{\"other\": 1}"), root);
	}

	@Test
	public void clearAllKeepsUnknownKeys()
	{
		JsonObject root = obj("{\"npcs\": [], \"bankItems\": [{\"id\": 1}], \"path\": {\"id\": \"a\", \"target\": null}, \"note\": \"keep\"}");
		assertTrue(FileEdits.clearAll(root));
		assertEquals(obj("{\"note\": \"keep\"}"), root);
		assertFalse(FileEdits.clearAll(root));
	}

	@Test
	public void clearCategoryAndPath()
	{
		JsonObject root = obj("{\"groundItems\": [{\"id\": 1}], \"bankItems\": [{\"id\": 1}], \"path\": {\"id\": \"a\", \"target\": null}}");
		assertTrue(FileEdits.clearCategory(root, Category.GROUND_ITEMS));
		assertTrue(FileEdits.removePath(root));
		assertEquals(obj("{\"bankItems\": [{\"id\": 1}]}"), root);
	}
}
