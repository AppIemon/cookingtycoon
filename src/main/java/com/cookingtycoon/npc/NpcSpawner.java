package com.cookingtycoon.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;

import java.util.ArrayList;
import java.util.List;

public class NpcSpawner {

    private static final BlockPos COOK_POS = new BlockPos(-32, -61, -39);
    private static final BlockPos SHOP_POS = new BlockPos(-32, -61, -39);

    public static void spawnAll(ServerLevel level) {
        despawnTagged(level, NpcTags.COOK);
        despawnTagged(level, NpcTags.SHOP);

        spawnCook(level, COOK_POS);
        spawnShop(level, SHOP_POS);
    }

    private static void despawnTagged(ServerLevel level, String tag) {
        List<Entity> toRemove = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof Villager && e.entityTags().contains(tag)) {
                toRemove.add(e);
            }
        }
        toRemove.forEach(Entity::discard);
    }

    private static Villager spawnFixedVillager(
            ServerLevel level,
            BlockPos pos,
            ResourceKey<VillagerProfession> profession,
            String tag,
            float yaw) {
        Villager villager = new Villager(EntityTypes.VILLAGER, level);
        villager.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0f);
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(level.registryAccess(), profession)
                .withType(level.registryAccess(), VillagerType.PLAINS)
                .withLevel(1));
        villager.setNoAi(true);
        villager.setInvulnerable(true);
        villager.setNoGravity(true);
        villager.addTag(tag);
        level.addFreshEntity(villager);
        return villager;
    }

    private static void spawnCook(ServerLevel level, BlockPos pos) {
        spawnFixedVillager(level, pos, VillagerProfession.NONE, NpcTags.COOK, 90f);
    }

    private static void spawnShop(ServerLevel level, BlockPos pos) {
        spawnFixedVillager(level, pos, VillagerProfession.FARMER, NpcTags.SHOP, 90f);
    }
}
