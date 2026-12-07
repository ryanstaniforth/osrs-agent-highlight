package com.agenthighlight;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Getter;
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.TileItem;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.client.game.ItemManager;

/**
 * Keeps track of the things in the scene that match the current highlights.
 * Updated from spawn and despawn events, and rescanned once whenever the file changes.
 * Only used on the client thread.
 */
@Singleton
public class SceneTracker
{
	@Value
	public static class TrackedObject
	{
		TileObject object;
		HighlightEntry entry;
	}

	@Value
	public static class TrackedItem
	{
		Tile tile;
		TileItem item;
		HighlightEntry entry;
		String name;
	}

	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	private HighlightState state = HighlightState.EMPTY;

	@Getter
	private final Map<NPC, HighlightEntry> npcs = new IdentityHashMap<>();
	private final Map<TileObject, TrackedObject> objects = new IdentityHashMap<>();
	private final Map<TileItem, TrackedItem> groundItems = new IdentityHashMap<>();
	private final Map<Category, Map<Integer, Optional<HighlightEntry>>> itemMatchCache = new HashMap<>();

	public HighlightState getState()
	{
		return state;
	}

	public Iterable<TrackedObject> getObjects()
	{
		return Collections.unmodifiableCollection(objects.values());
	}

	public Iterable<TrackedItem> getGroundItems()
	{
		return Collections.unmodifiableCollection(groundItems.values());
	}

	/**
	 * Applies a new version of the file and rescans the scene once.
	 */
	public void setState(HighlightState newState)
	{
		state = newState;
		itemMatchCache.clear();
		rescan();
	}

	public void clear()
	{
		npcs.clear();
		objects.clear();
		groundItems.clear();
		itemMatchCache.clear();
	}

	/**
	 * Forgets things tied to the loaded scene. Their spawn events fire again once the new scene loads.
	 */
	public void sceneUnloading()
	{
		objects.clear();
		groundItems.clear();
	}

	public void rescan()
	{
		clear();
		WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return;
		}

		if (!state.get(Category.NPCS).isEmpty())
		{
			for (NPC npc : wv.npcs())
			{
				npcSpawned(npc);
			}
		}

		boolean wantObjects = !state.get(Category.OBJECTS).isEmpty();
		boolean wantItems = !state.get(Category.GROUND_ITEMS).isEmpty();
		if (!wantObjects && !wantItems)
		{
			return;
		}

		Scene scene = wv.getScene();
		Tile[][][] tiles = scene == null ? null : scene.getTiles();
		if (tiles == null)
		{
			return;
		}
		for (Tile[][] plane : tiles)
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
				{
					if (tile == null)
					{
						continue;
					}
					if (wantObjects)
					{
						for (TileObject o : tile.getGameObjects())
						{
							objectSpawned(o);
						}
						objectSpawned(tile.getWallObject());
						objectSpawned(tile.getDecorativeObject());
						objectSpawned(tile.getGroundObject());
					}
					if (wantItems && tile.getGroundItems() != null)
					{
						for (TileItem item : tile.getGroundItems())
						{
							itemSpawned(tile, item);
						}
					}
				}
			}
		}
	}

	public void npcSpawned(NPC npc)
	{
		if (npc == null)
		{
			return;
		}
		HighlightEntry entry = state.find(Category.NPCS, npc.getId(), npc.getName());
		if (entry != null)
		{
			npcs.put(npc, entry);
		}
		else
		{
			npcs.remove(npc);
		}
	}

	public void npcDespawned(NPC npc)
	{
		npcs.remove(npc);
	}

	public void objectSpawned(@Nullable TileObject object)
	{
		if (object == null || state.get(Category.OBJECTS).isEmpty())
		{
			return;
		}
		ObjectComposition composition = client.getObjectDefinition(object.getId());
		if (composition == null)
		{
			return;
		}
		HighlightEntry entry = state.find(Category.OBJECTS, object.getId(), composition.getName());
		if (entry == null && composition.getImpostorIds() != null)
		{
			ObjectComposition impostor = composition.getImpostor();
			if (impostor != null)
			{
				entry = state.find(Category.OBJECTS, impostor.getId(), impostor.getName());
			}
		}
		if (entry != null)
		{
			objects.put(object, new TrackedObject(object, entry));
		}
	}

	public void objectDespawned(@Nullable TileObject object)
	{
		if (object != null)
		{
			objects.remove(object);
		}
	}

	public void itemSpawned(Tile tile, TileItem item)
	{
		if (state.get(Category.GROUND_ITEMS).isEmpty())
		{
			return;
		}
		Optional<HighlightEntry> entry = matchItem(Category.GROUND_ITEMS, item.getId());
		if (entry.isPresent())
		{
			String name = itemManager.getItemComposition(itemManager.canonicalize(item.getId())).getName();
			groundItems.put(item, new TrackedItem(tile, item, entry.get(), name));
		}
	}

	public void itemDespawned(TileItem item)
	{
		groundItems.remove(item);
	}

	/**
	 * The entry matching an item id in a category, if any. Noted items and bank placeholders
	 * match their normal item. Results are cached until the file changes.
	 */
	public Optional<HighlightEntry> matchItem(Category category, int itemId)
	{
		List<HighlightEntry> entries = state.get(category);
		if (entries.isEmpty())
		{
			return Optional.empty();
		}
		return itemMatchCache
			.computeIfAbsent(category, c -> new HashMap<>())
			.computeIfAbsent(itemId, id ->
			{
				int canonical = itemManager.canonicalize(id);
				String name = itemManager.getItemComposition(canonical).getName();
				HighlightEntry e = state.find(category, canonical, name);
				if (e == null && canonical != id)
				{
					e = state.find(category, id, name);
				}
				return Optional.ofNullable(e);
			});
	}
}
