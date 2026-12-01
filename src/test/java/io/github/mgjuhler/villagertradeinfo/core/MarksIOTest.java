package io.github.mgjuhler.villagertradeinfo.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarksIOTest {
	@TempDir
	Path dir;

	@Test
	void toggleTurnsAMarkOnAndOff() {
		Marks marks = new Marks();
		assertTrue(marks.toggle("enchantment:minecraft:mending"));
		assertTrue(marks.isMarked("enchantment:minecraft:mending"));
		assertFalse(marks.toggle("enchantment:minecraft:mending"));
		assertFalse(marks.isMarked("enchantment:minecraft:mending"));
	}

	@Test
	void missingFileGivesNoMarks() {
		assertTrue(MarksIO.load(dir.resolve("marks.json"), "World").keys().isEmpty());
	}

	@Test
	void saveAndLoad() {
		Path f = dir.resolve("sub").resolve("marks.json");
		Marks marks = new Marks();
		marks.toggle("enchantment:minecraft:mending");
		marks.toggle("item:minecraft:paper");
		MarksIO.save(f, "SP_2026_001", marks);
		assertEquals(Set.of("enchantment:minecraft:mending", "item:minecraft:paper"), MarksIO.load(f, "SP_2026_001").keys());
	}

	@Test
	void worldsAreKeptApartInTheSameFile() {
		Path f = dir.resolve("marks.json");
		Marks a = new Marks();
		a.toggle("enchantment:minecraft:mending");
		Marks b = new Marks();
		b.toggle("item:minecraft:paper");
		MarksIO.save(f, "A", a);
		MarksIO.save(f, "B", b);
		assertEquals(Set.of("enchantment:minecraft:mending"), MarksIO.load(f, "A").keys(), "saving B must not lose A");
		assertEquals(Set.of("item:minecraft:paper"), MarksIO.load(f, "B").keys());
		assertTrue(MarksIO.load(f, "C").keys().isEmpty());
	}

	@Test
	void idsTheGameDoesNotKnowSurvive() {
		Path f = dir.resolve("marks.json");
		Marks marks = new Marks();
		marks.toggle("enchantment:removedmod:vein_miner");
		MarksIO.save(f, "A", marks);
		assertTrue(MarksIO.load(f, "A").isMarked("enchantment:removedmod:vein_miner"));
	}

	@Test
	void unreadableFileGivesNoMarksAndIsLeftAlone() throws Exception {
		Path f = dir.resolve("marks.json");
		Files.writeString(f, "{ not json !!");
		assertTrue(MarksIO.load(f, "A").keys().isEmpty());
		assertEquals("{ not json !!", Files.readString(f), "reading must never destroy the file");
	}

	@Test
	void firstSaveAfterAnUnreadableFileKeepsItAsBackup() throws Exception {
		Path f = dir.resolve("marks.json");
		Files.writeString(f, "{ not json !!");
		Marks marks = new Marks();
		marks.toggle("item:minecraft:paper");
		MarksIO.save(f, "A", marks);
		assertEquals("{ not json !!", Files.readString(dir.resolve("marks.json.bak")));
		assertEquals(Set.of("item:minecraft:paper"), MarksIO.load(f, "A").keys());
	}

	@Test
	void fileWithUnexpectedShapeCountsAsUnreadable() throws Exception {
		Path f = dir.resolve("marks.json");
		Files.writeString(f, "{\"version\":1,\"worlds\":\"oops\"}");
		assertTrue(MarksIO.load(f, "A").keys().isEmpty());
		assertEquals("{\"version\":1,\"worlds\":\"oops\"}", Files.readString(f));
	}

	@Test
	void nullEntriesAreDropped() throws Exception {
		Path f = dir.resolve("marks.json");
		Files.writeString(f, "{\"version\":1,\"worlds\":{\"A\":[\"enchantment:minecraft:mending\", null]}}");
		assertEquals(Set.of("enchantment:minecraft:mending"), MarksIO.load(f, "A").keys());
	}

	@Test
	void aSecondBrokenFileDoesNotOverwriteTheFirstBackup() throws Exception {
		Path f = dir.resolve("marks.json");
		Files.writeString(f, "first broken file with the good marks");
		MarksIO.save(f, "A", new Marks(Set.of("item:minecraft:paper")));
		Files.writeString(f, "second broken file");
		MarksIO.save(f, "A", new Marks(Set.of("item:minecraft:paper")));
		long backups;
		try (var files = Files.list(dir)) {
			backups = files.filter(p -> p.getFileName().toString().startsWith("marks.json.bak")).count();
		}
		assertEquals(2, backups, "each broken file keeps its own backup");
		assertEquals("first broken file with the good marks", Files.readString(dir.resolve("marks.json.bak")));
	}

	@Test
	void savingLeavesNoTemporaryFileBehind() throws Exception {
		Path f = dir.resolve("marks.json");
		MarksIO.save(f, "A", new Marks(Set.of("item:minecraft:paper")));
		try (var files = Files.list(dir)) {
			assertEquals(List.of("marks.json"), files.map(p -> p.getFileName().toString()).toList());
		}
	}
}
