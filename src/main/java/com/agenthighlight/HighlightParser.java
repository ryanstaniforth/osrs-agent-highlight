package com.agenthighlight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.awt.Color;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.runelite.api.coords.WorldPoint;

/**
 * Turns the JSON of a highlights file into a {@link HighlightState}.
 * Bad entries are skipped with a warning so one mistake does not hide everything else.
 */
public final class HighlightParser
{
	public static final String PATH_KEY = "path";

	private HighlightParser()
	{
	}

	public static HighlightState parse(JsonObject root)
	{
		Map<Category, List<HighlightEntry>> entries = new EnumMap<>(Category.class);
		List<String> warnings = new ArrayList<>();

		for (Category category : Category.values())
		{
			JsonElement element = root.get(category.getKey());
			if (element == null || element.isJsonNull())
			{
				continue;
			}
			if (!element.isJsonArray())
			{
				warnings.add("\"" + category.getKey() + "\" must be an array");
				continue;
			}

			JsonArray array = element.getAsJsonArray();
			List<HighlightEntry> list = new ArrayList<>();
			for (int i = 0; i < array.size(); i++)
			{
				String where = category.getKey() + "[" + i + "]";
				try
				{
					list.add(parseEntry(category, i, array.get(i)));
				}
				catch (IllegalArgumentException e)
				{
					warnings.add(where + ": " + e.getMessage());
				}
			}
			entries.put(category, list);
		}

		PathSpec path = null;
		JsonElement pathElement = root.get(PATH_KEY);
		if (pathElement != null && !pathElement.isJsonNull())
		{
			try
			{
				path = parsePath(pathElement);
			}
			catch (IllegalArgumentException e)
			{
				warnings.add("path: " + e.getMessage());
			}
		}

		return new HighlightState(entries, path, warnings);
	}

	private static HighlightEntry parseEntry(Category category, int index, JsonElement element)
	{
		if (!element.isJsonObject())
		{
			throw new IllegalArgumentException("must be an object");
		}
		JsonObject o = element.getAsJsonObject();
		String label = optString(o, "label");
		Color color = optColor(o, "color");

		if (category == Category.TILES)
		{
			WorldPoint point = parsePoint(o);
			return new HighlightEntry(category, index, element.deepCopy(), null, null, label, color, point);
		}

		Integer id = optInt(o, "id");
		String name = optString(o, "name");
		if (id == null && (name == null || name.trim().isEmpty()))
		{
			throw new IllegalArgumentException("needs an \"id\" or a \"name\"");
		}
		return new HighlightEntry(category, index, element.deepCopy(), id, name, label, color, null);
	}

	private static PathSpec parsePath(JsonElement element)
	{
		if (!element.isJsonObject())
		{
			throw new IllegalArgumentException("must be an object");
		}
		JsonObject o = element.getAsJsonObject();
		String id = optString(o, "id");
		if (id == null || id.isEmpty())
		{
			throw new IllegalArgumentException("needs an \"id\"");
		}
		if (!o.has("target"))
		{
			throw new IllegalArgumentException("needs a \"target\" (use null to clear the route)");
		}
		JsonElement target = o.get("target");
		if (target.isJsonNull())
		{
			return new PathSpec(id, null);
		}
		if (!target.isJsonObject())
		{
			throw new IllegalArgumentException("\"target\" must be an object or null");
		}
		return new PathSpec(id, parsePoint(target.getAsJsonObject()));
	}

	private static WorldPoint parsePoint(JsonObject o)
	{
		Integer x = optInt(o, "x");
		Integer y = optInt(o, "y");
		if (x == null || y == null)
		{
			throw new IllegalArgumentException("needs \"x\" and \"y\"");
		}
		Integer plane = optInt(o, "plane");
		int p = plane == null ? 0 : plane;
		if (p < 0 || p > 3)
		{
			throw new IllegalArgumentException("\"plane\" must be 0 to 3");
		}
		return new WorldPoint(x, y, p);
	}

	@Nullable
	private static String optString(JsonObject o, String key)
	{
		JsonElement e = o.get(key);
		if (e == null || e.isJsonNull())
		{
			return null;
		}
		if (!e.isJsonPrimitive())
		{
			throw new IllegalArgumentException("\"" + key + "\" must be text");
		}
		return e.getAsString();
	}

	@Nullable
	private static Integer optInt(JsonObject o, String key)
	{
		JsonElement e = o.get(key);
		if (e == null || e.isJsonNull())
		{
			return null;
		}
		if (e.isJsonPrimitive() && ((JsonPrimitive) e).isNumber())
		{
			double d = e.getAsDouble();
			if (d == Math.rint(d) && Math.abs(d) <= Integer.MAX_VALUE)
			{
				return (int) d;
			}
		}
		throw new IllegalArgumentException("\"" + key + "\" must be a whole number");
	}

	@Nullable
	private static Color optColor(JsonObject o, String key)
	{
		String s = optString(o, key);
		if (s == null)
		{
			return null;
		}
		Color c = parseColor(s);
		if (c == null)
		{
			throw new IllegalArgumentException("\"" + key + "\" must look like #RRGGBB or #AARRGGBB");
		}
		return c;
	}

	/**
	 * Parses #RRGGBB or #AARRGGBB, or returns null.
	 */
	@Nullable
	static Color parseColor(String s)
	{
		String hex = s.trim();
		if (hex.startsWith("#"))
		{
			hex = hex.substring(1);
		}
		if (!hex.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{8}"))
		{
			return null;
		}
		long value = Long.parseLong(hex, 16);
		if (hex.length() == 6)
		{
			return new Color((int) value);
		}
		return new Color((int) value, true);
	}
}
