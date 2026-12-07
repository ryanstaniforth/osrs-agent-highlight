package com.agenthighlight;

import java.util.Objects;
import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;

/**
 * Decides when a path from the file should be sent to Shortest Path.
 * <p>
 * The plugin never writes the path back to the file. Instead it remembers the last path id it saw,
 * in memory only, and sends the route once when the id changes.
 * <ul>
 * <li>The first file read after startup only records the id. Restarting the client does not
 * redraw an old route.</li>
 * <li>A changed id with a target sends the route; with a null target it clears the route.</li>
 * <li>Removing the path block does nothing, and does not forget the id, so putting the same block
 * back does not send it again.</li>
 * </ul>
 */
public class PathTracker
{
	public enum Kind
	{
		NONE,
		SHOW,
		CLEAR,
	}

	@Value
	public static class Action
	{
		static final Action NONE = new Action(Kind.NONE, null);

		Kind kind;
		@Nullable
		WorldPoint target;
	}

	private boolean primed;
	@Nullable
	private String lastId;

	/**
	 * Called with the path block of every successfully read file, or null when it has none.
	 */
	public Action update(@Nullable PathSpec path)
	{
		if (!primed)
		{
			primed = true;
			lastId = path == null ? null : path.getId();
			return Action.NONE;
		}

		if (path == null || Objects.equals(path.getId(), lastId))
		{
			return Action.NONE;
		}

		lastId = path.getId();
		return path.getTarget() == null
			? new Action(Kind.CLEAR, null)
			: new Action(Kind.SHOW, path.getTarget());
	}
}
