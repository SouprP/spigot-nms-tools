package com.souprpk;

import com.souprpk.build.BuildInfo;
import com.souprpk.build.BuildThreadPool;
import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.CacheJson;
import com.souprpk.utils.OsUtils;
import com.souprpk.utils.SpigotVersionCollector;
import com.souprpk.utils.SystemSetup;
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

    public static void main(String[] args) throws IOException {
        Option help = new Option("h", "help", false, "prints this help message");
        Option scan = new Option("ls", "list", true,
                "Scans and lists available spigot versions (omits versions which are compatible with newer nms releases)");
        scan.setOptionalArg(true);

        Option versions = new Option("v", "versions", true, "which versions to compile, ex. 1.18,1.19.2");
        Option allVersions = new Option("av", false, "compiles all available versions");
        Option subVersions = new Option("sv", true, "compiles all subversions of the specified major versions");
        Option newestVersions = new Option("nv", false, "Builds newest available NMS of every major version");
        Option threads = new Option("t", "threads", true, "how many threads to use, default: -1 (all available)");
        threads.setType(Integer.class);

        Option output = new Option("o", "output", true, "build output folder");

        OptionGroup buildModeGroup = new OptionGroup();
        buildModeGroup.addOption(versions);
        buildModeGroup.addOption(allVersions);
        buildModeGroup.addOption(subVersions);
        buildModeGroup.addOption(newestVersions);

        Options options = new Options();
        options.addOption(help);
        options.addOption(scan);
        options.addOptionGroup(buildModeGroup);
        options.addOption(threads);
        options.addOption(output);

        HelpFormatter formatter = HelpFormatter.builder().get();
        CommandLineParser parser = new DefaultParser();
        CommandLine cmd;

        try {
            cmd = parser.parse(options, args);
        } catch (ParseException e) {
            System.err.println("Error: " + e.getMessage());
            formatter.printHelp(CLI, HEADER, options, FOOTER, true);
            return;
        }

        if (args.length == 0 || cmd.hasOption(help)) {
            formatter.printHelp(CLI, HEADER, options, FOOTER, true);
            return;
        }

        if (cmd.hasOption(scan)) {
            // get cache if available and then scan
            CacheJson existingCache = new CacheJson().fromJson();
            SpigotVersionCollector spigotCollector = new SpigotVersionCollector(existingCache);

            // optional args, may be null
            String temp = cmd.getOptionValue(scan);
            String[] scanArgs = temp != null
                    ? Arrays.stream(temp.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toArray(String[]::new)
                    : new String[]{};

            // list all unique NMS versions
            spigotCollector.getNmsVersions().forEach((nms, version) -> {
                if (scanArgs.length > 0 && Arrays.stream(scanArgs)
                        .noneMatch(arg -> OsUtils.matchesVersionPrefix(version.getVersion(), arg))) {
                    return;
                }

                System.out.println(OsUtils.formatStringLength(version.getVersion(), 10) + "->  " + version.getNmsVersion());
            });

            // update cache while preserving any previously cached Java list
            CacheJson updatedCache = new CacheJson(
                    existingCache != null ? existingCache.getJavaList() : null,
                    spigotCollector.getMinecraftVersions()
            );
            updatedCache.toJson();
            return;
        }

        int threadCount = -1;
        if (cmd.hasOption(threads)) {
            try {
                threadCount = cmd.getParsedOptionValue(threads);
            } catch (ParseException e) {
                System.err.println("Invalid thread count: " + e.getMessage());
                return;
            }
            if (threadCount != -1 && threadCount <= 0) {
                System.err.println("Thread count must be a positive integer or -1 (all available).");
                return;
            }
        }

        String folder = "";
        if (cmd.hasOption(output)) {
            folder = cmd.getOptionValue(output);
            Path path = Paths.get(folder);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        }

        if (buildModeGroup.getSelected() == null) {
            formatter.printHelp(CLI, HEADER, options, FOOTER, true);
            return;
        }

        String temp = "";
        VersionParseType parseType = VersionParseType.DEFAULT;
        if (cmd.hasOption(versions)) {
            temp = cmd.getOptionValue(versions);
        } else if (cmd.hasOption(allVersions)) {
            parseType = VersionParseType.ALL;
        } else if (cmd.hasOption(subVersions)) {
            temp = cmd.getOptionValue(subVersions);
            parseType = VersionParseType.SUBVERSIONS;
        } else {
            parseType = VersionParseType.NEWEST;
        }

        String[] versionsArray = temp.isEmpty() ? new String[]{} : temp.split(",");

        SystemSetup.downloadBuildTools(folder);
        SystemSetup.installPortableGit(folder);
        SystemSetup.installMavenBinaries(folder);

        BuildInfo buildInfo = new BuildInfo(versionsArray, parseType);
        new BuildThreadPool(buildInfo, threadCount, folder);
    }

}
