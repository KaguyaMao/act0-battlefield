package org.shee33.act0.battlefield.deployable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.shee33.act0.battlefield.core.SupplyRules;
import org.shee33.act0.battlefield.network.DeployableDto;

public final class DeployableService {
   public static final String ENTITY_TAG = "Act0BfDeployable";
   private static final String UNIQUE_KEY = "Act0BfDeployId";
   private static final String DUMMY_AMMO_KEY = "DummyAmmo";
   private static final String AMMO_CAP_KEY = "Act0AmmoCap";
   private static final String GUN_ID_KEY = "GunId";
   private static final int[] WEAPON_SLOTS = new int[]{0, 1};
   private static final float HEALTH_EPSILON = 0.05F;
   private final List<DeployableService.Entry> entries = new ArrayList<>();
   private final Map<UUID, Long> medicTriggeredAt = new HashMap<>();
   private final Map<UUID, DeployableService.HealSession> healing = new HashMap<>();

   public ItemEntity deploy(ServerLevel level, ServerPlayer owner, DeployableKind kind, ItemStack display, long now, int lifetimeTicks) {
      Vec3 look = owner.getLookAngle();
      Vec3 spawn = owner.getEyePosition().add(look.x * 0.4, -0.2, look.z * 0.4);
      ItemStack shown = display.copy();
      shown.getOrCreateTag().putUUID("Act0BfDeployId", UUID.randomUUID());
      ItemEntity entity = new ItemEntity(level, spawn.x, spawn.y, spawn.z, shown);
      entity.setDeltaMovement(look.x * 0.45, look.y * 0.45 + 0.16, look.z * 0.45);
      entity.setNeverPickUp();
      entity.setUnlimitedLifetime();
      entity.setInvulnerable(true);
      entity.addTag("Act0BfDeployable");
      level.addFreshEntity(entity);
      this.entries.add(new DeployableService.Entry(entity.getUUID(), kind, owner.getUUID(), owner.getGameProfile().getName(), now, lifetimeTicks));
      return entity;
   }

   public int countOwned(UUID ownerId, DeployableKind kind) {
      int n = 0;

      for (DeployableService.Entry e : this.entries) {
         if (e.kind == kind && e.ownerId.equals(ownerId)) {
            n++;
         }
      }

      return n;
   }

   public void tick(ServerLevel level, long now, BiPredicate<UUID, UUID> sameFaction, Predicate<UUID> isDowned) {
      Iterator<DeployableService.Entry> it = this.entries.iterator();

      while (it.hasNext()) {
         DeployableService.Entry entry = it.next();
         Entity entity = level.getEntity(entry.entityId);
         if (entity == null || !entity.isAlive()) {
            it.remove();
         } else if (SupplyRules.expired(now, entry.deployTick, entry.lifetimeTicks)) {
            entity.discard();
            it.remove();
         } else {
            entry.x = entity.getX();
            entry.y = entity.getY();
            entry.z = entity.getZ();
            this.serve(level, entry, now, sameFaction, isDowned);
         }
      }

      this.expireHealSessions(level, now);
   }

