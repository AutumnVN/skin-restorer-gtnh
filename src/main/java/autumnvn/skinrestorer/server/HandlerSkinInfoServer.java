package autumnvn.skinrestorer.server;

import autumnvn.skinrestorer.network.PacketSkinInfo;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

public class HandlerSkinInfoServer implements IMessageHandler<PacketSkinInfo, IMessage> {

    @Override
    public IMessage onMessage(PacketSkinInfo message, MessageContext ctx) {
        return null;
    }
}
