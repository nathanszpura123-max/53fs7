package dev.fs53;
import net.minecraft.block.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
/** Postaw blok na ścianie -> mod wyciąga najlepsze narzędzie, kopie ten blok i wraca do bloków. */
public class AutoMine {
  private static BlockPos pre, target; private static Direction face; private static Block block;
  private static int prevSlot, tool, ticks; private static boolean mining;

  /** Początek ticka: zapamiętujemy, gdzie zaraz powstanie blok. */
  public static void start(MinecraftClient mc) {
    pre = null;
    if (!Config.AUTOMINE.on || mining || mc.player == null || mc.world == null || mc.currentScreen != null) return;
    if (!(mc.player.getMainHandStack().getItem() instanceof BlockItem bi) || !mc.options.useKey.isPressed()) return;
    if (!Config.MINE_BLOCKS.contains(Registries.BLOCK.getId(bi.getBlock()).toString())) return;
    if (!(mc.crosshairTarget instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return;
    pre = h.getBlockPos().offset(h.getSide()); face = h.getSide(); block = bi.getBlock();
    prevSlot = mc.player.getInventory().selectedSlot;
    if (mc.world.getBlockState(pre).isOf(block)) pre = null;
  }

  /** Koniec ticka: jeśli blok stanął, zaczynamy kopać; w trakcie trzymamy narzędzie aż blok zniknie. */
  public static void end(MinecraftClient mc) {
    if (mc.player == null || mc.world == null) { mining = false; return; }
    if (!mining) {
      if (pre == null || !mc.world.getBlockState(pre).isOf(block)) return;
      tool = bestTool(mc, mc.world.getBlockState(pre));
      if (tool < 0) { pre = null; return; }
      target = pre; pre = null; mining = true; ticks = 0;
    }
    ticks++;
    boolean gone = !mc.world.getBlockState(target).isOf(block);
    boolean far = mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(target)) > 36;
    if (gone || far || ticks > 400 || !Config.AUTOMINE.on || mc.currentScreen != null) {
      if (!gone) mc.interactionManager.cancelBlockBreaking();
      finish(mc); return;
    }
    mc.player.getInventory().selectedSlot = tool;
    mc.interactionManager.updateBlockBreakingProgress(target, face);
    mc.player.swingHand(Hand.MAIN_HAND);
  }

  private static void finish(MinecraftClient mc) {
    mining = false;
    if (!Config.AUTOMINE.opt) return;
    var inv = mc.player.getInventory();
    if (inv.getStack(prevSlot).getItem() instanceof BlockItem) { inv.selectedSlot = prevSlot; return; }
    for (int i = 0; i < 9; i++) if (inv.getStack(i).getItem() instanceof BlockItem) { inv.selectedSlot = i; return; }
  }

  private static int bestTool(MinecraftClient mc, BlockState s) {
    int best = -1; float speed = 1.0f;
    for (int i = 0; i < 9; i++) {
      float f = mc.player.getInventory().getStack(i).getMiningSpeedMultiplier(s);
      if (f > speed) { speed = f; best = i; }
    }
    return best;
  }
}
