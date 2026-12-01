package io.github.mgjuhler.villagertradeinfo.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConfigIO {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Logger LOG = LoggerFactory.getLogger("villagertradeinfo");

	private ConfigIO() {
	}

	/** A missing file is created with defaults. A file that cannot be parsed is left untouched. */
	public static VtiConfig load(Path file) {
		if (!Files.exists(file)) {
			VtiConfig cfg = new VtiConfig();
			save(file, cfg);
			return cfg;
		}
		try {
			VtiConfig cfg = GSON.fromJson(Files.readString(file), VtiConfig.class);
			if (cfg != null) {
				return cfg.clamp();
			}
		} catch (Exception e) {
			LOG.warn("Could not read config {}, using defaults: {}", file, e.toString());
		}
		return new VtiConfig();
	}

	public static void save(Path file, VtiConfig cfg) {
		try {
			if (file.getParent() != null) {
				Files.createDirectories(file.getParent());
			}
			Files.writeString(file, GSON.toJson(cfg.clamp()));
		} catch (IOException e) {
			LOG.warn("Could not save config to {}", file, e);
		}
	}
}
