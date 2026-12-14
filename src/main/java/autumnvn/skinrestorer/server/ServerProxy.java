package autumnvn.skinrestorer.server;

import autumnvn.skinrestorer.Proxy;
import autumnvn.skinrestorer.network.SkinNetwork;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.common.MinecraftForge;

public class ServerProxy extends Proxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        SkinNetwork.registerClientBound(new HandlerSkinInfoServer());
        FMLCommonHandler.instance()
            .bus()
            .register(ServerSkins.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ServerSkins.INSTANCE);
    }

    @Override
    public void init(FMLInitializationEvent event) {
    }

    @Override
    public void serverStarting(FMLServerStartingEvent event) {
        ServerSkins.INSTANCE.onServerStarted();
    }

    @Override
    public void serverStopping(FMLServerStoppingEvent event) {
        ServerSkins.INSTANCE.onServerStopping();
    }
}
