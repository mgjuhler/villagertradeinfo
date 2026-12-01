package io.github.mgjuhler.villagertradeinfo.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigIOTest {
	@TempDir
	Path dir;

	@Test
	void defaultsWhenMissingAndFileIsWritten() {
		Path f = dir.resolve("villagertradeinfo.json");
		VtiConfig cfg = ConfigIO.load(f);
		assertEquals(64, cfg.radius);
		assertEquals("books", cfg.openTab);
		assertTrue(cfg.showWanderingTraders);
		assertTrue(cfg.glowTarget);
		assertTrue(cfg.hudArrow);
		assertTrue(Files.exists(f));
	}

	@Test
	void roundTrip() {
		Path f = dir.resolve("villagertradeinfo.json");
		VtiConfig cfg = new VtiConfig();
		cfg.radius = 120;
		cfg.openTab = "all";
		cfg.glowTarget = false;
		ConfigIO.save(f, cfg);
		VtiConfig loaded = ConfigIO.load(f);
		assertEquals(120, loaded.radius);
		assertEquals("all", loaded.openTab);
		assertFalse(loaded.glowTarget);
	}

	@Test
	void clampsAndRepairs() throws Exception {
		Path f = dir.resolve("villagertradeinfo.json");
		Files.writeString(f, "{\"radius\": 3, \"openTab\": \"nonsense\", \"somethingElse\": 1}");
		VtiConfig cfg = ConfigIO.load(f);
		assertEquals(8, cfg.radius);
		assertEquals("books", cfg.openTab);
		Files.writeString(f, "{\"radius\": 9999, \"openTab\": null}");
		cfg = ConfigIO.load(f);
		assertEquals(256, cfg.radius);
		assertEquals("books", cfg.openTab);
	}

	@Test
	void corruptFileGivesDefaultsAndIsNotOverwritten() throws Exception {
		Path f = dir.resolve("villagertradeinfo.json");
		Files.writeString(f, "{ not json !!");
		assertEquals(64, ConfigIO.load(f).radius);
		assertEquals("{ not json !!", Files.readString(f));
	}
}
