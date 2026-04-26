package com.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class JsonFileUtil {

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public static <T> List<T> readList(String filePath, Type listType) {
        File file = new File(filePath);
        if (!file.exists()) {
            return new ArrayList<>();
        }
        try (Reader reader = new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8)) {
            List<T> list = gson.fromJson(reader, listType);
            return list != null ? list : new ArrayList<>();
        } catch (IOException e) {
            System.err.println("[JsonFileUtil] 读取失败: " + filePath + " - " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public static <T> void writeList(String filePath, List<T> list) {
        File file = new File(filePath);
        file.getParentFile().mkdirs();
        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {
            gson.toJson(list, writer);
        } catch (IOException e) {
            System.err.println("[JsonFileUtil] 写入失败: " + filePath + " - " + e.getMessage());
        }
    }

    public static Gson getGson() {
        return gson;
    }
}