   private void serve(ServerLevel level, DeployableService.Entry entry, long now, BiPredicate<UUID, UUID> sameFaction, Predicate<UUID> isDowned) {
      double r = 3.0;
      AABB box = new AABB(entry.x - r, entry.y - r, entry.z - r, entry.x + r, entry.y + r, entry.z + r);

      for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, box)) {
         UUID id = player.getUUID();
         if (player.isAlive()
            && !player.isSpectator()
            && !isDowned.test(id)
            && sameFaction.test(entry.ownerId, id)
            && SupplyRules.inRange(player.getX() - entry.x, player.getY() - entry.y, player.getZ() - entry.z, r)) {
            if (entry.kind == DeployableKind.AMMO) {
               this.serveAmmo(entry, player, id);
            } else {
               this.serveMedic(entry, player, id, now);
            }
         }
      }
   }

   private void serveAmmo(DeployableService.Entry entry, ServerPlayer player, UUID id) {
      if (!entry.supplied.contains(id)) {
         if (refillWeapons(player) != 0) {
            entry.supplied.add(id);
            player.displayClientMessage(Component.literal("§e由 " + entry.ownerName + " §e提供了弹药补给"), true);
            player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7F, 1.4F);
         }
      }
   }

   private static int refillWeapons(ServerPlayer player) {
      int refilled = 0;

      for (int slot : WEAPON_SLOTS) {
         ItemStack stack = player.getInventory().getItem(slot);
         if (!stack.isEmpty() && stack.hasTag() && stack.getTag().contains("GunId")) {
            CompoundTag tag = stack.getOrCreateTag();
            int current = tag.getInt("DummyAmmo");
            int next = SupplyRules.refilledAmmo(current, tag.getInt("Act0AmmoCap"), 60);
            if (next != current) {
               tag.putInt("DummyAmmo", next);
               refilled++;
            }
         }
      }

      if (refilled > 0) {
         player.getInventory().setChanged();
      }

      return refilled;
   }

   private void serveMedic(DeployableService.Entry entry, ServerPlayer player, UUID id, long now) {
      if (!this.healing.containsKey(id)) {
         Long last = this.medicTriggeredAt.get(id);
         if (last == null || !SupplyRules.onRetriggerCooldown(now, last, 200)) {
            if (!(player.getHealth() >= player.getMaxHealth() - 0.05F)) {
               this.medicTriggeredAt.put(id, now);
               this.healing.put(id, new DeployableService.HealSession(now));
               player.displayClientMessage(Component.literal("§a由 " + entry.ownerName + " §a提供了医疗补给"), true);
            }
         }
      }
   }

   private void expireHealSessions(ServerLevel level, long now) {
      Iterator<Map.Entry<UUID, DeployableService.HealSession>> it = this.healing.entrySet().iterator();

      while (it.hasNext()) {
         Map.Entry<UUID, DeployableService.HealSession> e = it.next();
         ServerPlayer player = level.getServer().getPlayerList().getPlayer(e.getKey());
         DeployableService.HealSession session = e.getValue();
         if (player != null && player.isAlive() && !player.isSpectator()) {
            long elapsed = now - session.startTick;
            SupplyRules.HealPhase phase = SupplyRules.healPhase(elapsed, 30, 60);
            if (phase != SupplyRules.HealPhase.DELAY) {
               if (phase == SupplyRules.HealPhase.DONE) {
                  if (session.healingBegun && !damaged(player, session)) {
                     player.setHealth(player.getMaxHealth());
                  }

                  it.remove();
               } else {
                  if (!session.healingBegun) {
                     session.healingBegun = true;
                     session.healFrom = player.getHealth();
                     session.lastSetHealth = session.healFrom;
                  } else if (damaged(player, session)) {
                     player.displayClientMessage(Component.literal("§c治疗被中断"), true);
                     it.remove();
                     continue;
                  }

                  float target = SupplyRules.healthAt(session.healFrom, player.getMaxHealth(), SupplyRules.healProgress(elapsed, 30, 60));
                  if (target > player.getHealth()) {
                     player.setHealth(target);
                  }

                  session.lastSetHealth = player.getHealth();
               }
            }
         } else {
            it.remove();
         }
      }
   }

   private static boolean damaged(ServerPlayer player, DeployableService.HealSession session) {
      return SupplyRules.damagedDuringHeal(player.getHealth(), session.lastSetHealth, 0.05F);
   }

   public List<DeployableDto> snapshotFor(long now, Predicate<UUID> ownerVisible) {
      List<DeployableDto> out = new ArrayList<>(this.entries.size());

      for (DeployableService.Entry e : this.entries) {
         if (ownerVisible.test(e.ownerId)) {
            out.add(new DeployableDto(e.kind.ordinal(), e.x, e.y, e.z, SupplyRules.remainingTicks(now, e.deployTick, 600)));
         }
      }

      return out;
   }

   public boolean isEmpty() {
      return this.entries.isEmpty();
   }

   public void clearAll(ServerLevel level) {
      for (DeployableService.Entry e : this.entries) {
         Entity entity = level.getEntity(e.entityId);
         if (entity != null) {
            entity.discard();
         }
      }

      this.entries.clear();
      this.medicTriggeredAt.clear();
      this.healing.clear();

      for (ItemEntity stray : level.getEntities(EntityTypeTest.forClass(ItemEntity.class), entityx -> entityx.getTags().contains("Act0BfDeployable"))) {
         stray.discard();
      }
   }

   private static final class Entry {
      final UUID entityId;
      final DeployableKind kind;
      final UUID ownerId;
      final String ownerName;
      final long deployTick;
      final int lifetimeTicks;
      final Set<UUID> supplied = new HashSet<>();
      double x;
      double y;
      double z;

      Entry(UUID entityId, DeployableKind kind, UUID ownerId, String ownerName, long deployTick, int lifetimeTicks) {
         this.entityId = entityId;
         this.kind = kind;
         this.ownerId = ownerId;
         this.ownerName = ownerName;
         this.deployTick = deployTick;
         this.lifetimeTicks = lifetimeTicks;
      }
   }

   private static final class HealSession {
      final long startTick;
      boolean healingBegun;
      float healFrom;
      float lastSetHealth;

      HealSession(long startTick) {
         this.startTick = startTick;
      }
   }
}
