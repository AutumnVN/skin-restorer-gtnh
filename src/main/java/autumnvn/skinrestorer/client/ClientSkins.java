package autumnvn.skinrestorer.client;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.entity.player.EntityPlayer;

import autumnvn.skinrestorer.SkinRestorer;
import autumnvn.skinrestorer.network.PacketSkinInfo;
import autumnvn.skinrestorer.skin.Skin;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;

public final class ClientSkins {

    private static final String TEXTURE_URL = "https://textures.minecraft.net/texture/";

    private static final Pattern HASH = Pattern.compile("[0-9a-f]{40}");

    private static final Map<String, Skin> byName = new ConcurrentHashMap<>();
    private static final Map<String, String> applied = new ConcurrentHashMap<>();

    private ClientSkins() {
    }

    public static void receive(PacketSkinInfo packet) {
        for (PacketSkinInfo.Entry entry : packet.entries) {
            if (entry.hash.isEmpty()) {
                remove(entry.name);
            } else {
                put(entry.toSkin());
            }
        }
    }

    public static void remove(String name) {
        byName.remove(key(name));
        applied.remove(key(name));
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return;
        }
        for (Object object : mc.theWorld.playerEntities) {
            if (object instanceof AbstractClientPlayer
                && ((AbstractClientPlayer) object).getCommandSenderName()
                    .equalsIgnoreCase(name)) {
                AbstractClientPlayer player = (AbstractClientPlayer) object;
                mc.func_152342_ad()
                    .func_152790_a(player.getGameProfile(), player, true);
                return;
            }
        }
    }

    public static void put(Skin skin) {
        if (!HASH.matcher(skin.hash)
            .matches()) {
            SkinRestorer.LOG.warn("Invalid skin hash for {}: {}", skin.name, skin.hash);
            return;
        }
        byName.put(key(skin.name), skin);
        applied.remove(key(skin.name));
        SkinRestorer.LOG.debug("Skin for {}: {} ({})", skin.name, skin.hash, skin.slim);
        Minecraft.getMinecraft()
            .func_152344_a(ClientSkins::reapplyAll);
    }

    public static boolean provide(SkinManager manager, GameProfile profile, SkinManager.SkinAvailableCallback callback,
        File skinCacheDir) {
        Skin skin = byName.get(key(profile.getName()));
        if (skin == null) {
            return false;
        }
        if (!writeCacheFile(skinCacheDir, skin)) {
            return false;
        }
        final MinecraftProfileTexture texture = texture(skin);
        Minecraft.getMinecraft()
            .func_152344_a(() -> manager.func_152789_a(texture, Type.SKIN, callback));
        return true;
    }

    public static Map<Type, MinecraftProfileTexture> cachedTextures(GameProfile profile, File skinCacheDir) {
        Skin skin = byName.get(key(profile.getName()));
        if (skin == null) {
            return null;
        }
        if (!writeCacheFile(skinCacheDir, skin)) {
            return null;
        }
        Map<Type, MinecraftProfileTexture> map = new HashMap<>();
        map.put(Type.SKIN, texture(skin));
        return map;
    }

    private static MinecraftProfileTexture texture(Skin skin) {
        Map<String, String> metadata = new HashMap<>();
        if (skin.slim) {
            metadata.put("model", "slim");
        }
        return new MinecraftProfileTexture(TEXTURE_URL + skin.hash, metadata);
    }

    private static boolean writeCacheFile(File skinCacheDir, Skin skin) {
        File dir = new File(skinCacheDir, skin.hash.substring(0, 2));
        File file = new File(dir, skin.hash);
        if (file.isFile() && file.length() == skin.png.length) {
            return true;
        }
        try {
            dir.mkdirs();
            Files.write(file.toPath(), skin.png);
            return true;
        } catch (IOException e) {
            SkinRestorer.LOG.error("Could not write " + file, e);
            return false;
        }
    }

    public static void reapplyAll() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            return;
        }
        for (Object object : mc.theWorld.playerEntities) {
            if (object instanceof AbstractClientPlayer) {
                reapply((AbstractClientPlayer) object);
            }
        }
    }

    public static void reapply(AbstractClientPlayer player) {
        String name = player.getCommandSenderName();
        Skin skin = byName.get(key(name));
        if (skin == null) {
            return;
        }
        if (skin.hash.equals(applied.get(key(name)))) {
            return;
        }
        applied.put(key(name), skin.hash);
        Minecraft.getMinecraft()
            .func_152342_ad()
            .func_152790_a(player.getGameProfile(), player, false);
    }

    public static void reapply(EntityPlayer player) {
        if (player instanceof AbstractClientPlayer) {
            reapply((AbstractClientPlayer) player);
        }
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
