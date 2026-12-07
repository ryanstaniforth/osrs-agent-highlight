package com.agenthighlight;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.Filepath;

/**
 * Watches the highlights file and applies the sidebar panel's removals to it.
 * All disk access runs on the shared executor, never on the client thread.
 */
@Slf4j
public class HighlightFileStore
{
	public static final String FILE_NAME = "highlights.json";
	public static final String AGENTS_FILE_NAME = "AGENTS.md";
	private static final String AGENTS_RESOURCE = "/com/agenthighlight/AGENTS.md";
	private static final long POLL_MILLIS = 1000;
	private static final long NOT_READ = Long.MIN_VALUE;
	private static final long MISSING = Long.MIN_VALUE + 1;

	/**
	 * The outcome of reading the file.
	 */
	@Value
	public static class Snapshot
	{
		/**
		 * The parsed file, or null when it could not be parsed (the previous state should be kept).
		 */
		@Nullable
		HighlightState state;
		@Nullable
		String error;
		boolean fileExists;
		Instant readAt;
	}

	private final Filepath directory;
	private final Filepath file;
	private final Gson gson;
	private final ScheduledExecutorService executor;
	private final Consumer<Snapshot> listener;

	private ScheduledFuture<?> pollTask;
	// Only touched on the executor thread
	private long lastModified = NOT_READ;
	private long lastSize = -1;

	public HighlightFileStore(Filepath directory, Gson gson, ScheduledExecutorService executor, Consumer<Snapshot> listener)
	{
		this.directory = directory;
		this.file = directory.join(FILE_NAME);
		this.gson = gson;
		this.executor = executor;
		this.listener = listener;
	}

	public void start()
	{
		executor.execute(this::writeAgentsFile);
		pollTask = executor.scheduleWithFixedDelay(this::poll, 0, POLL_MILLIS, TimeUnit.MILLISECONDS);
	}

	public void stop()
	{
		if (pollTask != null)
		{
			pollTask.cancel(false);
			pollTask = null;
		}
	}

	public void removeEntry(HighlightEntry entry)
	{
		edit(root -> FileEdits.removeEntry(root, entry.getCategory(), entry.getIndex(), entry.getRaw()));
	}

	public void clearCategory(Category category)
	{
		edit(root -> FileEdits.clearCategory(root, category));
	}

	public void removePath()
	{
		edit(FileEdits::removePath);
	}

	public void clearAll()
	{
		edit(FileEdits::clearAll);
	}

	private void poll()
	{
		try
		{
			if (!file.exists())
			{
				if (lastModified != MISSING)
				{
					lastModified = MISSING;
					lastSize = -1;
					listener.accept(new Snapshot(HighlightState.EMPTY, null, false, Instant.now()));
				}
				return;
			}

			long modified = file.getLastModifiedTime().toMillis();
			long size = file.size();
			if (modified == lastModified && size == lastSize)
			{
				return;
			}
			// Record before parsing, so a broken file is reported once rather than every second
			lastModified = modified;
			lastSize = size;

			JsonObject root = readRoot();
			listener.accept(new Snapshot(HighlightParser.parse(root), null, true, Instant.now()));
		}
		catch (IOException | JsonParseException | IllegalStateException e)
		{
			log.debug("Could not read {}", FILE_NAME, e);
			listener.accept(new Snapshot(null, describe(e), true, Instant.now()));
		}
	}

	private void edit(Predicate<JsonObject> change)
	{
		executor.execute(() ->
		{
			try
			{
				if (!file.exists())
				{
					return;
				}
				JsonObject root = readRoot();
				if (!change.test(root))
				{
					return;
				}
				String json = gson.newBuilder().setPrettyPrinting().create().toJson(root) + "\n";
				Filepath temp = directory.createTempFile("highlights", ".tmp");
				try
				{
					temp.write(json);
					temp.moveTo(file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
				}
				finally
				{
					temp.deleteIfExists();
				}
				lastModified = NOT_READ;
				poll();
			}
			catch (IOException | JsonParseException | IllegalStateException e)
			{
				log.warn("Could not update {}", FILE_NAME, e);
				listener.accept(new Snapshot(null, "Could not update the file: " + describe(e), true, Instant.now()));
			}
		});
	}

	private JsonObject readRoot() throws IOException
	{
		String text;
		try (InputStream in = file.openInputStream())
		{
			text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		if (text.trim().isEmpty())
		{
			return new JsonObject();
		}
		JsonElement element = gson.fromJson(text, JsonElement.class);
		if (element == null || !element.isJsonObject())
		{
			throw new JsonParseException("the file must contain a JSON object, like {}");
		}
		return element.getAsJsonObject();
	}

	/**
	 * Keeps AGENTS.md next to the highlights file, matching the installed plugin version.
	 */
	private void writeAgentsFile()
	{
		try (InputStream in = HighlightFileStore.class.getResourceAsStream(AGENTS_RESOURCE))
		{
			if (in == null)
			{
				log.warn("Missing bundled {}", AGENTS_RESOURCE);
				return;
			}
			byte[] wanted = in.readAllBytes();
			Filepath target = directory.join(AGENTS_FILE_NAME);
			if (target.exists())
			{
				try (InputStream existing = target.openInputStream())
				{
					if (java.util.Arrays.equals(existing.readAllBytes(), wanted))
					{
						return;
					}
				}
			}
			directory.createDirectories();
			target.write(wanted);
		}
		catch (IOException e)
		{
			log.warn("Could not write {}", AGENTS_FILE_NAME, e);
		}
	}

	private static String describe(Exception e)
	{
		Throwable t = e.getCause() != null && e instanceof JsonParseException ? e.getCause() : e;
		String message = t.getMessage();
		return message == null ? t.getClass().getSimpleName() : message;
	}
}
