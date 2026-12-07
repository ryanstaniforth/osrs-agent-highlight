package com.agenthighlight;

import static org.junit.Assert.assertEquals;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class PathTrackerTest
{
	private static final WorldPoint TOCI = new WorldPoint(1430, 2975, 0);
	private static final WorldPoint NARDOK = new WorldPoint(3324, 9398, 0);

	@Test
	public void firstReadOnlyRemembersTheId()
	{
		PathTracker tracker = new PathTracker();
		assertEquals(PathTracker.Kind.NONE, tracker.update(new PathSpec("a", TOCI)).getKind());
		// Same id again: still nothing
		assertEquals(PathTracker.Kind.NONE, tracker.update(new PathSpec("a", TOCI)).getKind());
	}

	@Test
	public void newIdSendsTheRouteOnce()
	{
		PathTracker tracker = new PathTracker();
		tracker.update(new PathSpec("a", TOCI));

		PathTracker.Action action = tracker.update(new PathSpec("b", NARDOK));
		assertEquals(PathTracker.Kind.SHOW, action.getKind());
		assertEquals(NARDOK, action.getTarget());

		assertEquals(PathTracker.Kind.NONE, tracker.update(new PathSpec("b", NARDOK)).getKind());
	}

	@Test
	public void sameIdWithDifferentTargetIsIgnored()
	{
		PathTracker tracker = new PathTracker();
		tracker.update(new PathSpec("a", TOCI));
		assertEquals(PathTracker.Kind.NONE, tracker.update(new PathSpec("a", NARDOK)).getKind());
	}

	@Test
	public void nullTargetClearsTheRoute()
	{
		PathTracker tracker = new PathTracker();
		tracker.update(null);
		assertEquals(PathTracker.Kind.CLEAR, tracker.update(new PathSpec("c", null)).getKind());
	}

	@Test
	public void firstReadWithoutAPathThenAPathSendsIt()
	{
		PathTracker tracker = new PathTracker();
		tracker.update(null);
		assertEquals(PathTracker.Kind.SHOW, tracker.update(new PathSpec("a", TOCI)).getKind());
	}

	@Test
	public void removingThePathBlockKeepsTheIdSoReaddingDoesNothing()
	{
		PathTracker tracker = new PathTracker();
		tracker.update(null);
		assertEquals(PathTracker.Kind.SHOW, tracker.update(new PathSpec("a", TOCI)).getKind());
		assertEquals(PathTracker.Kind.NONE, tracker.update(null).getKind());
		assertEquals(PathTracker.Kind.NONE, tracker.update(new PathSpec("a", TOCI)).getKind());
	}
}
