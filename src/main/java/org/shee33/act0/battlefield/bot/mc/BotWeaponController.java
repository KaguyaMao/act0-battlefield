package org.shee33.act0.battlefield.bot.mc;

import com.mojang.logging.LogUtils;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.bot.AimModel;
import org.shee33.act0.battlefield.bot.AimTracker;
import org.shee33.act0.battlefield.bot.ShootOutcome;
import org.shee33.act0.battlefield.bot.Steering;
import org.slf4j.Logger;

public final class BotWeaponController {
   public static final double AIM_HEIGHT_RATIO = 0.85;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final AimTracker.AimOffset ZERO_OFFSET = new AimTracker.AimOffset(0.0F, 0.0F);
   private final BotPlayer bot;
   private final AimTracker aim;
   private AimTracker.AimOffset offset = ZERO_OFFSET;
   @Nullable
   private Entity target;
   @Nullable
   private Vec3 lastKnownAimPoint;
   private static final long REPORT_INTERVAL_TICKS = 1200L;
   @Nullable
   private String lastReportedFailure;
   private long lastReportTick;
   private static final double DROP_RANGE = 72.0;

   public BotWeaponController(BotPlayer bot, AimModel model, long seed) {
      this.bot = Objects.requireNonNull(bot, "bot");
      this.aim = new AimTracker(Objects.requireNonNull(model, "model"), seed);
   }

   public static Vec3 aimPointOf(Entity target) {
      return target.m_20182_().m_82520_(0.0, target.m_20206_() * 0.85, 0.0);
   }

   public void setTarget(@Nullable Entity target) {
      if (this.target != target) {
         this.aim.forgetTarget();
         this.lastKnownAimPoint = null;
         this.offset = target == null ? ZERO_OFFSET : this.aim.rollAimOffset();
      }

      this.target = target;
   }

   @Nullable
   public Entity target() {
      return this.target;
   }

   public AimTracker aimTracker() {
      return this.aim;
   }

   public void tick() {
      if (!this.isTargetAlive()) {
         this.releaseTarget();
      } else {
         Vec3 eye = this.bot.m_146892_();
         Vec3 livePoint = aimPointOf(this.target);
         AimModel model = this.aim.model();
         boolean inFov = model.withinFov(
            Steering.angleBetween(this.bot.m_6080_(), Steering.yawToward(livePoint.f_82479_ - eye.f_82479_, livePoint.f_82481_ - eye.f_82481_))
         );
         boolean visible = inFov && BotPerception.hasClearLineOfSight(this.bot, eye, livePoint);
         this.aim.tick(visible);
         if (visible) {
            this.lastKnownAimPoint = livePoint;
         } else if (!this.aim.hasTargetMemory()) {
            this.releaseTarget();
            return;
         }

         Vec3 aimAt = visible ? livePoint : this.lastKnownAimPoint;
         if (aimAt != null) {
            double dx = aimAt.f_82479_ - eye.f_82479_;
            double dy = aimAt.f_82480_ - eye.f_82480_;
            double dz = aimAt.f_82481_ - eye.f_82481_;
            float idealYaw = Steering.yawToward(dx, dz);
            float idealPitch = Steering.pitchToward(dy, Math.sqrt(dx * dx + dz * dz));
            float rate = model.turnRateDegPerTick();
            this.applyRotation(
               Steering.turnToward(this.bot.m_146908_(), idealYaw + this.offset.yawDegrees(), rate),
               Steering.turnToward(this.bot.m_146909_(), idealPitch + this.offset.pitchDegrees(), rate)
            );
            BotGunBridge.aim(this.bot, true);
            if (visible) {
               this.tryFire();
            }
         }
      }
   }

   private void releaseTarget() {
      this.target = null;
      this.lastKnownAimPoint = null;
      BotGunBridge.aim(this.bot, false);
   }

   private void tryFire() {
      if (this.aim.canFire() && this.weaponReady()) {
         String result = BotGunBridge.shoot(this.bot, this.bot.m_146909_(), this.bot.m_146908_());
         if ("SUCCESS".equals(result)) {
            this.aim.onShotFired();
            this.offset = this.aim.rollAimOffset();
            this.lastReportedFailure = null;
         } else {
            switch (ShootOutcome.actionFor(result)) {
               case RELOAD:
                  BotGunBridge.reload(this.bot);
                  break;
               case BOLT:
                  BotGunBridge.bolt(this.bot);
                  break;
               case DRAW:
                  if (!BotGunBridge.drawMainHand(this.bot)) {
                     this.reportFailure("NOT_DRAW（补持枪失败：主手不是 TaCZ 枪械，多半是配装没发到武器）");
                  }
                  break;
               case REPORT:
                  this.reportFailure(result);
               case NONE:
            }
         }
      }
   }

   private void reportFailure(String reason) {
      long now = this.bot.m_284548_().m_46467_();
      if (!reason.equals(this.lastReportedFailure) || now - this.lastReportTick >= 1200L) {
         this.lastReportedFailure = reason;
         this.lastReportTick = now;
         LOGGER.warn("[ACT0] bot {} 开火被 TaCZ 拒绝：{}", this.bot.m_36316_().getName(), reason);
      }
   }

   private boolean weaponReady() {
      return BotGunBridge.shootCoolDownMillis(this.bot) <= 0L && !BotGunBridge.isReloading(this.bot) && !BotGunBridge.isBolting(this.bot);
   }

   private boolean isTargetAlive() {
      return this.target != null
         && this.target.m_6084_()
         && !this.target.m_213877_()
         && this.target.m_9236_() == this.bot.m_9236_()
         && this.target.m_20280_(this.bot) <= 5184.0;
   }

   private void applyRotation(float yaw, float pitch) {
      this.bot.m_146922_(yaw);
      this.bot.m_5616_(yaw);
      this.bot.m_5618_(yaw);
      this.bot.m_146926_(pitch);
   }
}
