package me.souprpk.build;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class BuildThreadPool {
    private static final int SYSTEM_THREAD_COUNT = Runtime.getRuntime().availableProcessors();
    private static final String CMD_FLAGS = " --compile-if-changed --remapped --o ";
    private static final String BUILDTOOLS_JAR = "../BuildTools.jar";

    public BuildThreadPool(String[] versions, int threadCount) throws InterruptedException {
        this(versions, threadCount, "");
    }

    public BuildThreadPool(String[] versions, int threadCount, String outputFolder) {
        if(threadCount == -1)
            threadCount = SYSTEM_THREAD_COUNT;

        ExecutorService service = Executors.newFixedThreadPool(threadCount);

        List<String> versionsToCompile = new ArrayList<>();
        Arrays.stream(versions).forEach(k -> {
//            System.out.println(k);
            service.submit(() -> {
                ProcessBuilder builder = new ProcessBuilder();
//                builder.command("java.exe", "-jar " + BUILDTOOLS_JAR + " --rev " + k + CMD_FLAGS + k);
//                builder.command("java.exe", "-jar", BUILDTOOLS_JAR);
                builder.command("./PortableGit/git-bash.exe", "-c", "java -jar " + BUILDTOOLS_JAR + " --rev " + k + CMD_FLAGS + k);
//                builder.redirectInput().file().
                try {
                    Process process = builder.start();
                    process.waitFor();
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
//        service.shutdown();
//        service.awaitTermination(9999, TimeUnit.DAYS);
    }
}
