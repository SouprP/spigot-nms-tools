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
//        int[] temp1 = Arrays.stream(this.version.split("\\.")).mapToInt(Integer::parseInt).toArray();
//        int[] temp2 = Arrays.stream(other.version.split("\\.")).mapToInt(Integer::parseInt).toArray();
//
//        if(temp1[0] != temp2[0])
//            return Integer.compare(temp1[0], temp2[0]);
//
//        if(temp1[1] != temp2[1])
//            return Integer.compare(temp1[1], temp2[1]);
//
//        if(temp1.length != temp2.length)
//            return Integer.compare(temp1.length, temp2.length);
//
//        return Integer.compare(temp1[2], temp2[2]);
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

    public String getNmsVersion() {
        return nmsVersion;
    }

    public int[] getJavaVersions() {
        return javaVersions;
    }
}
