package com.souprpk.obj;

import java.util.Objects;

public class MinecraftVersion implements Comparable<MinecraftVersion> {
    private final String version;
    private final int rev, major, minor;
    private final String nmsVersion;
    private final int[] javaVersions;

    public MinecraftVersion(String version, String nmsVersion, int[] javaVersions) {
        if (version == null || version.isBlank())
            throw new IllegalArgumentException("Version string cannot be null or blank");

        String[] parts = version.split("\\.");
        if (parts.length < 2 || parts.length > 3)
            throw new IllegalArgumentException("Invalid Minecraft version format: " + version);

        this.version = version;
        this.nmsVersion = nmsVersion;
        this.javaVersions = javaVersions;

        this.rev = Integer.parseInt(parts[0]);
        this.major = Integer.parseInt(parts[1]);
        this.minor = parts.length == 3 ? Integer.parseInt(parts[2]) : 0;
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        int result = Integer.compare(this.rev, other.rev);
        if (result != 0)
            return result;

        result = Integer.compare(this.major, other.major);
        if (result != 0)
            return result;

        return Integer.compare(this.minor, other.minor);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof MinecraftVersion that))
            return false;
        return rev == that.rev && major == that.major && minor == that.minor;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rev, major, minor);
    }

    @Override
    public String toString() {
        return version + (nmsVersion != null ? " (" + nmsVersion + ")" : "");
    }

    public String getVersion() {
        return version;
    }

    public int getRev() {
        return rev;
    }

    public int getMajor() {
        return major;
    }

    public int getMinor() {
        return minor;
    }

    public String getNmsVersion() {
        return nmsVersion;
    }

    public int[] getJavaVersions() {
        return javaVersions;
    }
}
