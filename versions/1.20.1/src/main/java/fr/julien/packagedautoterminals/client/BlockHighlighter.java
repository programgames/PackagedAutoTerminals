package fr.julien.packagedautoterminals.client;

import java.util.List;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.config.PatConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Reference.MOD_ID,value=Dist.CLIENT)
public final class BlockHighlighter {
    private static List<BlockPos> targets = List.of();
    private static long expires;
    private static ClientLevel world;

    static void highlight(ClientLevel level,List<BlockPos> positions) {
        world = level;
        targets = List.copyOf(positions);
        expires = Util.getMillis() + 1000L * PatConfig.HIGHLIGHT_SECONDS.get();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (targets.isEmpty() || event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (world!=Minecraft.getInstance().level || Util.getMillis()>=expires) {
            targets = List.of();
            world = null;
            return;
        }
        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP,DefaultVertexFormat.POSITION_COLOR);
        for (BlockPos pos : targets) {
            pose.pushPose();
            pose.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
            box(pose,buffer,0,0,0,1,1,1,0.22f);
            box(pose,buffer,0.32,1,0.32,0.68,65,0.68,0.32f);
            for (double a : new double[]{0,0.96}) for (double b : new double[]{0,0.96}) {
                box(pose,buffer,0,a,b,1,a+0.04,b+0.04,0.85f);
                box(pose,buffer,a,0,b,a+0.04,1,b+0.04,0.85f);
                box(pose,buffer,a,b,0,a+0.04,b+0.04,1,0.85f);
            }
            pose.popPose();
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void box(PoseStack pose,BufferBuilder buffer,double x,double y,double z,
                            double x2,double y2,double z2,float alpha) {
        LevelRenderer.addChainedFilledBoxVertices(pose,buffer,x,y,z,x2,y2,z2,0.15f,0.85f,1,alpha);
    }
}
