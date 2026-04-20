package com.souprpk.build;

import com.souprpk.obj.MinecraftVersion;
import com.souprpk.utils.JavaVersionCollector;
import org.apache.commons.cli.CommandLine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

//import org.apache.commons.cli.*;

public class OptionsParser {
    private final List<MinecraftVersion> buildVersions = new ArrayList<>();
    private List<MinecraftVersion> minecraftVersions;
    private Map<String, MinecraftVersion> nmsVersions;

    private JavaVersionCollector jvm;

    public OptionsParser(CommandLine cmd){

    }
}
