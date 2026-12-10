package org.shee33.act0.battlefield.hologram;

import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class BattlefieldEntranceHolograms {
   public static final BattlefieldEntranceHolograms INSTANCE = new BattlefieldEntranceHolograms();
   private static final String ROOT_TAG = "Act0BattlefieldHologramEntry";
   private static final String TAG_PREFIX = "Act0BattlefieldHologramEntry:";
   private static final double HITBOX_Y_OFFSET = 1.05;
   private static final float HITBOX_WIDTH = 3.8F;
   private static final float HITBOX_HEIGHT = 1.15F;

   private BattlefieldEntranceHolograms() {
   }

   public static int create(ServerPlayer player, BattlefieldEntranceHolograms.EntryType type) {
      ServerLevel level = player.serverLevel();
      ArmorStand stand = new ArmorStand(level, player.getX(), player.getY(), player.getZ());
      stand.setYRot(player.getYRot());
      stand.setCustomName(Component.literal(type.title()));
      stand.setCustomNameVisible(true);
      stand.setInvisible(true);
      stand.setInvulnerable(true);
      stand.setNoGravity(true);
      stand.setSilent(true);
      stand.setNoBasePlate(true);
      stand.addTag("Act0BattlefieldHologramEntry");
      stand.addTag("Act0BattlefieldHologramEntry:" + type.id());
      level.addFreshEntity(stand);
      spawnHitbox(level, player.getX(), player.getY(), player.getZ(), type);
      player.sendSystemMessage(Component.literal("§a已创建悬空字入口：§f" + type.plainTitle() + " §7→ §e/" + type.command()));
      return 1;
   }

   public static int createAll(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      double baseX = player.getX();
      double baseY = player.getY();
      double baseZ = player.getZ();
      float yaw = player.getYRot();
      int created = 0;

      for (BattlefieldEntranceHolograms.EntryType type : BattlefieldEntranceHolograms.EntryType.values()) {
         double offset = created * 0.55;
         ArmorStand stand = new ArmorStand(level, baseX, baseY + offset, baseZ);
         stand.setYRot(yaw);
         stand.setCustomName(Component.literal(type.title()));
         stand.setCustomNameVisible(true);
         stand.setInvisible(true);
         stand.setInvulnerable(true);
         stand.setNoGravity(true);
         stand.setSilent(true);
         stand.setNoBasePlate(true);
         stand.addTag("Act0BattlefieldHologramEntry");
         stand.addTag("Act0BattlefieldHologramEntry:" + type.id());
         level.addFreshEntity(stand);
         spawnHitbox(level, baseX, baseY + offset, baseZ, type);
         created++;
      }

      player.sendSystemMessage(Component.literal("§a已创建 §e" + created + " §a个 ACT0 悬空字入口。"));
      return created;
   }

   private static void spawnHitbox(ServerLevel level, double x, double y, double z, BattlefieldEntranceHolograms.EntryType type) {
      Interaction hitbox = new Interaction(EntityType.INTERACTION, level);
      hitbox.setPos(x, y + 1.05, z);
      CompoundTag tag = new CompoundTag();
      hitbox.saveWithoutId(tag);
      tag.putFloat("width", 3.8F);
      tag.putFloat("height", 1.15F);
      tag.putBoolean("response", true);
      hitbox.load(tag);
      hitbox.addTag("Act0BattlefieldHologramEntry");
      hitbox.addTag("Act0BattlefieldHologramEntry:" + type.id());
      level.addFreshEntity(hitbox);
   }

   public static int clear(ServerPlayer player, double radius) {
      ServerLevel level = player.serverLevel();
      AABB box = player.getBoundingBox().inflate(radius);
      int[] removed = new int[]{0};

      for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, box, entity -> entity.getTags().contains("Act0BattlefieldHologramEntry"))) {
         stand.discard();
         removed[0]++;
      }

      for (Interaction hitbox : level.getEntitiesOfClass(Interaction.class, box, entity -> entity.getTags().contains("Act0BattlefieldHologramEntry"))) {
         hitbox.discard();
         removed[0]++;
      }

      player.sendSystemMessage(Component.literal("§a已清理附近 ACT0 悬空字入口 §e" + removed[0] + " §a个。"));
      return removed[0];
   }

   @SubscribeEvent
   public void onEntityInteract(EntityInteract event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BattlefieldEntranceHolograms.EntryType type = entryType(event.getTarget());
         if (type != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "/" + type.command());
         }
      }
   }

   @SubscribeEvent
   public void onEntityInteractSpecific(EntityInteractSpecific event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BattlefieldEntranceHolograms.EntryType type = entryType(event.getTarget());
         if (type != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "/" + type.command());
         }
      }
   }

   private static BattlefieldEntranceHolograms.EntryType entryType(Entity entity) {
      if (!(entity instanceof ArmorStand) && !(entity instanceof Interaction)) {
         return null;
      }

      if (!entity.getTags().contains("Act0BattlefieldHologramEntry")) {
         return null;
      }

      for (String tag : entity.getTags()) {
         if (tag.startsWith("Act0BattlefieldHologramEntry:")) {
            return BattlefieldEntranceHolograms.EntryType.byId(tag.substring("Act0BattlefieldHologramEntry:".length()));
         }
      }

      return null;
   }

   public enum EntryType {
      BATTLEFIELD("battlefield", "§b§l打开大战场模式界面", "打开大战场模式界面", "aew1 ui");

      private final String id;
      private final String title;
      private final String plainTitle;
      private final String command;

      EntryType(String id, String title, String plainTitle, String command) {
         this.id = id;
         this.title = title;
         this.plainTitle = plainTitle;
         this.command = command;
      }

      public String id() {
         return this.id;
      }

      public String title() {
         return this.title;
      }

      public String plainTitle() {
         return this.plainTitle;
      }

      public String command() {
         return this.command;
      }

      public static BattlefieldEntranceHolograms.EntryType byId(String id) {
         String normalized = id.toLowerCase(Locale.ROOT);

         for (BattlefieldEntranceHolograms.EntryType type : values()) {
            if (type.id.equals(normalized)) {
               return type;
            }
         }

         return null;
      }
   }
}
