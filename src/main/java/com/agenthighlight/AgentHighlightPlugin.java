package com.agenthighlight;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Function;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.events.DecorativeObjectDespawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GroundObjectDespawned;
import net.runelite.api.events.GroundObjectSpawned;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.NpcChanged;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.WallObjectDespawned;
import net.runelite.api.events.WallObjectSpawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.npcoverlay.HighlightedNpc;
import net.runelite.client.game.npcoverlay.NpcOverlayService;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "Agent Highlight",
	description = "Lets an AI agent highlight NPCs, objects, tiles and items, and show routes, by writing a local JSON file",
	tags = {"ai", "agent", "highlight", "marker", "npc", "tile", "item", "bank", "path", "route", "claude"},
	internalName = "agent-highlight"
)
public class AgentHighlightPlugin extends Plugin implements AgentHighlightPanel.Actions
{
	private static final String SHORTEST_PATH = "shortestpath";

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private EventBus eventBus;

	@Inject
	private AgentHighlightConfig config;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private NpcOverlayService npcOverlayService;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ItemManager itemManager;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private Gson gson;

	@Inject
	private SceneTracker tracker;

	@Inject
	private WorldOverlay worldOverlay;

	@Inject
	private MinimapOverlay minimapOverlay;

	private ItemWidgetOverlay bankOverlay;
	private ItemWidgetOverlay inventoryOverlay;
	private AgentHighlightPanel panel;
	private NavigationButton navButton;
	private HighlightFileStore store;

	// Client thread only
	private PathTracker pathTracker;
	private PathTracker.Action pendingPath;

	// Swing thread only
	private HighlightState panelState = HighlightState.EMPTY;

	private final Function<NPC, HighlightedNpc> npcHighlighter = this::highlightNpc;

