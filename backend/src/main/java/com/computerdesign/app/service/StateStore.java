package com.computerdesign.app.service;

import com.computerdesign.app.model.AppState;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class StateStore {

    private final Path stateFile = Paths.get("data", "app-state.json");
    private final ObjectMapper objectMapper;

    public StateStore() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public synchronized AppState load() {
        try {
            if (!Files.exists(stateFile)) {
                Files.createDirectories(stateFile.getParent());
                return null;
            }
            return objectMapper.readValue(Files.readString(stateFile, StandardCharsets.UTF_8), AppState.class);
        } catch (IOException ex) {
            throw new IllegalStateException("读取状态文件失败: " + ex.getMessage(), ex);
        }
    }

    public synchronized void save(AppState state) {
        try {
            Files.createDirectories(stateFile.getParent());
            String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(state);
            Files.writeString(stateFile, json, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("保存状态文件失败: " + ex.getMessage(), ex);
        }
    }
}
