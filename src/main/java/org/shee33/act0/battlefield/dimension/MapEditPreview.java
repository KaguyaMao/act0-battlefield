package org.shee33.act0.battlefield.dimension;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import org.shee33.act0.battlefield.core.BattleArea;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.data.ControlPointDef;

/**
 * 编辑维度里的服务端粒子可视化预览（对齐 Espetro MapEditPreview）：
 * 不改方块、不增网络包，执行指令即刻在空中画出据点（方形或多边形）、基地和战斗区域。
 * 颜色约定：据点 = 白色 END_ROD，甲方基地 = 蓝色 SOUL_FIRE_FLAME，乙方基地 = 橙色 FLAME，战斗边界 = ELECTRIC_SPARK。
 */
public final class MapEditPreview {
   private static final int MAX_PARTICLES = 4500;
   private static final double MAX_STEP = 1.5;

   private MapEditPreview() {
   }

   public static void previewAll(ServerLevel level, BattlefieldData data) {
      int budget = MAX_PARTICLES;
      BattlefieldData.BaseSpawn alpha = data.base(Faction.ALPHA);
      if (alpha != null) {
         ringAndPillar(level, alpha.x(), alpha.y(), alpha.z(), 3.0, 8, ParticleTypes.SOUL_FIRE_FLAME);
         budget -= 32;
      }

      BattlefieldData.BaseSpawn bravo = data.base(Faction.BRAVO);
      if (bravo != null) {
         ringAndPillar(level, bravo.x(), bravo.y(), bravo.z(), 3.0, 8, ParticleTypes.FLAME);
         budget -= 32;
      }

      for (ControlPointDef def : data.points()) {
         if (budget <= 0) {
            break;
         }
         budget = previewPoint(level, def, budget);
      }

      if (budget > 200) {
         previewArea(level, data, budget);
      }
   }

   public static int previewPoint(ServerLevel level, ControlPointDef def, int budget) {
      int left = budget;
      BlockPos pos = def.pos();
      double minY = pos.getY() - def.height();
      double maxY = pos.getY() + def.height() + 1.0;

      if (def.hasBoundary()) {
         left = polygonOutline(level, def.boundary(), pos.getY() + 0.5, ParticleTypes.END_ROD, left);
      } else {
         double minX = pos.getX() - def.radius();
         double maxX = pos.getX() + def.radius() + 1.0;
         double minZ = pos.getZ() - def.radius();
         double maxZ = pos.getZ() + def.radius() + 1.0;
         left = boxOutline(level, minX, minY, minZ, maxX, maxY, maxZ, ParticleTypes.END_ROD, left);
      }

      pillar(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Math.min(12, Math.max(4, def.height() + 2)), ParticleTypes.END_ROD);
      return left - 12;
   }

   private static void previewArea(ServerLevel level, BattlefieldData data, int budget) {
      BattleArea area = data.effectiveArea();
      if (!area.isSet()) {
         return;
      }
      if (data.hasAreaBoundary()) {
         double y = Math.max(area.minY(), Math.min(area.maxY(), 66.0));
         if (!data.areaBoundary().isEmpty()) {
            y = data.areaBoundary().get(0).getY() + 1.0;
         }
         polygonOutline(level, data.areaBoundary(), y, ParticleTypes.ELECTRIC_SPARK, budget);
      } else {
         double y = (area.minY() + area.maxY()) * 0.5;
         int used = 0;
         used += line(level, area.minX(), y, area.minZ(), area.maxX(), y, area.minZ(), ParticleTypes.ELECTRIC_SPARK, budget - used, 4.0);
         used += line(level, area.maxX(), y, area.minZ(), area.maxX(), y, area.maxZ(), ParticleTypes.ELECTRIC_SPARK, budget - used, 4.0);
         used += line(level, area.maxX(), y, area.maxZ(), area.minX(), y, area.maxZ(), ParticleTypes.ELECTRIC_SPARK, budget - used, 4.0);
         line(level, area.minX(), y, area.maxZ(), area.minX(), y, area.minZ(), ParticleTypes.ELECTRIC_SPARK, budget - used, 4.0);
      }
   }

   private static int polygonOutline(ServerLevel level, List<BlockPos> vertices, double y, ParticleOptions particle, int budget) {
      int used = 0;
      int n = vertices.size();
      for (int i = 0; i < n && budget - used > 0; i++) {
         BlockPos a = vertices.get(i);
         BlockPos b = vertices.get((i + 1) % n);
         used += line(level, a.getX() + 0.5, y, a.getZ() + 0.5, b.getX() + 0.5, y, b.getZ() + 0.5, particle, budget - used, MAX_STEP);
      }
      return budget - used;
   }

   private static int boxOutline(
      ServerLevel level, double minX, double minY, double minZ, double maxX, double maxY, double maxZ, ParticleOptions particle, int budget
   ) {
      int used = 0;
      used += line(level, minX, minY, minZ, maxX, minY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, minY, minZ, maxX, minY, maxZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, minY, maxZ, minX, minY, maxZ, particle, budget - used, MAX_STEP);
      used += line(level, minX, minY, maxZ, minX, minY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, minX, maxY, minZ, maxX, maxY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, maxY, minZ, maxX, maxY, maxZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, maxY, maxZ, minX, maxY, maxZ, particle, budget - used, MAX_STEP);
      used += line(level, minX, maxY, maxZ, minX, maxY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, minX, minY, minZ, minX, maxY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, minY, minZ, maxX, maxY, minZ, particle, budget - used, MAX_STEP);
      used += line(level, maxX, minY, maxZ, maxX, maxY, maxZ, particle, budget - used, MAX_STEP);
      used += line(level, minX, minY, maxZ, minX, maxY, maxZ, particle, budget - used, MAX_STEP);
      return budget - used;
   }

   private static int line(
      ServerLevel level, double x1, double y1, double z1, double x2, double y2, double z2, ParticleOptions particle, int budget, double stepSize
   ) {
      if (budget <= 0) {
         return 0;
      }
      double dx = x2 - x1;
      double dy = y2 - y1;
      double dz = z2 - z1;
      double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (length < 1.0E-6) {
         return 0;
      }
      int steps = (int) Math.min(budget, Math.ceil(length / stepSize));
      if (steps <= 0) {
         return 0;
      }
      for (int i = 0; i < steps; i++) {
         double t = steps == 1 ? 0.0 : (double) i / (steps - 1);
         level.sendParticles(particle, x1 + dx * t, y1 + dy * t, z1 + dz * t, 1, 0.0, 0.0, 0.0, 0.0);
      }
      return steps;
   }

   private static void ringAndPillar(ServerLevel level, double x, double y, double z, double radius, int height, ParticleOptions particle) {
      int steps = Math.max(12, (int) Math.ceil(2.0 * Math.PI * radius));
      for (int i = 0; i < steps; i++) {
         double angle = 2.0 * Math.PI * i / steps;
         level.sendParticles(particle, x + Math.cos(angle) * radius, y + 0.2, z + Math.sin(angle) * radius, 1, 0.0, 0.0, 0.0, 0.0);
      }
      pillar(level, x, y, z, height, particle);
   }

   private static void pillar(ServerLevel level, double x, double y, double z, int height, ParticleOptions particle) {
      for (int i = 0; i < height; i++) {
         level.sendParticles(particle, x, y + i, z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }
}
