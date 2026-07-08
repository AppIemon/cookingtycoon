package com.cookingtycoon;

import com.cookingtycoon.customer.CustomerManager;
import com.cookingtycoon.npc.NpcInteractionHandler;
import com.cookingtycoon.npc.NpcSpawner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

public class CookingTycoonMod implements ModInitializer {

    private final CustomerManager customerManager = new CustomerManager();

    @Override
    public void onInitialize() {
        NpcInteractionHandler.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("cookingtycoon")
                    .then(CommandManager.literal("spawnnpcs")
                            .requires(src -> src.hasPermissionLevel(2))
                            .executes(ctx -> {
                                NpcSpawner.spawnAll(ctx.getSource().getWorld());
                                ctx.getSource().sendFeedback(() -> net.minecraft.text.Text.literal("NPC 재소환 완료"), true);
                                return 1;
                            })));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var world : server.getWorlds()) {
                customerManager.tick(world);
            }
        });
    }
}
