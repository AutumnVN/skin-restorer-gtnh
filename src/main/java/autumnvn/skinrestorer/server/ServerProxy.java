package autumnvn.skinrestorer.server;

import autumnvn.skinrestorer.Proxy;
import autumnvn.skinrestorer.network.SkinNetwork;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ServerProxy extends Proxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        SkinNetwork.registerClientBound(new HandlerSkinInfoServer());
    }
}
