package de.reaktor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import java.util.Locale;

// Schreibt die Werte direkt auf die Vorderseite des Blocks
public class MonitorRenderer implements BlockEntityRenderer<MonitorEntity> {
    private final Font font;

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    public void render(MonitorEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(MonitorBlock.FACING).toYRot()));
        pose.translate(0, 0, 0.503);
        pose.scale(0.01f, -0.01f, 0.01f);

        String[] keys = { "reaktor.gui.off", "reaktor.gui.active", "reaktor.gui.waiting", "reaktor.gui.noreactor" };
        int[] colors = { 0xB0BAC6, 0x46E678, 0xE8C040, 0xFF6055 };
        line(Component.translatable(keys[be.state]), -38, colors[be.state], pose, buffers);
        line(Component.translatable("reaktor.screen.made"), -26, 0x8894A4, pose, buffers);
        line(Component.literal(compact(be.made) + " FE/t"), -16, 0x46E678, pose, buffers);
        line(Component.translatable("reaktor.screen.sent"), -3, 0x8894A4, pose, buffers);
        line(Component.literal(compact(be.sent) + " FE/t"), 7, 0xFFB040, pose, buffers);
        line(Component.translatable("reaktor.screen.stored"), 20, 0x8894A4, pose, buffers);
        int percent = be.capacity <= 0 ? 0 : (int) (100L * be.stored / be.capacity);
        line(Component.literal(compact(be.stored) + " (" + percent + "%)"), 30, 0x9AD8FF, pose, buffers);
        pose.popPose();
    }

    private void line(Component text, int y, int color, PoseStack pose, MultiBufferSource buffers) {
        float width = font.width(text);
        pose.pushPose();
        if (width > 84) pose.scale(84 / width, 1, 1);   // lange Texte stauchen
        font.drawInBatch(text, -width / 2, y, color, false, pose.last().pose(), buffers,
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
