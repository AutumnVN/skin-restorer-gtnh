package autumnvn.skinrestorer.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;

import autumnvn.skinrestorer.SkinRestorer;
import autumnvn.skinrestorer.skin.Skin;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class SkinNetwork {

    private static SimpleNetworkWrapper channel;

    private SkinNetwork() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(SkinRestorer.MODID);
    }

    public static SimpleNetworkWrapper channel() {
        return channel;
    }

    public static void registerClientBound(IMessageHandler<PacketSkinInfo, IMessage> handler) {
        channel.registerMessage(handler, PacketSkinInfo.class, 0, Side.CLIENT);
    }

    public static void sendTo(EntityPlayerMP player, List<Skin> skins) {
        for (PacketSkinInfo packet : PacketSkinInfo.of(skins)) {
            channel.sendTo(packet, player);
        }
    }

    public static void sendToAll(List<Skin> skins) {
        for (PacketSkinInfo packet : PacketSkinInfo.of(skins)) {
            channel.sendToAll(packet);
        }
    }

    public static void sendToAll(Skin skin) {
        List<Skin> skins = new ArrayList<>();
        skins.add(skin);
        sendToAll(skins);
    }

    public static void sendRemoval(String playerName) {
        sendToAll(new Skin(playerName, "", false, new byte[0]));
    }
}
