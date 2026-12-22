package cn.fancraft.fantpa.mixin;

import cn.fancraft.fantpa.fly.FlyManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin to persist /fly state through gamemode changes.
 * When a player's gamemode changes (e.g. /gamemode survival), this re-applies
 * flight abilities if the player has /fly toggled on.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {

    /**
     * Re-apply flight after gamemode change.
     */
    @Inject(method = "setGameMode", at = @At("TAIL"))
    private void onSetGameMode(GameType mode, CallbackInfoReturnable<Boolean> cir) {
        FlyManager.getInstance().onPlayerStateChange((ServerPlayer) (Object) this);
    }
}
