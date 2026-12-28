package com.souprpk.obj;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MinecraftVersionTest {

    @Test
    void parsesTwoAndThreePartVersions() {
        MinecraftVersion v1 = new MinecraftVersion("1.20", "1_20_R1", new int[]{61, 65});
        assertEquals(1, v1.getRev());
        assertEquals(20, v1.getMajor());
        assertEquals(0, v1.getMinor());

        MinecraftVersion v2 = new MinecraftVersion("26.1.2", "26.1.2-R0.1-SNAPSHOT", new int[]{69, 70});
        assertEquals(26, v2.getRev());
        assertEquals(1, v2.getMajor());
        assertEquals(2, v2.getMinor());
    }

    @Test
    void comparesVersionsChronologically() {
        List<MinecraftVersion> versions = new java.util.ArrayList<>(List.of(
                new MinecraftVersion("26.1", null, null),
                new MinecraftVersion("1.8.8", null, null),
                new MinecraftVersion("1.21.11", null, null),
                new MinecraftVersion("1.21.2", null, null),
                new MinecraftVersion("26.1.2", null, null)
        ));

        versions.sort(MinecraftVersion::compareTo);

        assertEquals(
                List.of("1.8.8", "1.21.2", "1.21.11", "26.1", "26.1.2"),
                versions.stream().map(MinecraftVersion::getVersion).toList()
        );
    }

    @Test
    void equalsAndHashCodeAreConsistentWithCompareTo() {
        MinecraftVersion a = new MinecraftVersion("1.20", "1_20_R1", new int[]{61, 65});
        MinecraftVersion b = new MinecraftVersion("1.20.0", "1_20_R1", new int[]{61, 65});
        MinecraftVersion c = new MinecraftVersion("1.20.1", "1_20_R1", new int[]{61, 65});

        assertEquals(0, a.compareTo(b));
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    @Test
    void rejectsInvalidVersionStrings() {
        assertThrows(IllegalArgumentException.class, () -> new MinecraftVersion("", null, null));
        assertThrows(IllegalArgumentException.class, () -> new MinecraftVersion("1", null, null));
        assertThrows(IllegalArgumentException.class, () -> new MinecraftVersion("1.2.3.4", null, null));
        assertThrows(NumberFormatException.class, () -> new MinecraftVersion("1.20-pre1", null, null));
    }
}
