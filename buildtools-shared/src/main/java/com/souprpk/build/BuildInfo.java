package com.souprpk.build;

import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import com.souprpk.utils.SpigotVersionCollector;

import java.util.*;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

public class BuildInfo {
    private final List<MinecraftVersion> buildVersions = new ArrayList<>();
    private final List<MinecraftVersion> deniedVersions = new ArrayList<>();
    private final List<MinecraftVersion> minecraftVersions;
    private final Map<String, MinecraftVersion> nmsVersions;

    private final JavaVersionCollector jvm;

    public BuildInfo(String[] requestedVersions, VersionParseType parseType){
        // get the cache if available
        CacheJson cache = new CacheJson().fromJson();
        SpigotVersionCollector spigotCollector = new SpigotVersionCollector(cache);

        // get the other stuff
        jvm = new JavaVersionCollector();
        minecraftVersions = spigotCollector.getMinecraftVersions();
        nmsVersions = spigotCollector.getNmsVersions();

        new CacheJson(jvm.getJavaVersions(), minecraftVersions).toJson();

        // gather versions that need to be built based on parse type
        parseBuildVersions(requestedVersions, parseType);
        checkJavaVersionRequirements();
    }

    private void parseBuildVersions(String[] requestedVersions, VersionParseType parseType){
        if(parseType == VersionParseType.DEFAULT){
            List<String> tempList = Arrays.stream(requestedVersions).toList();

            buildVersions.addAll(minecraftVersions
                    .stream()
                    .filter(mv -> tempList.contains(mv.getVersion()))
                    .toList());
            return;
        }

        if(parseType == VersionParseType.ALL){
            buildVersions.addAll(nmsVersions.values());
            return;
        }

        // get all sub-major versions
        if(parseType == VersionParseType.SUBVERSIONS) {
            for (String version : requestedVersions) {
                nmsVersions.values()
                        .forEach(mv -> {
                            if (mv.getVersion().startsWith(version))
                                buildVersions.add(mv);
                        });
            }
            return;
        }

        // get only the newest versions
        Collection<MinecraftVersion> newestList = minecraftVersions
                .stream()
                .collect(Collectors.toMap(
                        MinecraftVersion::getMajor,
                        mv -> mv,
                        BinaryOperator.maxBy(Comparator.comparingInt(MinecraftVersion::getMinor))
                )).values();

        buildVersions.addAll(newestList);
    }

    private void checkJavaVersionRequirements(){
        buildVersions.forEach(build -> {
            if(!jvm.hasRequiredJava(build.getJavaVersions())){
                deniedVersions.add(build);
            }
        });

        buildVersions.remove(deniedVersions);
    }

    public List<MinecraftVersion> getDeniedVersions(){
        return deniedVersions;
    }

    public List<MinecraftVersion> getBuildVersions(){
        return buildVersions;
    }

    public JavaVersionCollector getJvm(){
        return jvm;
    }
}
