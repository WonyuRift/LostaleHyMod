package com.lostale.hylostale.store;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.lostale.hylostale.ui.LostaleHudService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class PersistantRpgStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, LostaleHudService.RpgState>>(){}.getType();
    private final Object ioLock = new Object();
    private volatile  boolean dirty = false;

    private final Path file;
    private final ConcurrentHashMap<UUID, LostaleHudService.RpgState> data = new ConcurrentHashMap<>();

    public PersistantRpgStore(Path worldDir) {
        this.file = worldDir.resolve("lostale_data").resolve("players.json");
    }

    public void load() {
        data.clear();
        if (!Files.exists(file)) return;

        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<String, LostaleHudService.RpgState> raw = GSON.fromJson(r, MAP_TYPE);
            if (raw == null) return;
            raw.forEach((k, v) -> {
                try { data.put(UUID.fromString(k), v); } catch (Exception ignored) {}
            });
        } catch (IOException e) {
            throw new RuntimeException("Failed to load XP store: " + file, e);
        }
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Map<String, LostaleHudService.RpgState> raw = new java.util.HashMap<>();
            data.forEach((k, v) -> raw.put(k.toString(), v));

            try (BufferedWriter w = Files.newBufferedWriter(
                    file, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                GSON.toJson(raw, MAP_TYPE, w);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to save XP store: " + file, e);
        }
    }

    public LostaleHudService.RpgState get(UUID uuid) {
        return data.get(uuid);
    }

    public void put(UUID uuid, LostaleHudService.RpgState state) {
        data.put(uuid, state);
        dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void flushIfDirty() {
        if (!dirty) return;
        synchronized (ioLock) {
            if (!dirty) return;
            saveUnsafeLocked();
            dirty = false;
        }
    }

    private void saveUnsafeLocked() {
        try {
            Files.createDirectories(file.getParent());

            Map<String, LostaleHudService.RpgState> raw = new java.util.HashMap<>();
            data.forEach((k, v) -> raw.put(k.toString(), v));

            // écriture atomique: tmp -> move
            Path tmp = file.resolveSibling(file.getFileName().toString() + ".tmp");

            try (BufferedWriter w = Files.newBufferedWriter(
                    tmp, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                GSON.toJson(raw, MAP_TYPE, w);
            }

            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

        } catch (IOException e) {
            throw new RuntimeException("Failed to save RPG store: " + file, e);
        }
    }
}
