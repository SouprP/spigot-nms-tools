package com.souprpk;

import com.souprpk.build.BuildInfo;
import com.souprpk.build.BuildThreadPool;
import com.souprpk.enums.VersionParseType;
import com.souprpk.obj.CacheJson;
import com.souprpk.obj.MinecraftVersion;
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
import java.util.List;
import java.util.Map;

public class Main {
    private static final String CLI = "java -jar buildtools-cli.jar";
    private static final String HEADER = "";
    private static final String FOOTER = "";

    private List<MinecraftVersion> minecraftVersions;
    private Map<String, MinecraftVersion> nmsVersions;
    private Map<Integer, String> javaVersions;

    public static void main(String[] args) throws ParseException, IOException, InterruptedException {
        Option help = new Option("h", "help", false, "prints this help message");
        Option scan = new Option("ls", "list", true
                , "Scans and lists available spigot versions (omits versions which are compatible with newer nms releases");
        scan.setOptionalArg(true);

        Option versions = new Option("v", "versions", true, "which versions to compile, ex. 1.18,1.19.2");
        Option allVersions = new Option("av", false, "compiles all available versions");
        Option subVersions = new Option("sv", true, "compiles all subversions of the specified major versions");
        Option newestVersions = new Option("nv", false, "Builds newest available NMS of every major version");
        Option threads = new Option("t", "threads", true, "how many threads to use, default: -1 (all available)");
        threads.setType(Integer.class);

        Option output = new Option("o", "output", true, "build output folder");

        Options options = new Options();
        options.addOption(help);
        options.addOption(scan);
        options.addOption(versions);
        options.addOption(allVersions);
        options.addOption(subVersions);
        options.addOption(newestVersions);
        options.addOption(threads);
        options.addOption(output);

        HelpFormatter formatter = HelpFormatter.builder().get();
        //        formatter.printHelp(CLI, HEADER, options, FOOTER, true);

        CommandLineParser parser = new DefaultParser();
        CommandLine cmd = parser.parse(options, args);


        int thread_count = -1;
        String[] versions_array = null;
        String folder = "";

        if (cmd.hasOption(help)) {
            formatter.printHelp(CLI, HEADER, options, FOOTER, true);
            return;
        }

        if (cmd.hasOption(scan)) {
            // get cache if available and then scan
            CacheJson cache = new CacheJson().fromJson();
            SpigotVersionCollector spigotCollector = new SpigotVersionCollector(cache);

            // optional args, may be null
            String temp = cmd.getParsedOptionValue(scan);
            String[] scanArgs;
            if (temp != null)
                scanArgs = temp.split(",");
            else {
                scanArgs = new String[]{};
            }

            // list all versions
            spigotCollector.getNmsVersions().forEach((nms, version) -> {
                if (scanArgs.length > 0 && Arrays.stream(scanArgs).noneMatch(arg -> version.getVersion().startsWith(arg)))
                    return;

                System.out.println(OsUtils.formatStringLength(version.getVersion(), 10) + "->  " + version.getNmsVersion());
            });

            // update cache
            cache = new CacheJson(null, spigotCollector.getMinecraftVersions());
            cache.toJson();
            return;
        }

        if (cmd.hasOption(threads))
            thread_count = cmd.getParsedOptionValue(threads);

        if (cmd.hasOption(output)) {
            folder = cmd.getOptionValue(output);
            Path path = Paths.get(folder);
            if (!Files.exists(path))
                Files.createDirectory(path);
        }

        if (!cmd.hasOption(versions) && !cmd.hasOption(subVersions) && !cmd.hasOption(newestVersions) && !cmd.hasOption(allVersions))
            return;

        // only option can be choosen
        int choosen = 0;
        if (cmd.hasOption(versions))
            choosen++;
        if (cmd.hasOption(subVersions))
            choosen++;
        if (cmd.hasOption(newestVersions))
            choosen++;
        if (cmd.hasOption(allVersions))
            choosen++;

        if (choosen > 1)
            throw new RuntimeException("Choose only one option: -v, -av, -sv or -nv ");

        String temp = "";
        VersionParseType parseType = VersionParseType.DEFAULT;
        if (cmd.hasOption(versions)) {
            temp = cmd.getParsedOptionValue(versions);
        }else if(cmd.hasOption(allVersions)){
            parseType = VersionParseType.ALL;
        }else if(cmd.hasOption(subVersions)){
            temp = cmd.getOptionValue(subVersions);
            parseType = VersionParseType.SUBVERSIONS;
        }else{
            parseType = VersionParseType.NEWEST;
        }

        // both -v and -av need to get split
        versions_array = temp.split(",");

        SystemSetup.downloadBuildTools(folder);
        SystemSetup.installPortableGit(folder);
        SystemSetup.installMavenBinaries(folder);

        BuildInfo buildInfo = new BuildInfo(versions_array, parseType);
        new BuildThreadPool(buildInfo, thread_count, folder);
    }

}
