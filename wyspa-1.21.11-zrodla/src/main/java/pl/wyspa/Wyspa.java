package pl.wyspa;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Wyspa implements ClientModInitializer {
    public static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        Theme.load();
        Hud.load();
        Hud.registerHits();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("wyspa", "main"));
        openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.wyspa.open",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (openKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new PanelScreen());
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("wyspa", "island"), Island::render);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("wyspa", "hud"), Hud::render);
        Spotify.start();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Spotify.stop());
    }
}
