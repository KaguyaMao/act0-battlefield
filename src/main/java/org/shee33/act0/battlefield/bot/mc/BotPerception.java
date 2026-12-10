package org.shee33.act0.battlefield.bot.mc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.shee33.act0.battlefield.bot.AimModel;
import org.shee33.act0.battlefield.bot.Steering;
import org.shee33.act0.battlefield.bot.TargetScoring;

public final class BotPerception {
   public static final double DEFAULT_SEARCH_RADIUS = 64.0;

   private BotPerception() {
   }

   public static boolean hasClearLineOfSight(Entity viewer, Vec3 from, Vec3 to) {
      HitResult hit = viewer.m_9236_().m_45547_(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, viewer));
      return hit.m_6662_() == Type.MISS;
   }

   @Nullable
   public static ServerPlayer findTarget(BotPlayer bot, AimModel model, Predicate<ServerPlayer> isEnemy, @Nullable Entity currentTarget, double searchRadius) {
      return findTarget(bot, model, isEnemy, currentTarget, searchRadius, id -> 0.0F);
   }

   @Nullable
   public static ServerPlayer findTarget(
      BotPlayer bot, AimModel model, Predicate<ServerPlayer> isEnemy, @Nullable Entity currentTarget, double searchRadius, Function<UUID, Float> bonusOf
   ) {
      Vec3 eye = bot.m_146892_();
      double radiusSq = searchRadius * searchRadius;
      UUID currentId = currentTarget != null ? currentTarget.m_20148_() : null;
      List<TargetScoring.Candidate> candidates = new ArrayList<>();
      Map<UUID, ServerPlayer> byId = new HashMap<>();

      for (ServerPlayer other : bot.m_284548_().m_6907_()) {
         if (other != bot && other.m_6084_() && !other.m_5833_() && isEnemy.test(other)) {
            Vec3 aimPoint = BotWeaponController.aimPointOf(other);
            double dx = aimPoint.f_82479_ - eye.f_82479_;
            double dy = aimPoint.f_82480_ - eye.f_82480_;
            double dz = aimPoint.f_82481_ - eye.f_82481_;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (!(distSq > radiusSq)) {
               float angle = Steering.angleBetween(bot.m_6080_(), Steering.yawToward(dx, dz));
               boolean inFov = model.withinFov(angle);
               boolean los = inFov && hasClearLineOfSight(bot, eye, aimPoint);
               UUID id = other.m_20148_();
               byId.put(id, other);
               Float bonus = bonusOf.apply(id);
               candidates.add(new TargetScoring.Candidate(id, Math.sqrt(distSq), angle, los, id.equals(currentId), bonus == null ? 0.0F : bonus));
            }
         }
      }

      Optional<TargetScoring.Candidate> chosen = TargetScoring.select(candidates, model);
      return chosen.<ServerPlayer>map(c -> byId.get(c.id())).orElse(null);
   }

   @Nullable
   public static ServerPlayer findTarget(BotPlayer bot, AimModel model, Predicate<ServerPlayer> isEnemy, @Nullable Entity currentTarget) {
      return findTarget(bot, model, isEnemy, currentTarget, 64.0);
   }

   @Nullable
   public static ServerPlayer findNearestHostile(BotPlayer bot, Predicate<ServerPlayer> isEnemy, double searchRadius) {
      double radiusSq = searchRadius * searchRadius;
      ServerPlayer nearest = null;
      double nearestSq = Double.MAX_VALUE;

      for (ServerPlayer other : bot.m_284548_().m_6907_()) {
         if (other != bot && other.m_6084_() && !other.m_5833_() && isEnemy.test(other)) {
            double distSq = other.m_20280_(bot);
            if (distSq <= radiusSq && distSq < nearestSq) {
               nearestSq = distSq;
               nearest = other;
            }
         }
      }

      return nearest;
   }
}
