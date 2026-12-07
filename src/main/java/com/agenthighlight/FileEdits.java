package com.agenthighlight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Changes the sidebar panel makes to a highlights file. They work on the newest copy of the file,
 * keep anything they don't touch (including keys this plugin doesn't know), and never add anything.
 */
public final class FileEdits
{
	private FileEdits()
	{
	}

	/**
	 * Removes one entry. The entry at {@code index} is removed if it still equals {@code expected};
	 * otherwise the first entry equal to {@code expected} is removed, in case the file changed.
	 *
	 * @return whether an entry was removed
	 */
	public static boolean removeEntry(JsonObject root, Category category, int index, JsonElement expected)
	{
		JsonElement element = root.get(category.getKey());
		if (element == null || !element.isJsonArray())
		{
			return false;
		}
		JsonArray array = element.getAsJsonArray();

		int target = -1;
		if (index >= 0 && index < array.size() && array.get(index).equals(expected))
		{
			target = index;
		}
		else
		{
			for (int i = 0; i < array.size(); i++)
			{
				if (array.get(i).equals(expected))
				{
					target = i;
					break;
				}
			}
		}

		if (target < 0)
		{
			return false;
		}
		array.remove(target);
		if (array.size() == 0)
		{
			root.remove(category.getKey());
		}
		return true;
	}

	public static boolean clearCategory(JsonObject root, Category category)
	{
		return root.remove(category.getKey()) != null;
	}

	public static boolean removePath(JsonObject root)
	{
		return root.remove(HighlightParser.PATH_KEY) != null;
	}

	/**
	 * Removes every highlight list and the path.
	 */
	public static boolean clearAll(JsonObject root)
	{
		boolean changed = removePath(root);
		for (Category c : Category.values())
		{
			changed |= clearCategory(root, c);
		}
		return changed;
	}
}
