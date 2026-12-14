package autumnvn.skinrestorer.server;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import autumnvn.skinrestorer.SkinRestorer;
import autumnvn.skinrestorer.network.SkinNetwork;
import autumnvn.skinrestorer.skin.Skin;
import autumnvn.skinrestorer.skin.SkinEntry;
import autumnvn.skinrestorer.skin.SkinResolver;
import autumnvn.skinrestorer.skin.SkinStore;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ServerSkins {

    public static final ServerSkins INSTANCE = new ServerSkins();

    private static final int JOIN_DELAY_TICKS = 40;

    private static final ThreadFactory THREAD_FACTORY = new ThreadFactory() {

        private final AtomicInteger counter = new AtomicInteger();

        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "SkinRestorer-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        }
    };

    private final ConcurrentLinkedQueue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    private final Map<String, Skin> resolved = new ConcurrentHashMap<>();
    private final Map<EntityPlayerMP, Integer> joinSends = new ConcurrentHashMap<>();

    private ExecutorService pool;
    private SkinStore store;
    private int ticks;

    private ServerSkins() {
    }

    public void onServerStarted() {
        if (pool == null || pool.isShutdown()) {
            pool = Executors.newFixedThreadPool(2, THREAD_FACTORY);
        }
        store = new SkinStore(SkinRestorer.skinsFile());
        try {
            store.load();
        } catch (IOException e) {
            SkinRestorer.LOG.error("Could not load " + SkinRestorer.skinsFile(), e);
        }
        resolved.clear();
        for (Map.Entry<String, SkinEntry> entry : store.entries()) {
            loadCached(entry.getKey(), entry.getValue());
        }
    }

    public void onServerStopping() {
        save();
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
    }

    private void save() {
        if (store == null) {
            return;
        }
        try {
            store.save();
        } catch (IOException e) {
            SkinRestorer.LOG.error("Could not save " + SkinRestorer.skinsFile(), e);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP)) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.player;
        String name = player.getCommandSenderName();

        SkinEntry entry = store.get(name);
        if (entry == null) {
            entry = new SkinEntry(SkinEntry.MOJANG + ":" + name, SkinEntry.AUTO);
        }
        ensureResolved(name, entry, false);
        joinSends.put(player, ticks + JOIN_DELAY_TICKS);
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            joinSends.remove(event.player);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ticks++;
        Runnable task;
        while ((task = tasks.poll()) != null) {
            try {
                task.run();
            } catch (Throwable t) {
                SkinRestorer.LOG.error("Skin task failed", t);
            }
        }
        if (joinSends.isEmpty()) {
            return;
        }
        for (Map.Entry<EntityPlayerMP, Integer> pending : new ArrayList<>(joinSends.entrySet())) {
            if (ticks >= pending.getValue()) {
                joinSends.remove(pending.getKey());
                if (pending.getKey().playerNetServerHandler != null) {
                    SkinNetwork.sendTo(pending.getKey(), allResolved());
                }
            }
        }
    }

    public void set(String playerName, SkinEntry entry) {
        SkinEntry previous = store.get(playerName);
        entry.manual = true;
        store.put(playerName, entry);
        save();
        ensureResolved(playerName, entry, true, previous, true);
    }

    public void clear(String playerName) {
        store.remove(playerName);
        resolved.remove(SkinStore.key(playerName));
        save();
        SkinNetwork.sendRemoval(playerName);
    }

    public void reset(String playerName) {
        clear(playerName);
        ensureResolved(playerName, new SkinEntry(SkinEntry.MOJANG + ":" + playerName, SkinEntry.AUTO), true);
    }

    public void refresh(String playerName) {
        SkinEntry entry = store.get(playerName);
        if (entry == null) {
            entry = new SkinEntry(SkinEntry.MOJANG + ":" + playerName, SkinEntry.AUTO);
        }
        ensureResolved(playerName, entry, true);
    }

    public List<Skin> allResolved() {
        return new ArrayList<>(resolved.values());
    }

    private void loadCached(String playerName, SkinEntry entry) {
        if (entry == null || entry.hash == null) {
            return;
        }
        File file = new File(SkinRestorer.cacheDir(), entry.hash);
        if (!file.isFile()) {
            return;
        }
        try {
            byte[] png = java.nio.file.Files.readAllBytes(file.toPath());
            resolved.put(SkinStore.key(playerName), new Skin(playerName, entry.hash, entry.isSlim(), png));
        } catch (IOException e) {
            SkinRestorer.LOG.warn("Could not read cached skin " + file, e);
        }
    }

    public void ensureResolved(String playerName, SkinEntry entry, boolean force) {
        ensureResolved(playerName, entry, force, null, false);
    }

    private void ensureResolved(
        String playerName,
        SkinEntry entry,
        boolean force,
        SkinEntry previous,
        boolean rollback) {
        String key = SkinStore.key(playerName);
        if (entry == null) {
            return;
        }
        if (!force && resolved.containsKey(key)) {
            return;
        }
        if (!force && entry.hash != null) {
            loadCached(playerName, entry);
            if (resolved.containsKey(key)) {
                return;
            }
        }
        final SkinEntry target = entry;
        executor().submit(() -> {
            try {
                Skin skin = SkinResolver.resolve(playerName, target);
                try {
                    File cache = new File(SkinRestorer.cacheDir(), skin.hash);
                    if (!cache.isFile()) {
                        cache.getParentFile()
                            .mkdirs();
                        java.nio.file.Files.write(cache.toPath(), skin.png);
                    }
                } catch (IOException e) {
                    SkinRestorer.LOG.warn("Could not cache skin " + skin.hash, e);
                }
                tasks.add(() -> onResolved(playerName, target, skin));
            } catch (Throwable t) {
                if (target.manual) {
                    SkinRestorer.LOG.warn("Could not resolve skin for {}: {}", playerName, t.getMessage());
                } else {
                    SkinRestorer.LOG.debug("Could not resolve skin for {}: {}", playerName, t.getMessage());
                }
                if (rollback) {
                    tasks.add(() -> rollback(playerName, target, previous));
                }
            }
        });
    }

    private void rollback(String playerName, SkinEntry entry, SkinEntry previous) {
        if (store.get(playerName) != entry) {
            return;
        }
        if (previous == null) {
            store.remove(playerName);
            save();
            return;
        }
        store.put(playerName, previous);
        save();
        if (resolved.containsKey(SkinStore.key(playerName))) {
            return;
        }
        loadCached(playerName, previous);
        Skin skin = resolved.get(SkinStore.key(playerName));
        if (skin != null) {
            SkinNetwork.sendToAll(skin);
        }
    }

    private ExecutorService executor() {
        if (pool == null || pool.isShutdown()) {
            pool = Executors.newFixedThreadPool(2, THREAD_FACTORY);
        }
        return pool;
    }

    private void onResolved(String playerName, SkinEntry entry, Skin skin) {
        SkinEntry stored = store.get(playerName);
        if (stored != null && stored != entry) {
            return;
        }
        if (stored == null && entry.manual) {
            return;
        }
        resolved.put(SkinStore.key(playerName), skin);
        entry.hash = skin.hash;
        entry.slim = skin.slim;
        if (stored == entry) {
            save();
        }
        SkinRestorer.LOG.info("Resolved skin for {}: {} ({})", playerName, skin.hash, skin.slim ? "slim" : "classic");
        if (MinecraftServer.getServer() != null) {
            SkinNetwork.sendToAll(skin);
        }
    }
}
