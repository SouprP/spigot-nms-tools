package com.souprpk.build;

import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BuildInfoTest {

    private List<MinecraftVersion> allVersions;
    private Map<String, MinecraftVersion> nmsVersions;
    private JavaVersionCollector jdk17And21;

    @BeforeEach
    void setUp() {
        MinecraftVersion v26_2 = new MinecraftVersion("26.2", "26.2-R0.1-SNAPSHOT", new int[]{69, 70});
        MinecraftVersion v26_1_2 = new MinecraftVersion("26.1.2", "26.1.2-R0.1-SNAPSHOT", new int[]{69, 70});
        MinecraftVersion v26_1 = new MinecraftVersion("26.1", "26.1.2-R0.1-SNAPSHOT", new int[]{69, 70});
        MinecraftVersion v1_21_4 = new MinecraftVersion("1.21.4", "1_21_R3", new int[]{65, 68});
        MinecraftVersion v1_21_3 = new MinecraftVersion("1.21.3", "1_21_R2", new int[]{65, 68});
        MinecraftVersion v1_20_4 = new MinecraftVersion("1.20.4", "1_20_R3", new int[]{61, 66});
        MinecraftVersion v1_19_4 = new MinecraftVersion("1.19.4", "1_19_R3", new int[]{61, 64});
        MinecraftVersion v1_2_5 = new MinecraftVersion("1.2.5", "1_2_R1", new int[]{52});

        allVersions = List.of(v26_2, v26_1_2, v26_1, v1_21_4, v1_21_3, v1_20_4, v1_19_4, v1_2_5);

        nmsVersions = new LinkedHashMap<>();
        for (MinecraftVersion mv : allVersions) {
            nmsVersions.putIfAbsent(mv.getNmsVersion(), mv);
        }

        jdk17And21 = new JavaVersionCollector(Map.of(
                61, "/jdks/jdk17/bin/java",
                65, "/jdks/jdk21/bin/java"
        ));
    }

    @Test
    void deniedVersionsAreRemovedFromBuildList() {
        BuildInfo info = new BuildInfo(
                new String[]{"26.2", "1.21.4", "1.2.5"},
                VersionParseType.DEFAULT,
                allVersions,
                nmsVersions,
                jdk17And21
        );

        assertEquals(List.of("1.21.4"), info.getBuildVersions().stream().map(MinecraftVersion::getVersion).toList());
        assertEquals(List.of("26.2", "1.2.5"), info.getDeniedVersions().stream().map(MinecraftVersion::getVersion).toList());
    }

    @Test
    void subversionsAvoidsPrefixCollisionAndDuplicates() {
        JavaVersionCollector allJdks = new JavaVersionCollector(Map.of(
                52, "/jdks/jdk8/bin/java",
                61, "/jdks/jdk17/bin/java",
                65, "/jdks/jdk21/bin/java",
                69, "/jdks/jdk25/bin/java"
        ));

        // "1.2" should match "1.2.5", NOT "1.20.4" or "1.21.4"
        BuildInfo info = new BuildInfo(
                new String[]{"1.2", "1.21", "1.21.4"},
                VersionParseType.SUBVERSIONS,
                allVersions,
                nmsVersions,
                allJdks
        );

        assertEquals(
                List.of("1.2.5", "1.21.4", "1.21.3"),
                info.getBuildVersions().stream().map(MinecraftVersion::getVersion).toList()
        );
    }

    @Test
    void newestGroupsByRevAndMajorWithoutCollision() {
        JavaVersionCollector allJdks = new JavaVersionCollector(Map.of(
                52, "/jdks/jdk8/bin/java",
                61, "/jdks/jdk17/bin/java",
                65, "/jdks/jdk21/bin/java",
                69, "/jdks/jdk25/bin/java"
        ));

        BuildInfo info = new BuildInfo(
                new String[]{},
                VersionParseType.NEWEST,
                allVersions,
                nmsVersions,
                allJdks
        );

        List<String> versions = info.getBuildVersions().stream().map(MinecraftVersion::getVersion).toList();
        // Both 26.2 and 1.2.5 must be kept (rev=26,major=2 vs rev=1,major=2)
        assertTrue(versions.contains("26.2"));
        assertTrue(versions.contains("1.2.5"));
        // 26.1.2 is kept over 26.1; 1.21.4 is kept over 1.21.3
        assertTrue(versions.contains("26.1.2"));
        assertFalse(versions.contains("26.1"));
        assertTrue(versions.contains("1.21.4"));
        assertFalse(versions.contains("1.21.3"));
    }
}
