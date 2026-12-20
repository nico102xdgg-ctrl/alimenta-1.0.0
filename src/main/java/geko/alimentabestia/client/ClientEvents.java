package geko.alimentabestia.client;

import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.ModBlocks;
import geko.alimentabestia.ModEntities;
import geko.alimentabestia.client.hud.BossBarRenderer;
import geko.alimentabestia.client.hud.CelebrationEffect;
import geko.alimentabestia.client.hud.KeyHudRenderer;
import geko.alimentabestia.client.render.CanasBoxBlockRenderer;
import geko.alimentabestia.client.render.CeboRenderer;
import geko.alimentabestia.client.render.CorpseRenderer;
import geko.alimentabestia.client.render.FocaRenderer;
import geko.alimentabestia.client.render.SillaBlockRenderer;
import geko.alimentabestia.entity.AsientoEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class ClientEvents {
    private ClientEvents() {
    }

    /** Eventos del bus del MOD (registro de renderers y HUD). */
    @Mod.EventBusSubscriber(modid = AlimentaBestia.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.CEBO.get(), CeboRenderer::new);
            event.registerEntityRenderer(ModEntities.FOCA.get(), FocaRenderer::new);
            event.registerEntityRenderer(ModEntities.ASIENTO.get(), NoopRenderer::new);
            event.registerEntityRenderer(ModEntities.CORPSE.get(), CorpseRenderer::new);
            event.registerBlockEntityRenderer(ModBlocks.SILLA_BLOCK_ENTITY.get(), SillaBlockRenderer::new);
            event.registerBlockEntityRenderer(ModBlocks.BOX_BLOCK_ENTITY.get(), CanasBoxBlockRenderer::new);
        }

        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("alimenta_hud", (gui, graphics, partialTick, width, height) -> {
                CelebrationEffect.render(graphics);
                KeyHudRenderer.render(graphics);
            });
        }
    }

    /** Eventos del bus de FORGE (juego en marcha). */
    @Mod.EventBusSubscriber(modid = AlimentaBestia.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        private ForgeBus() {
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            ClientMinigameState.tick();
            KeyInputHandler.tick(Minecraft.getInstance());
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientMinigameState.reset();
            CelebrationEffect.reset();
        }

        /** Congela WASD / salto / agacharse mientras dura la partida. */
        @SubscribeEvent
        public static void onMovementInput(MovementInputUpdateEvent event) {
            if (!ClientMinigameState.isMovementLocked()) {
                return;
            }
            var input = event.getInput();
            input.forwardImpulse = 0.0f;
            input.leftImpulse = 0.0f;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }

        /** Barras de hambre / pescado propias (sustituyen a las barras de jefe vanilla de ese tipo). */
        @SubscribeEvent
        public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
            BossBarRenderer.handle(event);
        }

        /** Oculta el cartel "Pulsa Mayus para bajar" mientras estas sentado en la silla. */
        @SubscribeEvent
        public static void onOverlayPre(RenderGuiOverlayEvent.Pre event) {
            if (event.getOverlay() != VanillaGuiOverlay.OVERLAY_MESSAGE.type()) {
                return;
            }
            var player = Minecraft.getInstance().player;
            if (player != null && player.getVehicle() instanceof AsientoEntity) {
                event.setCanceled(true);
            }
        }
    }
}
