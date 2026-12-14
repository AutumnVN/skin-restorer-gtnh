package autumnvn.skinrestorer.skin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

public class SkinStore {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .create();

    private final File file;
    private final Map<String, SkinEntry> entries = new LinkedHashMap<>();

    public SkinStore(File file) {
        this.file = file;
    }

    public static String key(String playerName) {
        return playerName.toLowerCase(Locale.ROOT);
    }

    public void load() throws IOException {
        entries.clear();
        if (!file.isFile()) {
            save();
            return;
        }
        String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        if (json.trim().isEmpty()) {
            return;
        }
        Data data;
        try {
            data = GSON.fromJson(json, Data.class);
        } catch (JsonSyntaxException e) {
            throw new IOException("Invalid " + file + ": " + e.getMessage(), e);
        }
        if (data != null && data.players != null) {
            for (Map.Entry<String, SkinEntry> entry : data.players.entrySet()) {
                if (entry.getValue() != null && entry.getValue().source != null) {
                    entry.getValue().manual = true;
                    entries.put(key(entry.getKey()), entry.getValue());
                }
            }
        }
    }

    public void save() throws IOException {
        Data data = new Data();
        data.players = new LinkedHashMap<>();
        for (Map.Entry<String, SkinEntry> entry : entries.entrySet()) {
            data.players.put(entry.getKey(), entry.getValue());
        }
        File parent = file.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        Files.write(file.toPath(), GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
    }

    public synchronized SkinEntry get(String playerName) {
        return entries.get(key(playerName));
    }

    public synchronized void put(String playerName, SkinEntry entry) {
        entries.put(key(playerName), entry);
    }

    public synchronized void remove(String playerName) {
        entries.remove(key(playerName));
    }

    public synchronized Collection<Map.Entry<String, SkinEntry>> entries() {
        return new LinkedHashMap<>(entries).entrySet();
    }

    private static class Data {
        Map<String, SkinEntry> players;
    }
}
