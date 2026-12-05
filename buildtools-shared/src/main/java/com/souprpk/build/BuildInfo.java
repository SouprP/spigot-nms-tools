package com.souprpk.build;

import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import com.souprpk.utils.OsUtils;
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

    public BuildInfo(String[] requestedVersions, VersionParseType parseType) {
        // get the cache if available
        CacheJson cache = new CacheJson().fromJson();
        SpigotVersionCollector spigotCollector = new SpigotVersionCollector(cache);

        // get the other stuff
        this.jvm = new JavaVersionCollector();
        this.minecraftVersions = spigotCollector.getMinecraftVersions();
        this.nmsVersions = spigotCollector.getNmsVersions();

        new CacheJson(jvm.getJavaVersions(), minecraftVersions).toJson();

        // gather versions that need to be built based on parse type
        parseBuildVersions(requestedVersions, parseType);
        checkJavaVersionRequirements();
    }

    BuildInfo(String[] requestedVersions, VersionParseType parseType,
              List<MinecraftVersion> minecraftVersions,
              Map<String, MinecraftVersion> nmsVersions,
              JavaVersionCollector jvm) {
        this.minecraftVersions = minecraftVersions;
        this.nmsVersions = nmsVersions;
        this.jvm = jvm;

        parseBuildVersions(requestedVersions, parseType);
        checkJavaVersionRequirements();
    }

    private void parseBuildVersions(String[] requestedVersions, VersionParseType parseType) {
        if (parseType == VersionParseType.DEFAULT) {
            Set<String> requestedSet = Arrays.stream(requestedVersions)
                    .map(String::trim)
                    .collect(Collectors.toSet());

            buildVersions.addAll(minecraftVersions
                    .stream()
                    .filter(mv -> requestedSet.contains(mv.getVersion()))
                    .toList());
            return;
        }

        if (parseType == VersionParseType.ALL) {
            buildVersions.addAll(nmsVersions.values());
            return;
        }

        // get all sub-major versions matching the given prefixes
        if (parseType == VersionParseType.SUBVERSIONS) {
            Set<MinecraftVersion> matched = new LinkedHashSet<>();
            for (String version : requestedVersions) {
                String prefix = version.trim();
                nmsVersions.values().forEach(mv -> {
                    if (OsUtils.matchesVersionPrefix(mv.getVersion(), prefix)) {
                        matched.add(mv);
                    }
                });
            }
            buildVersions.addAll(matched);
            return;
        }

        // get only the newest patch version per (rev, major), preserving order
        Collection<MinecraftVersion> newestList = minecraftVersions
                .stream()
                .collect(Collectors.toMap(
                        mv -> mv.getRev() + "." + mv.getMajor(),
                        mv -> mv,
                        BinaryOperator.maxBy(Comparator.comparingInt(MinecraftVersion::getMinor)),
                        LinkedHashMap::new
                )).values();

        buildVersions.addAll(newestList);
    }

    private void checkJavaVersionRequirements() {
        buildVersions.forEach(build -> {
            if (!jvm.hasRequiredJava(build.getJavaVersions())) {
                deniedVersions.add(build);
            }
        });

        buildVersions.removeAll(deniedVersions);
    }

    public List<MinecraftVersion> getDeniedVersions() {
        return deniedVersions;
    }

    public List<MinecraftVersion> getBuildVersions() {
        return buildVersions;
    }

    public JavaVersionCollector getJvm() {
        return jvm;
    }
}
