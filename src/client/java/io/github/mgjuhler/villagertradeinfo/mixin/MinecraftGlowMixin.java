package io.github.mgjuhler.villagertradeinfo.mixin;

import io.github.mgjuhler.villagertradeinfo.guide.Guide;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the villager being guided to an outline for this player only. The
 * game decides outlines from a flag the server sets; there is no client-side
 * way to add one without stepping into this method.
 */
@Mixin(Minecraft.class)
abstract class MinecraftGlowMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void villagertradeinfo$outlineTarget(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (Guide.shouldGlow(entity)) {
			cir.setReturnValue(true);
		}
	}
}
