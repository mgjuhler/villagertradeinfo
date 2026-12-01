package io.github.mgjuhler.villagertradeinfo.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads and writes the stars, one list per world, in one file:
 * {"version":1,"worlds":{"&lt;world&gt;":["enchantment:minecraft:mending", ...]}}.
 * A file that cannot be read is never overwritten without keeping a copy.
 */
public final class MarksIO {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Logger LOG = LoggerFactory.getLogger("villagertradeinfo");

	/** The file's shape. */
	private static final class FileData {
		int version = 1;
		Map<String, List<String>> worlds = new TreeMap<>();
	}

	private MarksIO() {
	}

	public static Marks load(Path file, String worldKey) {
		FileData data = read(file);
		if (data == null) {
			return new Marks();
		}
		List<String> keys = data.worlds.get(worldKey);
		return keys == null ? new Marks() : new Marks(keys);
	}

	public static void save(Path file, String worldKey, Marks marks) {
		try {
			FileData data = read(file);
			if (data == null) {
				data = new FileData();
				if (Files.exists(file)) {
					// Unreadable: keep what was there, so nothing the player marked is lost for good.
					Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
				}
			}
			if (marks.keys().isEmpty()) {
				data.worlds.remove(worldKey);
			} else {
				data.worlds.put(worldKey, new ArrayList<>(marks.keys()));
			}
			if (file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			Files.writeString(file, GSON.toJson(data));
		} catch (IOException e) {
			LOG.warn("Could not save marks to {}", file, e);
		}
	}

	/** @return the file's content, an empty one when the file is missing, or null when it cannot be understood */
	private static FileData read(Path file) {
		if (!Files.exists(file)) {
			return new FileData();
		}
		try {
			FileData data = GSON.fromJson(Files.readString(file), FileData.class);
			if (data == null || data.worlds == null) {
				return null;
			}
			data.worlds = new TreeMap<>(data.worlds);
			data.worlds.values().removeIf(v -> v == null);
			return data;
		} catch (Exception e) {
			LOG.warn("Could not read marks from {}: {}", file, e.toString());
			return null;
		}
	}
}
