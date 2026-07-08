package com.cookingtycoon.customer;

import com.cookingtycoon.cook.CookRecipe;
import com.cookingtycoon.cook.CookRecipeRegistry;
import com.cookingtycoon.economy.CoinUtil;
import com.cookingtycoon.npc.NpcTags;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/**
 * 손님 흐름:
 *  1) 터널 입구(두 곳 중 하나)에서 보트 태우고 등장
 *  2) 주차 지점까지 스크립트 이동
 *  3) 보트에서 내려서 도보(네비게이션)로 줄 서는 지점까지 이동
 *  4) 큐에 합류, 맨 앞이 될 때까지 대기
 *  5) 맨 앞 손님은 주문한 요리를 기다림 - 요리사 GUI에서 완성품을 꺼내거나 손님에게 들고 우클릭하면 서빙
 *  6) 서빙 성공 시 코인 지급 후 손님 퇴장
 */
public class CustomerManager {

    private static final Vec3 ENTRANCE_A = new Vec3(-12, -60, -101);
    private static final Vec3 ENTRANCE_B = new Vec3(-12, -60, 30);
    private static final Vec3 PARK_SPOT = new Vec3(-15, -60, -57);
    private static final Vec3 QUEUE_FRONT = new Vec3(-28, -60, -56);

    private static final Vec3 QUEUE_AXIS = PARK_SPOT.subtract(QUEUE_FRONT).normalize();

    private static final double BOAT_SPEED = 0.25;
    private static final int PATIENCE_TICKS = 600;
    private static final int SPAWN_INTERVAL_TICKS = 300;
    private static final int SERVE_REWARD_COINS = 5;

    private final LinkedList<ActiveCustomer> queue = new LinkedList<>();
    private final List<ActiveCustomer> driving = new ArrayList<>();
    private final Random random = new Random();
    private int spawnCooldown = 0;

    public void tick(ServerLevel level) {
        if (--spawnCooldown <= 0) {
            spawnCooldown = SPAWN_INTERVAL_TICKS;
            spawnCustomer(level);
        }

        driving.removeIf(c -> tickDriving(level, c));

        int slot = 0;
        for (ActiveCustomer c : queue) {
            Vec3 target = QUEUE_FRONT.add(QUEUE_AXIS.scale(slot));
            c.queueTarget = target;
            if (c.phase == Phase.WALKING_TO_QUEUE) {
                tickWalkingToQueue(c);
            } else if (c.phase == Phase.QUEUEING && slot == 0) {
                c.waitTimer++;
                if (c.waitTimer >= PATIENCE_TICKS) {
                    leaveUnserved(c);
                }
            }
            slot++;
        }
        queue.removeIf(c -> c.phase == Phase.LEAVING_QUEUED_FOR_REMOVAL);
    }

    public boolean tryServe(ServerLevel level, ServerPlayer player, ItemStack dish) {
        if (queue.isEmpty()) return false;

        ActiveCustomer front = queue.getFirst();
        if (front.phase != Phase.QUEUEING || front.orderedRecipe == null) return false;

        CookRecipe offered = CookRecipeRegistry.findByResult(dish);
        if (offered == null || !offered.resultMatches(front.orderedRecipe.result)) {
            player.sendSystemMessage(
                    Component.literal("손님이 원하는 건 " + front.orderedRecipe.displayName + " 입니다!")
                            .withStyle(ChatFormatting.RED));
            return false;
        }

        serveCustomer(front, player);
        return true;
    }

    private void spawnCustomer(ServerLevel level) {
        CookRecipe order = CookRecipeRegistry.randomRecipe(random);
        if (order == null) return;

        Vec3 entrance = random.nextBoolean() ? ENTRANCE_A : ENTRANCE_B;

        Villager customer = new Villager(EntityTypes.VILLAGER, level);
        customer.snapTo(entrance.x, entrance.y, entrance.z, 0f, 0f);
        customer.setVillagerData(customer.getVillagerData().withType(level.registryAccess(), VillagerType.PLAINS));
        customer.setNoAi(true);
        customer.setInvulnerable(true);
        customer.addTag(NpcTags.CUSTOMER);
        customer.setCustomName(Component.literal("주문: " + order.displayName).withStyle(ChatFormatting.YELLOW));
        customer.setCustomNameVisible(true);
        level.addFreshEntity(customer);

        Boat boat = new Boat(EntityTypes.OAK_BOAT, level, () -> Items.OAK_BOAT);
        boat.snapTo(entrance.x, entrance.y, entrance.z, 0f, 0f);
        level.addFreshEntity(boat);
        customer.startRiding(boat);

        ActiveCustomer c = new ActiveCustomer(customer, boat, order);
        driving.add(c);
    }

    private boolean tickDriving(ServerLevel level, ActiveCustomer c) {
        Vec3 pos = c.boat.position();
        Vec3 toTarget = PARK_SPOT.subtract(pos);
        double dist = toTarget.length();

        if (dist < 0.5) {
            c.customer.stopRiding();
            c.boat.discard();
            c.customer.setNoAi(false);
            c.phase = Phase.WALKING_TO_QUEUE;
            queue.add(c);
            return true;
        }

        Vec3 step = toTarget.normalize().scale(Math.min(BOAT_SPEED, dist));
        Vec3 next = pos.add(step);
        c.boat.setPos(next.x, next.y, next.z);
        c.customer.setPos(next.x, next.y + c.boat.getBbHeight() * 0.5, next.z);

        float yaw = (float) (Math.toDegrees(Math.atan2(-step.x, step.z)));
        c.boat.setYRot(yaw);
        c.customer.setYRot(yaw);
        return false;
    }

    private void tickWalkingToQueue(ActiveCustomer c) {
        Vec3 pos = c.customer.position();
        double dist = pos.distanceTo(c.queueTarget);
        if (dist < 0.6) {
            c.phase = Phase.QUEUEING;
            c.customer.getNavigation().stop();
            return;
        }
        if (c.navRefreshCooldown-- <= 0) {
            c.navRefreshCooldown = 20;
            c.customer.getNavigation().moveTo(c.queueTarget.x, c.queueTarget.y, c.queueTarget.z, 0.5);
        }
    }

    private void serveCustomer(ActiveCustomer c, ServerPlayer player) {
        CoinUtil.giveCoins(player, SERVE_REWARD_COINS);
        player.sendSystemMessage(
                Component.literal(frontCustomerLabel(c) + " 서빙 완료! +" + SERVE_REWARD_COINS + " 코인")
                        .withStyle(ChatFormatting.GOLD));

        c.customer.discard();
        c.phase = Phase.LEAVING_QUEUED_FOR_REMOVAL;
    }

    private void leaveUnserved(ActiveCustomer c) {
        c.customer.discard();
        c.phase = Phase.LEAVING_QUEUED_FOR_REMOVAL;
    }

    private static String frontCustomerLabel(ActiveCustomer c) {
        return c.orderedRecipe != null ? c.orderedRecipe.displayName : "손님";
    }

    private enum Phase {
        DRIVING, WALKING_TO_QUEUE, QUEUEING, LEAVING_QUEUED_FOR_REMOVAL
    }

    private static class ActiveCustomer {
        final Villager customer;
        final CookRecipe orderedRecipe;
        Boat boat;
        Phase phase = Phase.DRIVING;
        Vec3 queueTarget;
        int waitTimer = 0;
        int navRefreshCooldown = 0;

        ActiveCustomer(Villager customer, Boat boat, CookRecipe orderedRecipe) {
            this.customer = customer;
            this.boat = boat;
            this.orderedRecipe = orderedRecipe;
        }
    }
}
