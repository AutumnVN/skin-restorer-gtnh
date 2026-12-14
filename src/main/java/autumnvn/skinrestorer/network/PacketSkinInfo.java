package autumnvn.skinrestorer.network;

import java.util.ArrayList;
import java.util.List;

import autumnvn.skinrestorer.skin.Skin;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import io.netty.buffer.ByteBuf;

public class PacketSkinInfo implements IMessage {

    public static final int MAX_PAYLOAD = 24000;

    public final List<Entry> entries = new ArrayList<>();

    public PacketSkinInfo() {
    }

    public static List<PacketSkinInfo> of(List<Skin> skins) {
        List<PacketSkinInfo> packets = new ArrayList<>();
        PacketSkinInfo current = new PacketSkinInfo();
        int size = 0;
        for (Skin skin : skins) {
            if (!current.entries.isEmpty() && size + skin.png.length > MAX_PAYLOAD) {
                packets.add(current);
                current = new PacketSkinInfo();
                size = 0;
            }
            current.entries.add(new Entry(skin.name, skin.hash, skin.slim, skin.png));
            size += skin.png.length + 64;
        }
        if (!current.entries.isEmpty()) {
            packets.add(current);
        }
        return packets;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entries.clear();
        int count = buf.readInt();
        if (count < 0 || count > buf.readableBytes()) {
            throw new IllegalArgumentException("invalid skin entry count " + count);
        }
        for (int i = 0; i < count; i++) {
            String name = ByteBufUtils.readUTF8String(buf);
            String hash = ByteBufUtils.readUTF8String(buf);
            boolean slim = buf.readBoolean();
            int length = buf.readInt();
            if (length < 0 || length > buf.readableBytes()) {
                throw new IllegalArgumentException("invalid skin length " + length);
            }
            byte[] png = new byte[length];
            buf.readBytes(png);
            entries.add(new Entry(name, hash, slim, png));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entries.size());
        for (Entry entry : entries) {
            ByteBufUtils.writeUTF8String(buf, entry.name);
            ByteBufUtils.writeUTF8String(buf, entry.hash);
            buf.writeBoolean(entry.slim);
            buf.writeInt(entry.png.length);
            buf.writeBytes(entry.png);
        }
    }

    public static class Entry {

        public final String name;
        public final String hash;
        public final boolean slim;
        public final byte[] png;

        public Entry(String name, String hash, boolean slim, byte[] png) {
            this.name = name;
            this.hash = hash;
            this.slim = slim;
            this.png = png;
        }

        public Skin toSkin() {
            return new Skin(name, hash, slim, png);
        }
    }
}
