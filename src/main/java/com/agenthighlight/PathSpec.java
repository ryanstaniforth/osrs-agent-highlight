package com.agenthighlight;

import javax.annotation.Nullable;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;

/**
 * The "path" block of a highlights file.
 */
@Value
public class PathSpec
{
	/**
	 * Changes every time the agent wants a new route shown. The route is only sent when this changes.
	 */
	String id;
	/**
	 * Where the route goes, or null to clear the route.
	 */
	@Nullable
	WorldPoint target;
}
