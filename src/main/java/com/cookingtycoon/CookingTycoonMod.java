package com.cookingtycoon;

import com.cookingtycoon.customer.CustomerManager;
import com.cookingtycoon.npc.NpcInteractionHandler;
import com.cookingtycoon.npc.NpcSpawner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class CookingTycoonMod implements ModInitializer {

    private static CookingTycoonMod instance;

    private final CustomerManager customerManager = new CustomerManager();

    @Override
    public void onInitialize() {
        instance = this;
        NpcInteractionHandler.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("cookingtycoon")
                    .then(Commands.literal("spawnnpcs")
                            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                            .executes(ctx -> {
                                NpcSpawner.spawnAll(ctx.getSource().getLevel());
                                ctx.getSource().sendSuccess(() -> Component.literal("NPC 재소환 완료"), true);
                                return 1;
                            })));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var level : server.getAllLevels()) {
                customerManager.tick(level);
            }
        });
    }

    public static CustomerManager getCustomerManager() {
        return instance.customerManager;
    }
}
