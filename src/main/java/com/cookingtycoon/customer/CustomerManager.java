package com.cookingtycoon.customer;

import com.cookingtycoon.economy.CoinUtil;
import com.cookingtycoon.npc.NpcTags;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.entity.villager.VillagerType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/**
 * 손님 흐름:
 *  1) 터널 입구(두 곳 중 하나)에서 보트 태우고 등장
 *  2) 주차 지점까지 스크립트 이동(직선 보간 - 터널이 직선이라는 가정, 꺾여있으면 waypoint 추가 필요)
 *  3) 보트에서 내려서 도보(네비게이션)로 줄 서는 지점까지 이동
 *  4) 큐에 합류, 맨 앞이 될 때까지 대기
 *  5) 맨 앞에서 일정 시간(서빙 타이머) 대기 후 "서빙 완료" 처리 - 코인 드랍
 *     (실제로는 요리사 GUI에서 완성한 요리를 손님이 받는 형태로 나중에 교체 가능 - 지금은 MVP용 타이머)
 *  6) 왔던 입구로 되돌아가며 디스폰
 *
 * 좌표:
 *  입구 A: -12 -60 -101
 *  입구 B: -12 -60 30
 *  주차 지점: -15 -60 -57
 *  줄 시작(맨 앞) 지점: -28 -60 -56
 */
public class CustomerManager {

    private static final Vec3d ENTRANCE_A = new Vec3d(-12, -60, -101);
    private static final Vec3d ENTRANCE_B = new Vec3d(-12, -60, 30);
    private static final Vec3d PARK_SPOT = new Vec3d(-15, -60, -57);
    private static final Vec3d QUEUE_FRONT = new Vec3d(-28, -60, -56);

    // 줄 방향 벡터 (앞 -> 뒤로 갈수록 이 방향으로 한 칸씩 밀림). 필요하면 좌표 보고 조정.
    private static final Vec3d QUEUE_AXIS = PARK_SPOT.subtract(QUEUE_FRONT).normalize();

    private static final double BOAT_SPEED = 0.25; // 틱당 이동 거리
    private static final int SERVE_TICKS = 200; // 줄 맨 앞에서 서빙되는 데 걸리는 시간 (10초)
    private static final int SPAWN_INTERVAL_TICKS = 300; // 새 손님 등장 간격 (15초) - 필요하면 조정
    private static final int SERVE_REWARD_COINS = 5;

    private final LinkedList<ActiveCustomer> queue = new LinkedList<>();
    private final List<ActiveCustomer> driving = new java.util.ArrayList<>();
    private final Random random = new Random();
    private int spawnCooldown = 0;

    public void tick(ServerWorld world) {
        if (--spawnCooldown <= 0) {
            spawnCooldown = SPAWN_INTERVAL_TICKS;
            spawnCustomer(world);
        }

        driving.removeIf(c -> tickDriving(world, c));

        // 큐 상태 갱신: 맨 앞부터 순서대로 목표 슬롯 재계산 + 서빙 처리
        int slot = 0;
        for (ActiveCustomer c : queue) {
            Vec3d target = QUEUE_FRONT.add(QUEUE_AXIS.multiply(slot));
            c.queueTarget = target;
            if (c.phase == Phase.WALKING_TO_QUEUE) {
                tickWalkingToQueue(c);
            } else if (c.phase == Phase.QUEUEING && slot == 0) {
                c.serveTimer++;
                if (c.serveTimer >= SERVE_TICKS) {
                    serveAndSendHome(world, c);
                }
            }
            slot++;
        }
        queue.removeIf(c -> c.phase == Phase.LEAVING_QUEUED_FOR_REMOVAL);
    }

