package me.souprpk.build;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class BuildThreadPool {
    private static final int SYSTEM_THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final String CMD_FLAGS = " --compile-if-changed --remapped --o ";
    private static final String BUILDTOOLS_JAR = "BuildTools.jar";

    public BuildThreadPool(String[] majorVersions, int threadCount, String outputFolder) {
        if(threadCount == -1)
            threadCount = SYSTEM_THREAD_COUNT;

        ExecutorService service = Executors.newFixedThreadPool(threadCount);

        AtomicInteger compteledCount = new AtomicInteger();
        List<String> versionsToCompile = new ArrayList<>();
        Arrays.stream(majorVersions).forEach(majorVersion -> {
//            System.out.println(majorVersion);
            service.submit(() -> {
                ProcessBuilder builder = new ProcessBuilder();
                builder.directory(Paths.get(outputFolder, "PortableGit", "bin").toFile());
//                builder.command("./PortableGit/git-bash.exe", "-c", "java -jar " + BUILDTOOLS_JAR + " --rev " + k + CMD_FLAGS + k);
//                builder.command("bash.exe", "-c", "ls ../..");
//                builder.command("bash.exe", "-c", "echo " + majorVersion);

                builder.command("bash.exe", "-c", "cd ../.. && ls"
                        + "&& mkdir -p " + majorVersion
                        + "&& cd " + majorVersion
                        + "&& java -jar ../" + BUILDTOOLS_JAR + " --rev " + majorVersion
                );
//                builder.command("bash.exe", "-c", "cd ../.. && java -jar " + BUILDTOOLS_JAR + " --rev " + majorVersion + " --o " + majorVersion + "/");
                builder.inheritIO();
                try {
                    Process process = builder.start();
                    process.waitFor();
                    compteledCount.getAndIncrement();
                    System.out.println(compteledCount.get());
//                    process.wait();
                } catch (IOException | InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });
        });

//        service.submit(() -> {
//            ProcessBuilder builder = new ProcessBuilder();
//            builder.command("java -jar " + BUILDTOOLS_JAR + " --rev" + CMD_FLAGS);
//        });
        service.shutdown();
//        service.awaitTermination(9999, TimeUnit.DAYS);
    }
}
