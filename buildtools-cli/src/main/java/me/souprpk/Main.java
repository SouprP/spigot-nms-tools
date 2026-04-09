package me.souprpk;

import me.souprpk.build.BuildThreadPool;
import me.souprpk.utils.JavaVersionCollector;
import me.souprpk.utils.SpigotVersionCollector;
import me.souprpk.utils.SystemSetup;
import org.apache.commons.cli.*;
import org.apache.commons.cli.help.HelpFormatter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;

public class Main {
    private static final String CLI = "java -jar buildtools-cli.jar";
    private static final String HEADER = "";
    private static final String FOOTER = "";


    public static void main(String[] args) throws ParseException, IOException, InterruptedException {
//        FileUtils.downloadLatestBuildTools("");
//        System.out.println(System.getProperty("os.name"));
//        System.out.println(OsUtils.isWindows());
//        SystemSetup.downloadLatestBuildTools("");
//        SystemSetup.downloadLatestPortableGit("");
        JavaVersionCollector jvm = new JavaVersionCollector();
//        SpigotVersionCollector spigotVersions = new SpigotVersionCollector();


//        jvm.getVersions().forEach((k,v) -> {
//            System.out.println(k + "    " + v);
//        });
//
//        spigotVersions.getNmsVersions().forEach((k,v) -> {
//            System.out.println(k + "    " + Arrays.toString(v.getJavaVersions()) + "  " + jvm.hasRequiredJava(v.getJavaVersions()));
//        });

//        Option threads = new Option("threads", "prints this message");
        Option help = new Option("h", "help", false, "prints this help message");
        Option versions = new Option("v", "versions", true, "which versions to compile, ex. 1.18,1.19");
        Option threads = new Option("t", "threads", true, "how many threads to use, default: -1 (all available)");
        Option output = new Option("o", "output", true, "build output folder");

        Options options = new Options();
        options.addOption(help);
        options.addOption(versions);
        options.addOption(threads);
        options.addOption(output);

        HelpFormatter formatter = HelpFormatter.builder().get();
//        formatter.printHelp(CLI, HEADER, options, FOOTER, true);

        CommandLineParser parser = new DefaultParser();
        CommandLine cmd = parser.parse(options, args);


        int thread_count = -1;
        String[] versions_array = null;
        String folder = "";

        if(cmd.hasOption(help)) {
            formatter.printHelp(CLI, HEADER, options, FOOTER, true);
            return;
        }

        if(cmd.hasOption(threads))
            thread_count = cmd.getParsedOptionValue(threads);

        if(cmd.hasOption(output)) {
            folder = cmd.getOptionValue(output);
            Path path = Paths.get(folder);
            if(!Files.exists(path))
                Files.createDirectory(path);
        }

        if(!cmd.hasOption(versions))
            return;

        String temp = cmd.getParsedOptionValue(versions);
        versions_array = temp.split(",");

        SystemSetup.downloadBuildTools(folder);
        SystemSetup.installPortableGit(folder);

        BuildThreadPool executor = new BuildThreadPool(versions_array, thread_count, folder);
//        while (true);
    }
}
