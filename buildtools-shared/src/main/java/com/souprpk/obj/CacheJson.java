package com.souprpk.obj;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CacheJson {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DEFAULT_CACHE_PATH = Path.of("cache.json");

    /**
     * Integer - java class version
     * String - system path to version
     */
    private Map<Integer, String> cachedJavaList = new HashMap<>();

    private List<MinecraftVersion> cachedVersions = new ArrayList<>();

    public CacheJson() {
    }

    public CacheJson(Map<Integer, String> javaList, List<MinecraftVersion> minecraftVersions) {
        this.cachedJavaList = javaList != null ? javaList : new HashMap<>();
        this.cachedVersions = minecraftVersions != null ? minecraftVersions : new ArrayList<>();
    }

    public void toJson() {
        toJson(DEFAULT_CACHE_PATH);
    }

    public void toJson(Path path) {
        try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(this, writer);
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException("Failed to write cache file: " + path, e);
        }
    }

    public CacheJson fromJson() {
        return fromJson(DEFAULT_CACHE_PATH);
    }

    public CacheJson fromJson(Path path) {
        if (!Files.exists(path))
            return null;

        try (Reader reader = Files.newBufferedReader(path)) {
            return GSON.fromJson(reader, CacheJson.class);
        } catch (IOException | JsonParseException ignored) {
            // if the cache is missing or corrupted, ignore it and rebuild
            return null;
        }
    }

    public Map<Integer, String> getJavaList() {
        return cachedJavaList != null ? cachedJavaList : new HashMap<>();
    }

    public List<MinecraftVersion> getCachedVersions() {
        return cachedVersions != null ? cachedVersions : new ArrayList<>();
    }
}
