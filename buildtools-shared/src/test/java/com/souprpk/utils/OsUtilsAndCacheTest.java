package com.souprpk.utils;

import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class OsUtilsAndCacheTest {

    @Test
    void formatStringLengthPadsWithoutTruncating() {
        assertEquals("1.21      ", OsUtils.formatStringLength("1.21", 10));
        assertEquals("100 / 100", OsUtils.formatStringLength("100 / 100", 8));
    }

    @Test
    void matchesVersionPrefixAvoidsPartialNumberCollisions() {
        assertTrue(OsUtils.matchesVersionPrefix("1.21", "1.21"));
        assertTrue(OsUtils.matchesVersionPrefix("1.21.4", "1.21"));
        assertFalse(OsUtils.matchesVersionPrefix("1.19.4", "1.1"));
        assertFalse(OsUtils.matchesVersionPrefix("1.21.4", "1.2"));
    }

    @Test
    void cacheJsonRoundTripsAndHandlesCorruptFiles(@TempDir Path tempDir) throws IOException {
        Path cachePath = tempDir.resolve("cache.json");
        assertNull(new CacheJson().fromJson(cachePath));

        CacheJson original = new CacheJson(
                Map.of(65, "/jdks/jdk21/bin/java"),
                List.of(new MinecraftVersion("1.21.4", "1_21_R3", new int[]{65, 68}))
        );
        original.toJson(cachePath);

        CacheJson loaded = new CacheJson().fromJson(cachePath);
        assertNotNull(loaded);
        assertEquals("/jdks/jdk21/bin/java", loaded.getJavaList().get(65));
        assertEquals(1, loaded.getCachedVersions().size());
        assertEquals("1.21.4", loaded.getCachedVersions().get(0).getVersion());

        // Corrupted JSON should return null instead of throwing
        Files.writeString(cachePath, "{ invalid json");
        assertNull(new CacheJson().fromJson(cachePath));
    }

    @Test
    void unzipExtractsValidEntriesAndBlocksZipSlip(@TempDir Path tempDir) throws IOException {
        Path goodZip = tempDir.resolve("good.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(goodZip))) {
            zos.putNextEntry(new ZipEntry("nested/hello.txt"));
            zos.write("hello".getBytes());
            zos.closeEntry();
        }

        Path outDir = tempDir.resolve("out");
        SystemSetup.unzip(goodZip, outDir);
        assertEquals("hello", Files.readString(outDir.resolve("nested/hello.txt")));

        Path evilZip = tempDir.resolve("evil.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(evilZip))) {
            zos.putNextEntry(new ZipEntry("../escaped.txt"));
            zos.write("nope".getBytes());
            zos.closeEntry();
        }

        assertThrows(IOException.class, () -> SystemSetup.unzip(evilZip, outDir));
    }
}
