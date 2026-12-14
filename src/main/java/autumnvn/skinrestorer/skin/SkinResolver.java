package autumnvn.skinrestorer.skin;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

import autumnvn.skinrestorer.util.Web;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class SkinResolver {

    private static final String UUID_URL = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String PROFILE_URL = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final int MAX_PNG_BYTES = 30000;

    private SkinResolver() {
    }

    public static Skin resolve(String playerName, SkinEntry entry) throws IOException {
        if (entry == null || entry.source == null || entry.source.isEmpty()) {
            throw new IOException("no skin source for " + playerName);
        }
        String type = entry.type();
        if (SkinEntry.MOJANG.equals(type)) {
            return resolveMojang(playerName, entry, entry.value());
        }
        if (SkinEntry.WEB.equals(type)) {
            byte[] png = Web.download(entry.value());
            if (png == null) {
                throw new IOException("skin not found: " + entry.value());
            }
            return build(playerName, png, entry.isSlim());
        }
        throw new IOException("unknown provider '" + type + "'");
    }

    private static Skin resolveMojang(String playerName, SkinEntry entry, String mojangName) throws IOException {
        String encodedName = URLEncoder.encode(mojangName, "UTF-8");
        JsonObject user = Web.getJson(UUID_URL + encodedName);
        if (user == null || !user.has("id")) {
            throw new IOException("unknown account '" + mojangName + "'");
        }
        JsonObject profile = Web.getJson(PROFILE_URL + user.get("id").getAsString());
        if (profile == null || !profile.has("properties")) {
            throw new IOException("no profile for '" + mojangName + "'");
        }
        JsonObject textures = null;
        for (JsonElement element : profile.getAsJsonArray("properties")) {
            JsonObject property = element.getAsJsonObject();
            if ("textures".equals(property.get("name").getAsString())) {
                byte[] decoded = Base64.getDecoder().decode(property.get("value").getAsString());
                JsonObject payload = new com.google.gson.JsonParser().parse(new String(decoded, StandardCharsets.UTF_8))
                    .getAsJsonObject();
                textures = payload.getAsJsonObject("textures");
                break;
            }
        }
        if (textures == null || !textures.has("SKIN")) {
            throw new IOException("'" + mojangName + "' has no skin");
        }
        JsonObject skin = textures.getAsJsonObject("SKIN");
        boolean slim = entry.isSlim() || isSlimModel(skin);
        byte[] png = Web.download(skin.get("url").getAsString());
        if (png == null) {
            throw new IOException("could not download skin for '" + mojangName + "'");
        }
        return build(playerName, png, slim);
    }

    private static boolean isSlimModel(JsonObject skin) {
        if (!skin.has("metadata")) {
            return false;
        }
        JsonObject metadata = skin.getAsJsonObject("metadata");
        return metadata.has("model") && "slim".equals(metadata.get("model").getAsString().toLowerCase(Locale.ROOT));
    }

    private static Skin build(String playerName, byte[] png, boolean slim) throws IOException {
        if (png.length > MAX_PNG_BYTES) {
            throw new IOException("skin is " + png.length + " bytes (max " + MAX_PNG_BYTES + ")");
        }
        return new Skin(playerName, Web.sha1Hex(png), slim, png);
    }
}
