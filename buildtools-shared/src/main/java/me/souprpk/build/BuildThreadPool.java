package me.souprpk.build;

import me.souprpk.obj.CacheJson;
import me.souprpk.obj.MinecraftVersion;
import me.souprpk.utils.JavaVersionCollector;
import me.souprpk.utils.SpigotVersionCollector;
import me.souprpk.utils.SystemSetup;

import java.io.File;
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
    private static final String CMD_FLAGS = "--compile-if-changed --remapped";
    private static final String CMD_COMPILE_CHANGED = "--compile-if-changed";
    private static final String CMD_MOJANG_REMAPPED = "--remapped";
    private static final String BUILDTOOLS_JAR = "../BuildTools.jar";

    private final List<MinecraftVersion> buildVersions = new ArrayList<>();
    private List<MinecraftVersion> minecraftVersions;
    private Map<String, MinecraftVersion> nmsVersions;
//    private Map<Integer, String> javaVersions;

    private JavaVersionCollector jvm;
    private final ExecutorService service;
//    private final List<String> buildVersions = new ArrayList<>();

    public BuildThreadPool(String[] versions, VersionParseType parseType, int threadCount, String outputFolder) {
        if(threadCount == -1)
            threadCount = SYSTEM_THREAD_COUNT;

        // setup thread pool and build info
        service = Executors.newFixedThreadPool(threadCount);
        setupBuildInfo();

        // get versions to be built
        getBuildVersions(versions, parseType);
        checkJavaVersionsRequirements();

//        buildVersions.forEach(
//                System.out::println
//        );

//        if(true)
//            return;
        // add tasks
        buildVersions.forEach(build -> {
            service.submit(() -> {
                ProcessBuilder builder = new ProcessBuilder();

                // create a folder for each build process
                File folder = Paths.get(outputFolder, build.getVersion()).toFile();
                folder.mkdirs();

                // environment setup
                Map<String, String> env = builder.environment();
                builder.directory(folder);

                String pathKey = env.containsKey("Path") ? "Path" : "PATH";
                String currentPath = env.getOrDefault(pathKey, "");

                String mavenBin = Paths.get(outputFolder).toAbsolutePath()
                        + File.separator + SystemSetup.MAVEN_FOLDER
                        + File.separator + "bin";

                String gitBin = Paths.get(outputFolder).toAbsolutePath()
                        + File.separator + SystemSetup.PORTABLE_FOLDER
                        + File.separator + "bin";

                String mavenHome = Paths.get(outputFolder,SystemSetup.MAVEN_FOLDER).toAbsolutePath().toString();
                builder.environment().put("MAVEN_HOME", mavenHome);
                builder.environment().put("M2_HOME", mavenHome);


                String newPath = mavenBin + File.pathSeparator + gitBin + File.pathSeparator + currentPath;
                builder.environment().put(pathKey, newPath);

//                System.out.println(newPath);
//                builder.command("bash", "-c", "pwd");
                builder.command(
                        jvm.getRequiredJavaPath(build.getJavaVersions()),
//                        "-Xms256m",
//                        "-Xmx512m",
                        "-jar",
                        BUILDTOOLS_JAR,
                        "--rev",
                        build.getVersion(),
                        CMD_COMPILE_CHANGED,
                        CMD_MOJANG_REMAPPED
                );

//                builder.directory(Paths.get(outputFolder, "PortableGit", "bin").toFile());
//                builder.command("bash.exe", "-c", "cd ../.. && ls"
//                        + "&& mkdir -p " + majorVersion
//                        + "&& cd " + majorVersion
//                        + "&& java -jar ../" + BUILDTOOLS_JAR + " --rev " + majorVersion
//                );

                // no need for making the console non-readable
                // if it errors, there is nothing we can do....
                 builder.inheritIO();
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

        jvm = new JavaVersionCollector();
        minecraftVersions = spigotCollector.getMinecraftVersions();
        nmsVersions = spigotCollector.getNmsVersions();

        new CacheJson(jvm.getJavaVersions(), minecraftVersions).toJson();
    }

    void getBuildVersions(String[] versions, VersionParseType parseType){
        if(parseType == VersionParseType.DEFAULT){
//            buildVersions.addAll(Arrays.stream(versions).toList());
            List<String> tempList = Arrays.stream(versions).toList();

            buildVersions.addAll(minecraftVersions
                    .stream()
                    .filter(mv -> tempList.contains(mv.getVersion()))
                    .toList());
            return;
        }

        // get all sub-major versions
        if(parseType == VersionParseType.SUBVERSIONS) {
//            buildVersions.addAll(nmsVersions.values());
            for (String version : versions) {
                nmsVersions.values()
                        .forEach(mv -> {
                            if (mv.getVersion().contains(version))
                                buildVersions.add(mv);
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

        buildVersions.addAll(newestList);
//        buildVersions.addAll(newestList
//                .stream()
//                .map(MinecraftVersion::getVersion)
//                .toList());
    }

    void checkJavaVersionsRequirements(){
        buildVersions.forEach(build -> {
            if(!jvm.hasRequiredJava(build.getJavaVersions())){
                throw new RuntimeException("You dont have required java versions.");
//                throw new RuntimeException("You dont have required java version for: "
//                        + build + ", required java: "
//                        + Arrays.toString(Arrays
//                                        .stream()
//                                        .mapToObj(jvm::classFormatToVersion)
//                                        .toArray(String[]::new)));
            }
        });
    }

}
