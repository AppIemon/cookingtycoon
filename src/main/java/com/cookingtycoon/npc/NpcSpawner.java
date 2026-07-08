package com.cookingtycoon.npc;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.villager.VillagerData;
import net.minecraft.entity.villager.VillagerProfession;
import net.minecraft.entity.villager.VillagerType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.List;

public class NpcSpawner {

    // 요리사 위치 (확정)
    private static final BlockPos COOK_POS = new BlockPos(-32, -61, -39);

    // TODO: 재료 상점 정확한 좌표 아직 안 정해짐 - 여기 채워넣기
    private static final BlockPos SHOP_POS = new BlockPos(-32, -61, -39);

    public static void spawnAll(ServerWorld world) {
        despawnTagged(world, NpcTags.COOK);
        despawnTagged(world, NpcTags.SHOP);

        spawnCook(world, COOK_POS);
        spawnShop(world, SHOP_POS);
    }

    private static void despawnTagged(ServerWorld world, String tag) {
        List<net.minecraft.entity.Entity> toRemove = new java.util.ArrayList<>();
        for (net.minecraft.entity.Entity e : world.iterateEntities()) {
            if (e instanceof VillagerEntity && e.getCommandTags().contains(tag)) {
                toRemove.add(e);
            }
        }
        toRemove.forEach(net.minecraft.entity.Entity::discard);
    }

    private static VillagerEntity spawnFixedVillager(ServerWorld world, BlockPos pos, VillagerProfession profession, String tag, float yaw) {
        VillagerEntity villager = new VillagerEntity(EntityType.VILLAGER, world);
        villager.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0f);
        villager.setVillagerData(villager.getVillagerData().withProfession(profession).withType(VillagerType.PLAINS).withLevel(1));
        villager.setAiDisabled(true);
        villager.setInvulnerable(true);
        villager.setNoGravity(true);
        villager.addCommandTag(tag);
        world.spawnEntity(villager);
        return villager;
    }

    private static void spawnCook(ServerWorld world, BlockPos pos) {
        // 서쪽(yaw 90) 기본값 - 필요하면 조정
        spawnFixedVillager(world, pos, VillagerProfession.NONE, NpcTags.COOK, 90f);
    }

    private static void spawnShop(ServerWorld world, BlockPos pos) {
        spawnFixedVillager(world, pos, VillagerProfession.FARMER, NpcTags.SHOP, 90f);
    }
}
