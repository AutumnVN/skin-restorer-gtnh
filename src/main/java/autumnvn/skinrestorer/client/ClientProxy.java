package autumnvn.skinrestorer.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import autumnvn.skinrestorer.Proxy;
import autumnvn.skinrestorer.network.SkinNetwork;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraftforge.common.MinecraftForge;

public class ClientProxy extends Proxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        SkinNetwork.registerClientBound(new HandlerSkinInfo());
        FMLCommonHandler.instance()
            .bus()
            .register(ClientEvents.INSTANCE);
        MinecraftForge.EVENT_BUS.register(ClientEvents.INSTANCE);
    }

    public static class ClientEvents {

        public static final ClientEvents INSTANCE = new ClientEvents();

        private int ticks;

        @SubscribeEvent
        public void onEntityJoin(EntityJoinWorldEvent event) {
            if (!event.world.isRemote || !(event.entity instanceof EntityPlayer)) {
                return;
            }
            ClientSkins.reapply((EntityPlayer) event.entity);
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            if (++ticks % 40 == 0) {
                ClientSkins.reapplyAll();
            }
        }
    }
}