	@Provides
	AgentHighlightConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(AgentHighlightConfig.class);
	}

	@Override
	protected void startUp() throws Exception
	{
		pathTracker = new PathTracker();
		pendingPath = null;

		bankOverlay = new ItemWidgetOverlay(Category.BANK_ITEMS, tracker, itemManager, config::showBankItems, config::itemColor);
		inventoryOverlay = new ItemWidgetOverlay(Category.INVENTORY_ITEMS, tracker, itemManager, config::showInventoryItems, config::itemColor);
		overlayManager.add(worldOverlay);
		overlayManager.add(minimapOverlay);
		overlayManager.add(bankOverlay);
		overlayManager.add(inventoryOverlay);
		npcOverlayService.registerHighlighter(npcHighlighter);

		panel = new AgentHighlightPanel(this);
		BufferedImage icon = ImageUtil.loadImageResource(AgentHighlightPlugin.class, "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("Agent Highlight")
			.icon(icon)
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		store = new HighlightFileStore(getPluginDirectory(), gson, executor, this::onSnapshot);
		store.start();
		log.debug("Agent Highlight started");
	}

	@Override
	protected void shutDown() throws Exception
	{
		if (store != null)
		{
			store.stop();
			store = null;
		}
		npcOverlayService.unregisterHighlighter(npcHighlighter);
		overlayManager.remove(worldOverlay);
		overlayManager.remove(minimapOverlay);
		overlayManager.remove(bankOverlay);
		overlayManager.remove(inventoryOverlay);
		clientToolbar.removeNavigation(navButton);
		clientThread.invokeLater(() ->
		{
			tracker.setState(HighlightState.EMPTY);
			tracker.clear();
		});
		panelState = HighlightState.EMPTY;
		pendingPath = null;
		log.debug("Agent Highlight stopped");
	}

	/**
	 * Called on the executor thread each time the file is read.
	 */
	private void onSnapshot(HighlightFileStore.Snapshot snapshot)
	{
		HighlightState state = snapshot.getState();
		if (state != null)
		{
			clientThread.invokeLater(() -> applyState(state));
		}
		LocalTime readAt = LocalTime.ofInstant(snapshot.getReadAt(), ZoneId.systemDefault());
		SwingUtilities.invokeLater(() ->
		{
			if (state != null)
			{
				panelState = state;
			}
			if (panel != null)
			{
				panel.update(panelState, snapshot.getError(), snapshot.isFileExists(), readAt);
			}
		});
	}

	private void applyState(HighlightState state)
	{
		if (store == null)
		{
			// Plugin has stopped
			return;
		}
		tracker.setState(state);
		npcOverlayService.rebuild();

		PathTracker.Action action = pathTracker.update(state.getPath());
		if (action.getKind() != PathTracker.Kind.NONE && config.forwardPaths())
		{
			pendingPath = action;
			sendPendingPath();
		}
	}

	/**
	 * Sends the waiting route once the player is logged in, so Shortest Path knows where they are.
	 */
	private void sendPendingPath()
	{
		if (pendingPath == null || client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}
		if (pendingPath.getKind() == PathTracker.Kind.SHOW)
		{
			Map<String, Object> data = new HashMap<>();
			data.put("target", pendingPath.getTarget());
			eventBus.post(new PluginMessage(SHORTEST_PATH, "path", data));
		}
		else
		{
			clearRoute();
		}
		pendingPath = null;
	}

	private void clearRoute()
	{
		eventBus.post(new PluginMessage(SHORTEST_PATH, "clear", new HashMap<>()));
	}

	private HighlightedNpc highlightNpc(NPC npc)
	{
		if (!config.showNpcs())
		{
			return null;
		}
		// Matched here rather than read from the tracker: the overlay service can see a new NPC
		// before this plugin's spawn handler has run
		HighlightEntry entry = tracker.getState().find(Category.NPCS, npc.getId(), npc.getName());
		if (entry == null)
		{
			return null;
		}
		AgentHighlightConfig.Style style = config.npcStyle();
		return HighlightedNpc.builder()
			.npc(npc)
			.highlightColor(WorldOverlay.colorOf(entry, config.npcColor()))
			.outline(style == AgentHighlightConfig.Style.OUTLINE)
			.hull(style == AgentHighlightConfig.Style.HULL)
			.tile(style == AgentHighlightConfig.Style.TILE)
			.outlineFeather(4)
			.build();
	}

	// Sidebar panel actions, called on the Swing thread

	@Override
	public void removeEntry(HighlightEntry entry)
	{
		if (store != null)
		{
			store.removeEntry(entry);
		}
	}

	@Override
	public void clearCategory(Category category)
	{
		if (store != null)
		{
			store.clearCategory(category);
		}
	}

	@Override
	public void removePath()
	{
		if (store != null)
		{
			store.removePath();
		}
		clientThread.invokeLater(() ->
		{
			pendingPath = null;
			clearRoute();
		});
	}

	@Override
	public void clearAll()
	{
		boolean hadPath = panelState.getPath() != null;
		if (store != null)
		{
			store.clearAll();
		}
		if (hadPath)
		{
			clientThread.invokeLater(() ->
			{
				pendingPath = null;
				clearRoute();
			});
		}
	}

	// Game events

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOADING:
				tracker.sceneUnloading();
				break;
			case LOGIN_SCREEN:
			case HOPPING:
				tracker.clear();
				break;
			case LOGGED_IN:
				sendPendingPath();
				break;
			default:
				break;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (AgentHighlightConfig.GROUP.equals(event.getGroup()))
		{
			clientThread.invokeLater(npcOverlayService::rebuild);
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		tracker.npcSpawned(event.getNpc());
	}

	@Subscribe
	public void onNpcChanged(NpcChanged event)
	{
		tracker.npcSpawned(event.getNpc());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		tracker.npcDespawned(event.getNpc());
	}

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		tracker.objectSpawned(event.getGameObject());
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		tracker.objectDespawned(event.getGameObject());
	}

	@Subscribe
	public void onWallObjectSpawned(WallObjectSpawned event)
	{
		tracker.objectSpawned(event.getWallObject());
	}

	@Subscribe
	public void onWallObjectDespawned(WallObjectDespawned event)
	{
		tracker.objectDespawned(event.getWallObject());
	}

	@Subscribe
	public void onDecorativeObjectSpawned(DecorativeObjectSpawned event)
	{
		tracker.objectSpawned(event.getDecorativeObject());
	}

	@Subscribe
	public void onDecorativeObjectDespawned(DecorativeObjectDespawned event)
	{
		tracker.objectDespawned(event.getDecorativeObject());
	}

	@Subscribe
	public void onGroundObjectSpawned(GroundObjectSpawned event)
	{
		tracker.objectSpawned(event.getGroundObject());
	}

	@Subscribe
	public void onGroundObjectDespawned(GroundObjectDespawned event)
	{
		tracker.objectDespawned(event.getGroundObject());
	}

	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		tracker.itemSpawned(event.getTile(), event.getItem());
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		tracker.itemDespawned(event.getItem());
	}
}
