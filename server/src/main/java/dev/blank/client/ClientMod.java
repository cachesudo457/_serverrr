package dev.blank.client;

import com.mojang.blaze3d.platform.NativeImage;
import dev.blank.Blank;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

@EventBusSubscriber(modid = Blank.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientMod {
    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        dev.blank.State.load();
        event.enqueueWork(ClientMod::icon);
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Blank.TENANT.get(), TenantRenderer::new);
    }

    /** Swaps the game window icon for an empty yellow hallway. macOS has no window icons. */
    private static void icon() {
        if (Minecraft.ON_OSX) return;
        try (InputStream in = ClientMod.class.getResourceAsStream("/icon.png")) {
            if (in == null) return;
            try (NativeImage image = NativeImage.read(in); MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer pixels = MemoryUtil.memAlloc(image.getWidth() * image.getHeight() * 4);
                pixels.asIntBuffer().put(image.getPixelsRGBA());
                GLFWImage.Buffer icons = GLFWImage.malloc(1, stack);
                icons.position(0).width(image.getWidth()).height(image.getHeight()).pixels(pixels);
                GLFW.glfwSetWindowIcon(Minecraft.getInstance().getWindow().getWindow(), icons.position(0));
                MemoryUtil.memFree(pixels);
            }
        } catch (IOException ignored) {
        }
    }
}
