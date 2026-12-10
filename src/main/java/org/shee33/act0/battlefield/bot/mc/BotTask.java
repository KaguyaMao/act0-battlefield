package org.shee33.act0.battlefield.bot.mc;

import java.util.UUID;
import java.util.function.BiPredicate;
import javax.annotation.Nullable;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.shee33.act0.battlefield.bot.AimModel;
import org.shee33.act0.battlefield.bot.SquadTactics;

final class BotTask {
   static final AimModel.Difficulty DEFAULT_DIFFICULTY = AimModel.Difficulty.NORMAL;
   private static final int TARGET_SCAN_INTERVAL_TICKS = 10;
   final BotPlayer bot;
   BotWeaponController weapon;
   AimModel.Difficulty difficulty = DEFAULT_DIFFICULTY;
   private final BotLocomotion locomotion;
   private final BotTactics tactics;
   private final BotLifeDriver life;
   @Nullable
   private ServerPlayer moveGoal;

   BotTask(BotPlayer bot) {
      this.bot = bot;
      this.weapon = newWeapon(bot, DEFAULT_DIFFICULTY);
      this.locomotion = new BotLocomotion(bot);
      this.tactics = new BotTactics(bot);
      this.life = new BotLifeDriver(bot);
   }

   void tick(MinecraftServer server, BiPredicate<ServerPlayer, ServerPlayer> hostility) {
      BotMatchContext context = BotMatchContext.of(this.bot, server.getTickCount());
      this.tactics.tick(context);
      if (context == null || !context.live()) {
         BotMovementDriver.halt(this.bot);
      } else if (this.life.downed(context)) {
         this.life.tickDowned(context);
      } else if (this.bot.isSpectator()) {
         this.life.tickRedeploy(context);
      } else {
         UUID reviveTarget = this.life.pickReviveTarget(context);
         boolean reviving = this.life.tickRevive(context, reviveTarget);
         if (!reviving) {
            this.rescan(server, hostility, context);
            this.weapon.tick();
         }

         this.locomotion.tick(server, reviving, this.weapon.target(), this.moveGoal, reviveTarget, context, this.tactics);
      }
   }

   void onRespawn() {
      this.tactics.onRespawn();
   }

   void releaseNavigation() {
      this.locomotion.release();
   }

   private void rescan(MinecraftServer server, BiPredicate<ServerPlayer, ServerPlayer> hostility, BotMatchContext context) {
      if ((server.getTickCount() + this.bot.getId()) % 10 == 0) {
         ServerPlayer found = BotPerception.findTarget(
            this.bot,
            this.weapon.aimTracker().model(),
            candidate -> hostility.test(this.bot, candidate),
            this.weapon.target(),
            64.0,
            candidateId -> this.focusFireBonus(context, candidateId)
         );
         if (found != null && found != this.weapon.target()) {
            this.weapon.setTarget(found);
         }

         this.moveGoal = BotPerception.findNearestHostile(this.bot, candidate -> hostility.test(this.bot, candidate), 64.0);
         this.publishEngagement(context);
      }
   }

   private float focusFireBonus(BotMatchContext context, UUID candidateId) {
      boolean engaged = BotSquadBoard.INSTANCE.teammateEngaging(context.match().level().dimension(), context.squadId(), this.bot.getUUID(), candidateId);
      return SquadTactics.focusFireBonus(engaged);
   }

   private void publishEngagement(BotMatchContext context) {
      Entity target = this.weapon.target();
      BotSquadBoard.INSTANCE
         .reportEngagement(context.match().level().dimension(), context.squadId(), this.bot.getUUID(), target != null ? target.getUUID() : null);
   }

   void rebuildWeapon(AimModel.Difficulty difficulty) {
      Entity current = this.weapon.target();
      this.weapon = newWeapon(this.bot, difficulty);
      this.weapon.setTarget(current);
      this.difficulty = difficulty;
   }

   private static BotWeaponController newWeapon(BotPlayer bot, AimModel.Difficulty difficulty) {
      AimModel model = BotManager.difficultyRegistry().get(difficulty);
      return new BotWeaponController(bot, model, bot.getUUID().hashCode());
   }
}
