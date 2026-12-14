package autumnvn.skinrestorer.mixins;

import java.io.File;
import java.util.Map;

import net.minecraft.client.resources.SkinManager;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import autumnvn.skinrestorer.client.ClientSkins;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;

@Mixin(SkinManager.class)
public abstract class MixinSkinManager {

    @Shadow
    @Final
    private File field_152796_d;

    @Inject(method = "func_152790_a", at = @At("HEAD"), cancellable = true)
    private void skinrestorer$provideProfileSkin(GameProfile profile, SkinManager.SkinAvailableCallback callback,
        boolean requireSecure, CallbackInfo ci) {
        if (ClientSkins.provide((SkinManager) (Object) this, profile, callback, field_152796_d)) {
            ci.cancel();
        }
    }

    @Inject(method = "func_152788_a", at = @At("HEAD"), cancellable = true)
    private void skinrestorer$provideCachedSkin(GameProfile profile,
        CallbackInfoReturnable<Map<MinecraftProfileTexture.Type, MinecraftProfileTexture>> cir) {
        Map<MinecraftProfileTexture.Type, MinecraftProfileTexture> map = ClientSkins
            .cachedTextures(profile, field_152796_d);
        if (map != null) {
            cir.setReturnValue(map);
        }
    }
}
