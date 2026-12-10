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
      ServerLevel level = player.m_284548_();
      ArmorStand stand = new ArmorStand(level, player.m_20185_(), player.m_20186_(), player.m_20189_());
      stand.m_146922_(player.m_146908_());
      stand.m_6593_(Component.m_237113_(type.title()));
      stand.m_20340_(true);
      stand.m_6842_(true);
      stand.m_20331_(true);
      stand.m_20242_(true);
      stand.m_20225_(true);
      stand.m_31678_(true);
      stand.m_20049_("Act0BattlefieldHologramEntry");
      stand.m_20049_("Act0BattlefieldHologramEntry:" + type.id());
      level.m_7967_(stand);
      spawnHitbox(level, player.m_20185_(), player.m_20186_(), player.m_20189_(), type);
      player.m_213846_(Component.m_237113_("§a已创建悬空字入口：§f" + type.plainTitle() + " §7→ §e/" + type.command()));
      return 1;
   }

   public static int createAll(ServerPlayer player) {
      ServerLevel level = player.m_284548_();
      double baseX = player.m_20185_();
      double baseY = player.m_20186_();
      double baseZ = player.m_20189_();
      float yaw = player.m_146908_();
      int created = 0;

      for (BattlefieldEntranceHolograms.EntryType type : BattlefieldEntranceHolograms.EntryType.values()) {
         double offset = created * 0.55;
         ArmorStand stand = new ArmorStand(level, baseX, baseY + offset, baseZ);
         stand.m_146922_(yaw);
         stand.m_6593_(Component.m_237113_(type.title()));
         stand.m_20340_(true);
         stand.m_6842_(true);
         stand.m_20331_(true);
         stand.m_20242_(true);
         stand.m_20225_(true);
         stand.m_31678_(true);
         stand.m_20049_("Act0BattlefieldHologramEntry");
         stand.m_20049_("Act0BattlefieldHologramEntry:" + type.id());
         level.m_7967_(stand);
         spawnHitbox(level, baseX, baseY + offset, baseZ, type);
         created++;
      }

      player.m_213846_(Component.m_237113_("§a已创建 §e" + created + " §a个 ACT0 悬空字入口。"));
      return created;
   }

   private static void spawnHitbox(ServerLevel level, double x, double y, double z, BattlefieldEntranceHolograms.EntryType type) {
      Interaction hitbox = new Interaction(EntityType.f_271243_, level);
      hitbox.m_6034_(x, y + 1.05, z);
      CompoundTag tag = new CompoundTag();
      hitbox.m_20240_(tag);
      tag.m_128350_("width", 3.8F);
      tag.m_128350_("height", 1.15F);
      tag.m_128379_("response", true);
      hitbox.m_20258_(tag);
      hitbox.m_20049_("Act0BattlefieldHologramEntry");
      hitbox.m_20049_("Act0BattlefieldHologramEntry:" + type.id());
      level.m_7967_(hitbox);
   }

   public static int clear(ServerPlayer player, double radius) {
      ServerLevel level = player.m_284548_();
      AABB box = player.m_20191_().m_82400_(radius);
      int[] removed = new int[]{0};

      for (ArmorStand stand : level.m_6443_(ArmorStand.class, box, entity -> entity.m_19880_().contains("Act0BattlefieldHologramEntry"))) {
         stand.m_146870_();
         removed[0]++;
      }

      for (Interaction hitbox : level.m_6443_(Interaction.class, box, entity -> entity.m_19880_().contains("Act0BattlefieldHologramEntry"))) {
         hitbox.m_146870_();
         removed[0]++;
      }

      player.m_213846_(Component.m_237113_("§a已清理附近 ACT0 悬空字入口 §e" + removed[0] + " §a个。"));
      return removed[0];
   }

   @SubscribeEvent
   public void onEntityInteract(EntityInteract event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BattlefieldEntranceHolograms.EntryType type = entryType(event.getTarget());
         if (type != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player.f_8924_.m_129892_().m_230957_(player.m_20203_(), "/" + type.command());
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
            player.f_8924_.m_129892_().m_230957_(player.m_20203_(), "/" + type.command());
         }
      }
   }

   private static BattlefieldEntranceHolograms.EntryType entryType(Entity entity) {
      if (!(entity instanceof ArmorStand) && !(entity instanceof Interaction)) {
         return null;
      }

      if (!entity.m_19880_().contains("Act0BattlefieldHologramEntry")) {
         return null;
      }

      for (String tag : entity.m_19880_()) {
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
