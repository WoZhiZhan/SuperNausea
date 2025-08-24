package com.wzz.supernausea;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.joml.Matrix4f;

import java.util.Objects;

@Mod(Supernausea.MODID)
public class Supernausea {
    public static final String MODID = "supernausea";
    private int nauseaAmplifier = 0;
    private int nauseaDuration = 0;

    @SuppressWarnings({"removal"})
    public Supernausea() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        if (FMLEnvironment.dist.isClient()) {
            MinecraftForge.EVENT_BUS.register(this);
            modEventBus.addListener(Supernausea::onRegisterShaders);
        }
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.player.hasEffect(MobEffects.CONFUSION)) {
            MobEffectInstance effect = event.player.getEffect(MobEffects.CONFUSION);
            if (effect != null) {
                nauseaAmplifier = effect.getAmplifier() + 1;
                if (effect.isInfiniteDuration())
                    nauseaDuration = 1999985;
                else nauseaDuration = effect.getDuration();
            }
        } else {
            nauseaAmplifier = 0;
            nauseaDuration = 0;
        }
    }

    public static void onRegisterShaders(RegisterShadersEvent event) {
        SCREEN_DISTORTION_SHADER = MyShaderInstance.create(event.getResourceProvider(),
                ResourceLocation.tryBuild(MODID, "screen_distortion"), DefaultVertexFormat.POSITION_TEX);
        event.registerShader(SCREEN_DISTORTION_SHADER, Supernausea::screenDistortionShader);
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public void onRenderScreen(RenderGuiEvent.Post event) {
        if (nauseaAmplifier > 0 && nauseaDuration > 0) {
            float intensity = Math.min((nauseaAmplifier + 1) * 0.6f, 20.0f);
            float time = nauseaDuration;
            renderScreenDistortion(event.getGuiGraphics(), intensity, time);
        }
    }

    public static void screenDistortionShader(ShaderInstance shader) {
        SCREEN_DISTORTION_SHADER = (MyShaderInstance) shader;
        screenDistortionTime = Objects.requireNonNull(SCREEN_DISTORTION_SHADER.getUniform("time"));
        screenDistortionIntensity = Objects.requireNonNull(SCREEN_DISTORTION_SHADER.getUniform("intensity"));
    }

    public static void renderScreenDistortion(GuiGraphics guiGraphics, float intensity, float time) {
        Minecraft mc = Minecraft.getInstance();
        int guiWidth = mc.getWindow().getGuiScaledWidth();
        int guiHeight = mc.getWindow().getGuiScaledHeight();
        PoseStack poseStack = guiGraphics.pose();
        poseStack.pushPose();
        try {
            screenDistortionTime.set(time * 0.05f);
            screenDistortionIntensity.set(Math.max(0.1f, intensity));
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderTexture(0, mc.getMainRenderTarget().getColorTextureId());
            RenderSystem.setShader(() -> SCREEN_DISTORTION_SHADER);
            Matrix4f matrix = poseStack.last().pose();
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            builder.vertex(matrix, 0, 0, 0).uv(0, 1).endVertex();           // 左上
            builder.vertex(matrix, 0, guiHeight, 0).uv(0, 0).endVertex();   // 左下
            builder.vertex(matrix, guiWidth, guiHeight, 0).uv(1, 0).endVertex(); // 右下
            builder.vertex(matrix, guiWidth, 0, 0).uv(1, 1).endVertex();    // 右上
            BufferUploader.drawWithShader(builder.end());
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
            poseStack.popPose();
        } catch (Exception e) {
            poseStack.popPose();
        }
    }

    public static MyShaderInstance SCREEN_DISTORTION_SHADER;
    public static Uniform screenDistortionTime;
    public static Uniform screenDistortionIntensity;
}