package com.souprpk.utils;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JavaVersionCollectorTest {

    @Test
    void convertsBetweenJavaVersionAndClassFormat() {
        JavaVersionCollector collector = new JavaVersionCollector(Map.of());

        assertEquals(52, collector.versionToClassFormat("8"));
        assertEquals(61, collector.versionToClassFormat("17"));
        assertEquals(65, collector.versionToClassFormat("21"));
        assertEquals("21", collector.classFormatToVersion(65));
    }

    @Test
    void matchesInclusiveJavaVersionRanges() {
        JavaVersionCollector collector = new JavaVersionCollector(Map.of(
                52, "/jdks/jdk8/bin/java",
                65, "/jdks/jdk21/bin/java"
        ));

        // 1.20.4 supports Java 17..22 ([61, 66]) — Java 21 (65) is in range
        assertTrue(collector.hasRequiredJava(new int[]{61, 66}));
        assertEquals("/jdks/jdk21/bin/java", collector.getRequiredJavaPath(new int[]{61, 66}));

        // single-element array [52] matches Java 8
        assertTrue(collector.hasRequiredJava(new int[]{52}));
        assertEquals("/jdks/jdk8/bin/java", collector.getRequiredJavaPath(new int[]{52}));

        // 26.1 requires Java 25..26 ([69, 70]) — neither 8 nor 21 fits
        assertFalse(collector.hasRequiredJava(new int[]{69, 70}));
        assertThrows(RuntimeException.class, () -> collector.getRequiredJavaPath(new int[]{69, 70}));
    }

    @Test
    void picksLowestMatchingJavaWhenMultipleFitRange() {
        JavaVersionCollector collector = new JavaVersionCollector(Map.of(
                61, "/jdks/jdk17/bin/java",
                65, "/jdks/jdk21/bin/java"
        ));

        assertEquals("/jdks/jdk17/bin/java", collector.getRequiredJavaPath(new int[]{61, 66}));
    }

    @Test
    void parsesJavaVersionCommandOutput() {
        JavaVersionCollector collector = new JavaVersionCollector(Map.of());

        assertEquals(52, collector.parseVersionOutput("openjdk version \"1.8.0_412\""));
        assertEquals(61, collector.parseVersionOutput("openjdk version \"17.0.10\" 2024-01-16 LTS"));
        assertEquals(69, collector.parseVersionOutput("openjdk version \"25.0.2\" 2026-01-20 LTS"));
        assertNull(collector.parseVersionOutput("OpenJDK 64-Bit Server VM Corretto-25.0.2.10.1"));
    }

    @Test
    void parsesJavaVersionFromCommonPaths() {
        JavaVersionCollector collector = new JavaVersionCollector(Map.of());

        assertEquals(52, collector.parsePathVersion("C:\\Program Files\\Java\\jdk1.8.0_391\\bin\\java.exe"));
        assertEquals(61, collector.parsePathVersion("/usr/lib/jvm/java-17-openjdk-amd64/bin/java"));
        assertEquals(65, collector.parsePathVersion("C:\\Users\\user\\.jdks\\corretto-21.0.2\\bin\\java.exe"));
        assertEquals(65, collector.parsePathVersion("C:\\Program Files\\Eclipse Adoptium\\temurin-21\\bin\\java.exe"));
    }
}
