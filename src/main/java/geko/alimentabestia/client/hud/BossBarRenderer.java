package geko.alimentabestia.client.hud;

import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.game.PlayerSession;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;

/** Dibuja las barras de hambre (perro) y de pescado con las texturas del mod. */
public final class BossBarRenderer {
    private static final int BAR_WIDTH = 228;
    private static final int BAR_HEIGHT = 43;
    private static final int PERRO_WIDTH = 34;
    private static final int PERRO_HEIGHT = 44;
    private static final int PERRO_OVERLAP = 43;
    private static final int PERRO_X_OFFSET = 18;
    private static final int BAR_BOTTOM_OFFSET = 100;

    private static final int COMIDA_BAR_WIDTH = 228;
    private static final int COMIDA_BAR_HEIGHT = 15;
    private static final int PEZ_WIDTH = 40;
    private static final int PEZ_HEIGHT = 24;
    private static final int PEZ_OVERLAP = 18;
    private static final int PEZ_X_OFFSET = -25;
    private static final int COMIDA_BAR_GAP = 12;

    // tamano real de cada PNG (los sprites se estiran al tamano de dibujo)
    private static final ResourceLocation HAMBRE_BG = tex("focahambre_background");
    private static final ResourceLocation HAMBRE_FG = tex("focahambre_1");
    private static final ResourceLocation HAMBRE_PERRO = tex("focahambre_perro");
    private static final ResourceLocation COMIDA_BG = tex("focacomida_background");
    private static final ResourceLocation COMIDA_FG = tex("focacomida_1");
    private static final ResourceLocation COMIDA_PEZ = tex("focacomida_pez");

    private BossBarRenderer() {
    }

    private static ResourceLocation tex(String name) {
        return AlimentaBestia.id("textures/gui/sprites/boss_bar/" + name + ".png");
    }

    private static boolean isHunger(LerpingBossEvent event) {
        return event.getColor() == PlayerSession.HUNGER_COLOR && event.getOverlay() == PlayerSession.HUNGER_OVERLAY;
    }

    private static boolean isFood(LerpingBossEvent event) {
        return event.getColor() == PlayerSession.FISH_COLOR && event.getOverlay() == PlayerSession.FISH_OVERLAY;
    }

    public static void handle(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent boss = event.getBossEvent();
        boolean hunger = isHunger(boss);
        boolean food = isFood(boss);
        if (!hunger && !food) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(0);
        GuiGraphics graphics = event.getGuiGraphics();
        if (hunger) {
            renderHungerBar(graphics, boss);
        } else {
            renderFoodBar(graphics, boss);
        }
    }

    private static void renderHungerBar(GuiGraphics graphics, LerpingBossEvent event) {
        int barX = graphics.guiWidth() / 2 - BAR_WIDTH / 2;
        int barY = graphics.guiHeight() - BAR_BOTTOM_OFFSET;
        graphics.blit(HAMBRE_BG, barX, barY, BAR_WIDTH, BAR_HEIGHT, 0, 0, 228, 43, 228, 43);
        int progressWidth = Math.round(BAR_WIDTH * Mth.clamp(event.getProgress(), 0.0f, 1.0f));
        if (progressWidth > 0) {
            graphics.enableScissor(barX, barY, barX + progressWidth, barY + BAR_HEIGHT);
            graphics.blit(HAMBRE_FG, barX, barY, BAR_WIDTH, BAR_HEIGHT, 0, 0, 228, 43, 228, 43);
            graphics.disableScissor();
        }
        graphics.blit(HAMBRE_PERRO, barX + progressWidth - PERRO_WIDTH + PERRO_X_OFFSET, barY - PERRO_HEIGHT + PERRO_OVERLAP,
                PERRO_WIDTH, PERRO_HEIGHT, 0, 0, 34, 44, 34, 44);
    }

    private static void renderFoodBar(GuiGraphics graphics, LerpingBossEvent event) {
        int barX = graphics.guiWidth() / 2 - BAR_WIDTH / 2;
        int barY = graphics.guiHeight() - BAR_BOTTOM_OFFSET + BAR_HEIGHT + COMIDA_BAR_GAP;
        graphics.blit(COMIDA_BG, barX, barY, COMIDA_BAR_WIDTH, COMIDA_BAR_HEIGHT, 0, 0, 139, 9, 139, 9);
        int progressWidth = Math.round(COMIDA_BAR_WIDTH * Mth.clamp(event.getProgress(), 0.0f, 1.0f));
        if (progressWidth > 0) {
            graphics.enableScissor(barX, barY, barX + progressWidth, barY + COMIDA_BAR_HEIGHT);
            graphics.blit(COMIDA_FG, barX, barY, COMIDA_BAR_WIDTH, COMIDA_BAR_HEIGHT, 0, 0, 139, 9, 139, 9);
            graphics.disableScissor();
        }
        graphics.blit(COMIDA_PEZ, barX + COMIDA_BAR_WIDTH + PEZ_X_OFFSET, barY - PEZ_HEIGHT + PEZ_OVERLAP,
                PEZ_WIDTH, PEZ_HEIGHT, 0, 0, 23, 14, 23, 14);
    }
}
