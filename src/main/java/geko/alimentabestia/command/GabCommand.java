package geko.alimentabestia.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import geko.alimentabestia.AlimentaBestia;
import geko.alimentabestia.CanasBox;
import geko.alimentabestia.CorpseHooks;
import geko.alimentabestia.GameConfig;
import geko.alimentabestia.ModBlocks;
import geko.alimentabestia.ModEntities;
import geko.alimentabestia.ModItems;
import geko.alimentabestia.block.SillaBlock;
import geko.alimentabestia.entity.FocaEntity;
import geko.alimentabestia.game.GameManager;
import geko.alimentabestia.game.SeatLinks;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Arbol de comandos /alimenta ... (permiso 2). */
public final class GabCommand {
    private static final int PERMISSION_LEVEL = 2;

    private GabCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        build(event.getDispatcher());
    }

    private static void build(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("alimenta")
                .requires(source -> source.hasPermission(PERMISSION_LEVEL))
                .then(Commands.literal("status").executes(GabCommand::status))
                .then(Commands.literal("start")
                        .executes(ctx -> setEnabled(ctx, true))
                        .then(Commands.literal("all").executes(ctx -> setEnabled(ctx, true))))
                .then(Commands.literal("stop").executes(ctx -> setEnabled(ctx, false)))
                .then(Commands.literal("turn").executes(GabCommand::turn))
                .then(Commands.literal("config")
                        .then(Commands.literal("create_seat").executes(GabCommand::createSeat))
                        .then(Commands.literal("spawn_seal").executes(GabCommand::spawnSeal))
                        .then(Commands.literal("link_tool").executes(GabCommand::linkTool))
                        .then(Commands.literal("keys")
                                .executes(GabCommand::showKeys)
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(5, 1000)).executes(GabCommand::setKeys)))
                        .then(Commands.literal("hunger")
                                .executes(GabCommand::showHunger)
                                .then(Commands.argument("segundos", FloatArgumentType.floatArg(5.0f, 600.0f)).executes(GabCommand::setHunger))))
                .then(Commands.literal("pickup")
                        .executes(GabCommand::showPickup)
                        .then(Commands.argument("valor", BoolArgumentType.bool()).executes(GabCommand::setPickup)))
                .then(Commands.literal("corpse")
                        .then(Commands.literal("clear").executes(GabCommand::clearCorpses))));
    }

    // ---- estado / activar / desactivar ----

    private static int status(CommandContext<CommandSourceStack> context) {
        GameManager manager = GameManager.get();
        boolean enabled = manager.isEnabled();
        int playing = manager.playing();
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia: ").withStyle(ChatFormatting.GRAY)
                .append(enabled
                        ? Component.literal("ACTIVADO").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                        : Component.literal("DESACTIVADO").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal(enabled ? "  \u00b7  " + playing + " jugando" : "").withStyle(ChatFormatting.DARK_GRAY)), false);
        return enabled ? 1 : 0;
    }

    private static int turn(CommandContext<CommandSourceStack> context) {
        GameManager manager = GameManager.get();
        boolean enabled = !manager.isEnabled();
        announce(context, enabled, manager.setEnabled(enabled));
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> context, boolean enable) {
        GameManager manager = GameManager.get();
        if (manager.isEnabled() == enable) {
            context.getSource().sendFailure(Component.literal(enable ? "El juego ya estaba activado." : "El juego ya estaba desactivado."));
            return 0;
        }
        announce(context, enable, manager.setEnabled(enable));
        return 1;
    }

    private static void announce(CommandContext<CommandSourceStack> context, boolean enabled, int started) {
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia ").withStyle(ChatFormatting.GRAY)
                .append(enabled
                        ? Component.literal("activado").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                        : Component.literal("desactivado").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
                .append(Component.literal(enabled
                        ? " \u00b7 " + started + (started == 1 ? " jugador sentado entra" : " jugadores sentados entran")
                        : " \u00b7 todos levantados y las sillas libres").withStyle(ChatFormatting.DARK_GRAY)), true);
    }

    // ---- hambre ----

    private static int showHunger(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> hungerLine("El hambre tarda "), false);
        return Math.round(GameConfig.hungerEmptySeconds());
    }

    private static int setHunger(CommandContext<CommandSourceStack> context) {
        GameConfig.setHungerEmptySeconds(FloatArgumentType.getFloat(context, "segundos"));
        context.getSource().sendSuccess(() -> hungerLine("Ahora el hambre tarda "), true);
        return Math.round(GameConfig.hungerEmptySeconds());
    }

    private static Component hungerLine(String prefix) {
        return Component.literal(prefix).withStyle(ChatFormatting.GRAY)
                .append(Component.literal(seconds(GameConfig.hungerEmptySeconds()) + "s").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                .append(Component.literal(" de foca sin alimentar en vaciarse entera").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("  \u00b7  de fabrica " + seconds(45.0f) + "s \u00b7 mas segundos = mas facil \u00b7 vuelve al de fabrica al reiniciar")
                        .withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String seconds(float value) {
        return value == (float) ((int) value) ? String.valueOf((int) value) : String.valueOf(value);
    }

    // ---- teclas ----

    private static int showKeys(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia: pescar requiere " + GameConfig.keysToCatch() + " teclas."), false);
        return GameConfig.keysToCatch();
    }

    private static int setKeys(CommandContext<CommandSourceStack> context) {
        GameConfig.setKeysToCatch(IntegerArgumentType.getInteger(context, "cantidad"));
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia: ahora pescar requiere " + GameConfig.keysToCatch() + " teclas."), true);
        return GameConfig.keysToCatch();
    }

    // ---- sillas / focas ----

    private static int createSeat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        if (!level.getBlockState(pos).canBeReplaced()) {
            context.getSource().sendFailure(Component.literal("Ahi ya hay un bloque. Ponte donde quieras la silla y vuelve a intentarlo."));
            return 0;
        }
        BlockState state = ModBlocks.SILLA.get().defaultBlockState().setValue(SillaBlock.FACING, player.getDirection());
        level.setBlockAndUpdate(pos, state);
        context.getSource().sendSuccess(() -> Component.literal("Silla puesta en ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(describe(pos)).withStyle(ChatFormatting.WHITE))
                .append(Component.literal("  \u00b7  enlazale una foca con /alimenta config link_tool").withStyle(ChatFormatting.DARK_GRAY)), true);
        return 1;
    }

    private static int spawnSeal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        try {
            FocaEntity foca = new FocaEntity(ModEntities.FOCA.get(), level);
            int id = SeatLinks.get(level).takeFocaId();
            foca.setFocaId(id);
            foca.setPersistenceRequired();
            foca.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0f);
            foca.setYBodyRot(player.getYRot());
            foca.setYHeadRot(player.getYRot());
            foca.setAnimState(FocaEntity.AnimState.REPOSO);
            level.addFreshEntity(foca);
            context.getSource().sendSuccess(() -> Component.literal("Foca #" + id + " creada").withStyle(ChatFormatting.GREEN)
                    .append(Component.literal("  \u00b7  enlazala a una silla con /alimenta config link_tool").withStyle(ChatFormatting.DARK_GRAY)), true);
            return 1;
        } catch (Exception exception) {
            AlimentaBestia.LOGGER.error("Error al spawnear la foca", exception);
            context.getSource().sendFailure(Component.literal("Fallo al spawnear la foca: revisa la consola"));
            return 0;
        }
    }

    private static int linkTool(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ItemStack stack = new ItemStack(ModItems.LINK_TOOL.get());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        context.getSource().sendSuccess(() -> Component.literal("Vara de enlace").withStyle(ChatFormatting.GREEN)
                .append(Component.literal("  \u00b7  click derecho en una foca y luego en su silla; agachado en la silla, quita el enlace").withStyle(ChatFormatting.DARK_GRAY)), false);
        return 1;
    }

    private static String describe(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    // ---- caja de canas ----

    private static int showPickup(CommandContext<CommandSourceStack> context) {
        boolean value = CanasBox.pickup;
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia: pickup esta " + (value ? "activado" : "desactivado")), false);
        return value ? 1 : 0;
    }

    private static int setPickup(CommandContext<CommandSourceStack> context) {
        boolean value = BoolArgumentType.getBool(context, "valor");
        CanasBox.pickup = value;
        context.getSource().sendSuccess(() -> Component.literal("Alimenta Bestia: pickup " + (value ? "activado" : "desactivado")), true);
        return 1;
    }

    // ---- cadaveres ----

    private static int clearCorpses(CommandContext<CommandSourceStack> context) {
        int removed = CorpseHooks.clearAll(context.getSource().getServer());
        context.getSource().sendSuccess(() -> Component.literal("Cadaveres eliminados: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(removed)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD)), true);
        return removed;
    }
}
