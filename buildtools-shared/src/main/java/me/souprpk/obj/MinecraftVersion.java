package me.souprpk.obj;

import java.util.Arrays;

public class MinecraftVersion implements Comparable<MinecraftVersion>{
    private final String version;
    private final Integer rev, major, minor;
    private final String nmsVersion;
    private final int[] javaVersions;

    public MinecraftVersion(String version, String nmsVersion, int[] javaVersions){
        this.version = version;
        this.nmsVersion = nmsVersion;
        this.javaVersions = javaVersions;

        int[] temp = Arrays.stream(version.split("\\.")).mapToInt(Integer::parseInt).toArray();

        rev = temp[0];
        major = temp[1];
        if(temp.length == 3)
            minor = temp[2];
        else
            minor = 0;
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        int result = Integer.compare(other.rev, this.rev);
        if(result != 0)
            return result;

        result = Integer.compare(other.major, this.major);
        if(result != 0)
            return result;

        return Integer.compare(other.minor, this.minor);
    }

    public String getVersion() {
        return version;
    }

    public Integer getRev() {
        return rev;
    }

    public Integer getMajor() {
        return major;
    }

    public Integer getMinor() {
        return minor;
    }

    public String getNmsVersion() {
        return nmsVersion;
    }

    public int[] getJavaVersions() {
        return javaVersions;
    }
}
