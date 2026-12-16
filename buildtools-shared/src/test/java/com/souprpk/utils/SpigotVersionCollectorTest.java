package com.souprpk.utils;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class SpigotVersionCollectorTest {

    @Test
    void versionJsonRegexMatchesValidVersionsOnly() {
        Pattern pattern = Pattern.compile(SpigotVersionCollector.VERSION_JSON_REGEX);

        assertTrue(pattern.matcher("1.8.json").matches());
        assertTrue(pattern.matcher("1.20.10.json").matches());
        assertTrue(pattern.matcher("1.21.11.json").matches());
        assertTrue(pattern.matcher("26.1.json").matches());
        assertTrue(pattern.matcher("26.1.2.json").matches());
        assertTrue(pattern.matcher("30.0.json").matches());

        assertFalse(pattern.matcher("latest.json").matches());
        assertFalse(pattern.matcher("1.21-pre1.json").matches());
        assertFalse(pattern.matcher("1.json").matches());
        assertFalse(pattern.matcher("1.20.4.txt").matches());
    }

    @Test
    void parsesLegacyMinecraftVersionPropertyFromPom() throws IOException {
        String pom = """
                <project>
                    <parent>
                        <groupId>org.spigotmc</groupId>
                        <artifactId>spigot-parent</artifactId>
                        <version>dev-SNAPSHOT</version>
                    </parent>
                    <artifactId>craftbukkit</artifactId>
                    <version>1.21.11-R0.1-SNAPSHOT</version>
                    <properties>
                        <minecraft_version>1_21_R7</minecraft_version>
                    </properties>
                </project>
                """;

        try (BufferedReader reader = new BufferedReader(new StringReader(pom))) {
            assertEquals("1_21_R7", SpigotVersionCollector.parseNmsFromPom(reader));
        }
    }

    @Test
    void parsesModernProjectVersionFromPomWithoutMinecraftVersionTag() throws IOException {
        String pom = """
                <project>
                    <parent>
                        <groupId>org.spigotmc</groupId>
                        <artifactId>spigot-parent</artifactId>
                        <version>dev-SNAPSHOT</version>
                    </parent>
                    <artifactId>craftbukkit</artifactId>
                    <version>26.1.2-R0.1-SNAPSHOT</version>
                    <properties>
                        <api.version>26.1</api.version>
                    </properties>
                    <dependencies>
                        <dependency>
                            <version>9.9.9</version>
                        </dependency>
                    </dependencies>
                </project>
                """;

        try (BufferedReader reader = new BufferedReader(new StringReader(pom))) {
            assertEquals("26.1.2-R0.1-SNAPSHOT", SpigotVersionCollector.parseNmsFromPom(reader));
        }
    }
}
