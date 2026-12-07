package com.agenthighlight;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * Everything read from one version of the highlights file. Immutable once built.
 */
public class HighlightState
{
	public static final HighlightState EMPTY = new HighlightState(new EnumMap<>(Category.class), null, Collections.emptyList());

	private final Map<Category, List<HighlightEntry>> entries;
	@Getter
	@Nullable
	private final PathSpec path;
	/**
	 * Problems with individual entries that were skipped. The rest of the file still applies.
	 */
	@Getter
	private final List<String> warnings;

	HighlightState(Map<Category, List<HighlightEntry>> entries, @Nullable PathSpec path, List<String> warnings)
	{
		EnumMap<Category, List<HighlightEntry>> copy = new EnumMap<>(Category.class);
		for (Category c : Category.values())
		{
			List<HighlightEntry> list = entries.get(c);
			copy.put(c, list == null ? Collections.emptyList() : Collections.unmodifiableList(list));
		}
		this.entries = Collections.unmodifiableMap(copy);
		this.path = path;
		this.warnings = Collections.unmodifiableList(warnings);
	}

	public List<HighlightEntry> get(Category category)
	{
		return entries.get(category);
	}

	public boolean isEmpty()
	{
		return path == null && entries.values().stream().allMatch(List::isEmpty);
	}

	/**
	 * The first entry in the category that matches the id and name, or null.
	 */
	@Nullable
	public HighlightEntry find(Category category, int id, @Nullable String name)
	{
		for (HighlightEntry e : entries.get(category))
		{
			if (e.matches(id, name))
			{
				return e;
			}
		}
		return null;
	}
}
