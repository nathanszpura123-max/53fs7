package dev.fs53.mixin;
import dev.fs53.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
  /** LPM bije gracza pod celownikiem, nawet gdy ignore cobweb/obsidian przekierowało celownik na blok. */
  @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
  private void fs53$hit(CallbackInfoReturnable<Boolean> ci) {
    MinecraftClient mc = (MinecraftClient) (Object) this;
    if (!Config.KNOCK.on || !Config.KNOCK.opt || !(Config.COBWEB.on || Config.OBSIDIAN.on)) return;
    if (mc.player == null || mc.world == null || mc.currentScreen != null || mc.interactionManager == null) return;
    if (mc.crosshairTarget instanceof EntityHitResult) return;
    Entity cam = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
    double reach = mc.player.getEntityInteractionRange();
    Vec3d s = cam.getCameraPosVec(1f), e = s.add(cam.getRotationVec(1f).multiply(reach));
    EntityHitResult r = ProjectileUtil.raycast(cam, s, e, new Box(s, e).expand(1.0), x -> x instanceof PlayerEntity && !x.isSpectator() && x.canHit(), reach * reach);
    if (r == null) return;
    if (mc.world.raycast(new RaycastContext(s, r.getPos(), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, cam)).getType() != HitResult.Type.MISS) return;
    mc.interactionManager.attackEntity(mc.player, r.getEntity());
    mc.player.swingHand(Hand.MAIN_HAND);
    ci.setReturnValue(true);
  }
}
