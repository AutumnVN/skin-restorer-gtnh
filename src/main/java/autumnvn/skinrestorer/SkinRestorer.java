package autumnvn.skinrestorer;

import java.io.File;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import autumnvn.skinrestorer.command.CommandSkin;
import autumnvn.skinrestorer.network.SkinNetwork;
import autumnvn.skinrestorer.server.ServerSkins;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.event.FMLServerStoppingEvent;
import net.minecraftforge.common.MinecraftForge;

@Mod(
    modid = SkinRestorer.MODID,
    name = SkinRestorer.NAME,
    version = Tags.VERSION,
    acceptableRemoteVersions = "*",
    acceptedMinecraftVersions = "[1.7.10]")
public class SkinRestorer {

    public static final String MODID = "skinrestorergtnh";
    public static final String NAME = "SkinRestorer GTNH";
    public static final Logger LOG = LogManager.getLogger(MODID);

    public static File dir;

    @Mod.Instance(MODID)
    public static SkinRestorer instance;

    @SidedProxy(
        clientSide = "autumnvn.skinrestorer.client.ClientProxy",
        serverSide = "autumnvn.skinrestorer.server.ServerProxy")
    public static Proxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        dir = new File(event.getModConfigurationDirectory(), MODID);
        dir.mkdirs();
        SkinNetwork.init();
        FMLCommonHandler.instance()
            .bus()
            .register(ServerSkins.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ServerSkins.INSTANCE);
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ServerSkins.INSTANCE.onServerStarted();
        event.registerServerCommand(new CommandSkin());
    }

    @Mod.EventHandler
    public void serverStopping(FMLServerStoppingEvent event) {
        ServerSkins.INSTANCE.onServerStopping();
    }

    public static File skinsFile() {
        return new File(dir, "skins.json");
    }

    public static File cacheDir() {
        return new File(dir, "cache");
    }
}
