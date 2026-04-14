package me.souprpk.build;

import me.souprpk.obj.CacheJson;
import me.souprpk.obj.MinecraftVersion;
import me.souprpk.utils.JavaVersionCollector;
import me.souprpk.utils.SpigotVersionCollector;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;

public class BuildThreadPool {
    private static final int SYSTEM_THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final String CMD_FLAGS = " --compile-if-changed --remapped --o ";
    private static final String BUILDTOOLS_JAR = "BuildTools.jar";

    private List<MinecraftVersion> minecraftVersions;
    private Map<String, MinecraftVersion> nmsVersions;
    private Map<Integer, String> javaVersions;

    private final ExecutorService service;
    private final List<String> buildVersions = new ArrayList<>();

    public BuildThreadPool(String[] versions, VersionParseType parseType, int threadCount, String outputFolder) {
        if(threadCount == -1)
            threadCount = SYSTEM_THREAD_COUNT;

        // setup thread pool and build info
        service = Executors.newFixedThreadPool(threadCount);
        setupBuildInfo();

        // get versions to be built
        getBuildVersions(versions, parseType);

        buildVersions.forEach(
                System.out::println
        );

        if(true)
            return;
        // add tasks
        buildVersions.forEach(majorVersion -> {
            service.submit(() -> {
                ProcessBuilder builder = new ProcessBuilder();
                builder.directory(Paths.get(outputFolder, "PortableGit", "bin").toFile());
                builder.command("bash.exe", "-c", "cd ../.. && ls"
                        + "&& mkdir -p " + majorVersion
                        + "&& cd " + majorVersion
                        + "&& java -jar ../" + BUILDTOOLS_JAR + " --rev " + majorVersion
                );

                // no need for making the console non-readable
                // if it errors, there is nothing we can do....
                // builder.inheritIO();
                try {
                    Process process = builder.start();
                    process.waitFor();
                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });
        });

        service.shutdown();
    }

    void setupBuildInfo(){
        CacheJson cache = new CacheJson().fromJson();
        SpigotVersionCollector spigotCollector = new SpigotVersionCollector(cache);

        javaVersions = new JavaVersionCollector().getJavaVersions();
        minecraftVersions = spigotCollector.getMinecraftVersions();
        nmsVersions = spigotCollector.getNmsVersions();

        cache.toJson();
    }

    void getBuildVersions(String[] versions, VersionParseType parseType){
        if(parseType == VersionParseType.DEFAULT){
            buildVersions.addAll(Arrays.stream(versions).toList());
            return;
        }

        // get all sub-major versions
        if(parseType == VersionParseType.SUBVERSIONS) {
            for (String version : versions) {
                nmsVersions.values()
                        .forEach(mv -> {
                            if (mv.getVersion().contains(version))
                                buildVersions.add(mv.getVersion());
                        });
            }
            return;
        }

        // get newest versions
        Collection<MinecraftVersion> newestList = minecraftVersions
                .stream()
                .collect(Collectors.toMap(
                        MinecraftVersion::getMajor,
                        mv -> mv,

                        BinaryOperator.maxBy(Comparator.comparingInt(MinecraftVersion::getMinor))
                )).values();

        buildVersions.addAll(newestList
                .stream()
                .map(MinecraftVersion::getVersion)
                .toList());
    }

    void checkJavaVersionsRequirements(String[] minecraftVersions){

    }

}
