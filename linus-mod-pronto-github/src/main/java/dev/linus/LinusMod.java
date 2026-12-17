package dev.linus;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import dev.linus.config.LinusConfig;
import dev.linus.registry.LinusRegistry;
import dev.linus.world.LinusDirector;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

public final class LinusMod implements ModInitializer {
    @Override public void onInitialize() {
        LinusConfig.load(); LinusRegistry.init();
        ServerTickEvents.END_SERVER_TICK.register(LinusDirector::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
            CommandManager.literal("linus").requires(s -> s.hasPermissionLevel(2))
                .then(CommandManager.literal("reload").executes(ctx -> {
                    LinusConfig.load(); ctx.getSource().sendFeedback(() -> Text.literal("Linus settings reloaded."), false); return 1;
                }))
                .then(CommandManager.literal("status").executes(ctx -> {
                    LinusConfig c=LinusConfig.get();
                    ctx.getSource().sendFeedback(() -> Text.literal("Linus: "+(c.enabled?"enabled":"disabled")+" | event frequency "+c.eventFrequency+" | aggression "+c.aggression), false); return 1;
                }))
                .then(CommandManager.literal("enabled").then(CommandManager.argument("value", BoolArgumentType.bool()).executes(ctx -> {
                    LinusConfig.get().enabled=BoolArgumentType.getBool(ctx,"value"); LinusConfig.save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Linus "+(LinusConfig.get().enabled?"enabled":"disabled")+"."), false); return 1;
                })))
                .then(CommandManager.literal("frequency").then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0,3)).executes(ctx -> {
                    LinusConfig.get().eventFrequency=DoubleArgumentType.getDouble(ctx,"value"); LinusConfig.save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Event frequency set to "+LinusConfig.get().eventFrequency+"."), false); return 1;
                })))
                .then(CommandManager.literal("aggression").then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0,1)).executes(ctx -> {
                    LinusConfig.get().aggression=DoubleArgumentType.getDouble(ctx,"value"); LinusConfig.save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Aggression set to "+LinusConfig.get().aggression+"."), false); return 1;
                })))
                .then(CommandManager.literal("chase").then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0,1)).executes(ctx -> {
                    LinusConfig.get().chaseFrequency=DoubleArgumentType.getDouble(ctx,"value"); LinusConfig.save();
                    ctx.getSource().sendFeedback(() -> Text.literal("Chase frequency set to "+LinusConfig.get().chaseFrequency+"."), false); return 1;
                })))
        ));
    }
}