    private void spawnCustomer(ServerWorld world) {
        Vec3d entrance = random.nextBoolean() ? ENTRANCE_A : ENTRANCE_B;

        VillagerEntity customer = new VillagerEntity(EntityType.VILLAGER, world);
        customer.refreshPositionAndAngles(entrance.x, entrance.y, entrance.z, 0f, 0f);
        customer.setVillagerData(customer.getVillagerData().withType(VillagerType.PLAINS));
        customer.setAiDisabled(true); // 보트 운전 중엔 직접 스크립트로 위치 제어
        customer.setInvulnerable(true);
        customer.addCommandTag(NpcTags.CUSTOMER);
        world.spawnEntity(customer);

        BoatEntity boat = new BoatEntity(EntityType.OAK_BOAT, world);
        boat.refreshPositionAndAngles(entrance.x, entrance.y, entrance.z, 0f, 0f);
        world.spawnEntity(boat);
        customer.startRiding(boat, true);

        ActiveCustomer c = new ActiveCustomer(customer, boat, entrance);
        driving.add(c);
    }

    /** 보트 구간: 직선 보간 이동. 도착하면 true 리턴(driving 리스트에서 제거용) */
    private boolean tickDriving(ServerWorld world, ActiveCustomer c) {
        Vec3d pos = c.boat.getPos();
        Vec3d toTarget = PARK_SPOT.subtract(pos);
        double dist = toTarget.length();

        if (dist < 0.5) {
            // 도착 - 하차 후 보트 제거
            c.customer.stopRiding();
            c.boat.discard();
            c.customer.setAiDisabled(false); // 이제부터는 네비게이션 사용
            c.phase = Phase.WALKING_TO_QUEUE;
            queue.add(c);
            return true;
        }

        Vec3d step = toTarget.normalize().multiply(Math.min(BOAT_SPEED, dist));
        Vec3d next = pos.add(step);
        c.boat.setPosition(next.x, next.y, next.z);
        // 승객(손님) 위치도 같이 갱신 - startRiding 상태라 보통 자동 동기화되지만 안전하게 강제 세팅
        c.customer.setPosition(next.x, next.y + c.boat.getHeight() * 0.5, next.z);

        // 진행 방향 바라보게 yaw 세팅 (연출용)
        float yaw = (float) (Math.toDegrees(Math.atan2(-step.x, step.z)));
        c.boat.setYaw(yaw);
        c.customer.setYaw(yaw);
        return false;
    }

    private void tickWalkingToQueue(ActiveCustomer c) {
        Vec3d pos = c.customer.getPos();
        double dist = pos.distanceTo(c.queueTarget);
        if (dist < 0.6) {
            c.phase = Phase.QUEUEING;
            c.customer.getNavigation().stop();
            return;
        }
        // 목표가 바뀔 때마다(줄이 당겨질 때) 매 몇 틱 재요청 - 매 틱 요청은 낭비라 20틱마다
        if (c.navRefreshCooldown-- <= 0) {
            c.navRefreshCooldown = 20;
            c.customer.getNavigation().startMovingTo(c.queueTarget.x, c.queueTarget.y, c.queueTarget.z, 0.5);
        }
    }

    private void serveAndSendHome(ServerWorld world, ActiveCustomer c) {
        // MVP: 서빙 완료 -> 코인 드랍 (실제 요리 완성품 지급 로직으로 나중에 교체 가능)
        var coinStack = CoinUtil.createCoins(SERVE_REWARD_COINS);
        net.minecraft.entity.ItemEntity drop = new net.minecraft.entity.ItemEntity(
                world, c.customer.getX(), c.customer.getY() + 1, c.customer.getZ(), coinStack);
        world.spawnEntity(drop);

        c.customer.discard();
        c.phase = Phase.LEAVING_QUEUED_FOR_REMOVAL;
    }

    private enum Phase {
        DRIVING, WALKING_TO_QUEUE, QUEUEING, LEAVING_QUEUED_FOR_REMOVAL
    }

    private static class ActiveCustomer {
        final VillagerEntity customer;
        BoatEntity boat;
        Phase phase = Phase.DRIVING;
        Vec3d queueTarget;
        int serveTimer = 0;
        int navRefreshCooldown = 0;

        ActiveCustomer(VillagerEntity customer, BoatEntity boat, Vec3d entrance) {
            this.customer = customer;
            this.boat = boat;
        }
    }
}
