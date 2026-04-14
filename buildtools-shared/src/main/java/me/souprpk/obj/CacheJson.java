package me.souprpk.obj;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.stream.JsonReader;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CacheJson {
    /**
     * Integer - java class version
     * String - system path to version
     */
    private Map<Integer, String> cachedJavaList = new HashMap<>();

    /**
     *  Yup
     */
    private List<MinecraftVersion> cachedVersions = new ArrayList<>();

    public CacheJson(){};

    public CacheJson(Map<Integer, String> javaList, List<MinecraftVersion> minecraftVersions){
        this.cachedJavaList = javaList;
        this.cachedVersions = minecraftVersions;
    }

    public void toJson() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();

        try (FileWriter writer = new FileWriter("cache.json")) {
            gson.toJson(this, writer);
            writer.flush();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public CacheJson fromJson(){
        Gson gson = new Gson();
        CacheJson json = null;
        try (FileReader reader = new FileReader("cache.json")) {
            json = gson.fromJson(reader, CacheJson.class);
        } catch (IOException ignored) {
            // if there is no file or anything else happens
            // we just dont care, return null
        }

        return json;
    }


    public Map<Integer, String> getJavaList() {
        return cachedJavaList;
    }

    public List<MinecraftVersion> getCachedVersions() {
        return cachedVersions;
    }
}
