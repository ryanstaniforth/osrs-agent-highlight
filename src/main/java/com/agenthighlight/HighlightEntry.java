package com.agenthighlight;

import com.google.gson.JsonElement;
import java.awt.Color;
import java.util.Locale;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;

/**
 * One parsed entry from a highlights file.
 * Named entries (NPCs, objects, items) have an id and/or a name; tile entries have a point.
 */
@Value
public class HighlightEntry
{
	Category category;
	/**
	 * Position of the entry in its JSON array, used to remove it again.
	 */
	int index;
	/**
	 * The entry exactly as it appeared in the file, used to check a removal targets the same entry.
	 */
	JsonElement raw;
	@Nullable
	Integer id;
	@Nullable
	String name;
	@Nullable
	String label;
	@Nullable
	Color color;
	@Nullable
	WorldPoint point;

	/**
	 * Whether this entry matches a thing with the given id and name.
	 * An entry with an id matches on the id only; otherwise the name is compared, ignoring case.
	 */
	public boolean matches(int otherId, @Nullable String otherName)
	{
		if (id != null)
		{
			return id == otherId;
		}
		return name != null && otherName != null && normalise(name).equals(normalise(otherName));
	}

	/**
	 * Short text for the sidebar panel.
	 */
	public String describe()
	{
		String what;
		if (point != null)
		{
			what = point.getX() + ", " + point.getY() + ", " + point.getPlane();
		}
		else if (name != null && id != null)
		{
			what = name + " (" + id + ")";
		}
		else if (name != null)
		{
			what = name;
		}
		else
		{
			what = "id " + id;
		}
		return label == null ? what : what + " – " + label;
	}

	static String normalise(String s)
	{
		return s.trim().toLowerCase(Locale.ROOT);
	}
}
