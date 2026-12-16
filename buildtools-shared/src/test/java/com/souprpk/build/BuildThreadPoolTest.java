package com.souprpk.build;

import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BuildThreadPoolTest {

    @Test
    void enablesRemappedOnlyFor1_17Through1_21_11() {
        assertFalse(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("1.8.8", "1_8_R3", new int[]{52})));
        assertFalse(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("1.16.5", "1_16_R3", new int[]{52, 60})));
        assertTrue(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("1.17", "1_17_R1", new int[]{60, 60})));
        assertTrue(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("1.20.4", "1_20_R3", new int[]{61, 66})));
        assertTrue(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("1.21.11", "1_21_R7", new int[]{65, 70})));
        assertFalse(BuildThreadPool.shouldCompileMappings(new MinecraftVersion("26.1", "26.1.2-R0.1-SNAPSHOT", new int[]{69, 70})));
    }

    @Test
    void buildCommandOmitsEmptyArgumentWhenNotRemapped() {
        MinecraftVersion legacy = new MinecraftVersion("1.8.8", "1_8_R3", new int[]{52});
        List<String> legacyCmd = BuildThreadPool.buildCommand("/jdks/jdk8/bin/java", legacy);

        assertEquals(
                List.of("/jdks/jdk8/bin/java", "-jar", "../BuildTools.jar", "--rev", "1.8.8", "--compile-if-changed"),
                legacyCmd
        );
        assertFalse(legacyCmd.contains(""));

        MinecraftVersion remapped = new MinecraftVersion("1.21.4", "1_21_R3", new int[]{65, 68});
        List<String> remappedCmd = BuildThreadPool.buildCommand("/jdks/jdk21/bin/java", remapped);

        assertEquals(
                List.of("/jdks/jdk21/bin/java", "-jar", "../BuildTools.jar", "--rev", "1.21.4", "--compile-if-changed", "--remapped"),
                remappedCmd
        );
    }

    @Test
    void rejectsNonPositiveThreadCountOtherThanMinusOne() {
        BuildInfo emptyInfo = new BuildInfo(
                new String[]{},
                VersionParseType.ALL,
                List.of(),
                Map.of(),
                new JavaVersionCollector(Map.of())
        );

        assertThrows(IllegalArgumentException.class, () -> new BuildThreadPool(emptyInfo, 0, ""));
        assertThrows(IllegalArgumentException.class, () -> new BuildThreadPool(emptyInfo, -2, ""));
    }
}
