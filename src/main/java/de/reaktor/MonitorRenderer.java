package de.reaktor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

// Schreibt die Werte direkt auf die Vorderseite des Blocks
public class MonitorRenderer implements BlockEntityRenderer<MonitorEntity> {
    private final Font font;

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    private record Line(Component text, int color) {}

    @Override
    public boolean shouldRenderOffScreen(MonitorEntity be) { return true; }

    @Override
    public void render(MonitorEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.main) return;
        String[] keys = { "reaktor.gui.off", "reaktor.gui.active", "reaktor.gui.waiting", "reaktor.gui.noreactor", "reaktor.gui.paused" };
        int[] colors = { 0xB0BAC6, 0x46E678, 0xE8C040, 0xFF6055, 0xE8C040 };
        int percent = be.capacity <= 0 ? 0 : (int) (100L * be.stored / be.capacity);
        List<Line> lines = List.of(
                new Line(Component.translatable(keys[be.state]), colors[be.state]),
                new Line(Component.translatable("reaktor.screen.made"), 0x8894A4),
                new Line(Component.literal(compact(be.made) + " FE/t"), 0x46E678),
                new Line(Component.translatable("reaktor.screen.sent"), 0x8894A4),
                new Line(Component.literal(compact(be.sent) + " FE/t"), 0xFFB040),
                new Line(Component.translatable("reaktor.gui.heat", be.heat), be.heat > 50 ? 0xFF6055 : 0xE8EEF4),
                new Line(be.cooling > 0 ? Component.translatable("reaktor.gui.cooling", be.cooling)
                        : Component.translatable("reaktor.screen.uncooled"), 0x9AD8FF),
                new Line(Component.translatable("reaktor.screen.stored"), 0x8894A4),
                new Line(Component.literal(compact(be.stored) + " (" + percent + "%)"), 0x9AD8FF));

        // breite Bildschirme nutzen zwei Spalten, damit die Schrift groesser wird
        float one = Math.min(be.width * 100f / 92, be.height * 100f / 96);
        float two = Math.min(be.width * 100f / 184, be.height * 100f / 56);
        boolean columns = two > one;
        float scale = 0.01f * (columns ? two : one);

        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(MonitorBlock.FACING).toYRot()));
        pose.translate((be.width - 1) / 2.0, -(be.height - 1) / 2.0, 0.503);
        pose.scale(scale, -scale, scale);
        for (int i = 0; i < lines.size(); i++) {
            int x = columns ? (i < 5 ? -45 : 45) : 0;
            int y = columns ? (i < 5 ? -25 + i * 10 : -20 + (i - 5) * 10) : -45 + i * 10;
            line(lines.get(i), x, y, pose, buffers);
        }
        pose.popPose();
    }

    private void line(Line line, int x, int y, PoseStack pose, MultiBufferSource buffers) {
        float width = font.width(line.text());
        pose.pushPose();
        pose.translate(x, 0, 0);
        if (width > 84) pose.scale(84 / width, 1, 1);   // lange Texte stauchen
        font.drawInBatch(line.text(), -width / 2, y, line.color(), false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    private static String compact(int v) {
        if (v >= 1_000_000_000) return String.format(Locale.ROOT, "%.2f G", v / 1e9);
        if (v >= 1_000_000) return String.format(Locale.ROOT, "%.1f M", v / 1e6);
        if (v >= 10_000) return String.format(Locale.ROOT, "%.1f k", v / 1e3);
        return String.valueOf(v);
    }
}
