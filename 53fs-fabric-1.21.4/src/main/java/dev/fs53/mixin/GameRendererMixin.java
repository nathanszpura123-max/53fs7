package dev.fs53.mixin;
import dev.fs53.Config;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(GameRenderer.class)
public class GameRendererMixin {
  @Inject(method="findCrosshairTarget", at=@At("RETURN"), cancellable=true)
  private void fs53$through(Entity cam, double blockRange, double entityRange, float delta, CallbackInfoReturnable<HitResult> ci) {
    MinecraftClient mc = MinecraftClient.getInstance();
    if (mc.player == null) return;
    if (Config.PAINTING.on && mc.player.getMainHandStack().isOf(Items.PAINTING)) {
      HitResult o = ci.getReturnValue();
      boolean pl = o instanceof EntityHitResult eh && eh.getEntity() instanceof PlayerEntity;
      boolean web = o instanceof BlockHitResult bh && bh.getType() != HitResult.Type.MISS && mc.world.getBlockState(bh.getBlockPos()).isOf(Blocks.COBWEB);
      if (pl || web) { BlockHitResult r = skipWeb(mc, cam, blockRange, delta); if (r.getType() != HitResult.Type.MISS) ci.setReturnValue(r); return; }
    }
    if (!(ci.getReturnValue() instanceof EntityHitResult e) || !(e.getEntity() instanceof PlayerEntity)) return;
    if (!(cam.raycast(blockRange, delta, false) instanceof BlockHitResult b) || b.getType() == HitResult.Type.MISS) return;
    BlockState s = mc.world.getBlockState(b.getBlockPos());
    if (match(mc, s, Config.COBWEB, Blocks.COBWEB) || match(mc, s, Config.OBSIDIAN, Blocks.OBSIDIAN)) ci.setReturnValue(b);
  }
  /** Raycast na bloki, który przelatuje przez pajęczyny. */
  private static BlockHitResult skipWeb(MinecraftClient mc, Entity cam, double range, float delta) {
    Vec3d start = cam.getCameraPosVec(delta), d = cam.getRotationVec(delta);
    double left = range;
    for (int i = 0; i < 16 && left > 0; i++) {
      BlockHitResult h = mc.world.raycast(new RaycastContext(start, start.add(d.multiply(left)), RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, cam));
      if (h.getType() == HitResult.Type.MISS || !mc.world.getBlockState(h.getBlockPos()).isOf(Blocks.COBWEB)) return h;
      BlockPos bp = h.getBlockPos(); Vec3d p = h.getPos(); double t = Double.MAX_VALUE;
      if (d.x != 0) t = Math.min(t, ((d.x > 0 ? bp.getX() + 1 : bp.getX()) - p.x) / d.x);
      if (d.y != 0) t = Math.min(t, ((d.y > 0 ? bp.getY() + 1 : bp.getY()) - p.y) / d.y);
      if (d.z != 0) t = Math.min(t, ((d.z > 0 ? bp.getZ() + 1 : bp.getZ()) - p.z) / d.z);
      Vec3d next = p.add(d.multiply(t + 0.001));
      left -= next.distanceTo(start); start = next;
    }
    return BlockHitResult.createMissed(start, Direction.getFacing(d.x, d.y, d.z), BlockPos.ofFloored(start));
  }
  private static boolean match(MinecraftClient mc, BlockState s, Config.Module m, Block block) {
    if (!m.on) return false;
    var h = mc.player.getMainHandStack();
    if (m.opt && (h.isOf(Items.STICK) || h.isIn(ItemTags.SWORDS))) return false;
    return (s.isOf(block) || mc.player.getMainHandStack().isOf(block.asItem()) || mc.player.getOffHandStack().isOf(block.asItem()));
  }
}
