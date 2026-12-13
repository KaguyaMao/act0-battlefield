package org.shee33.act0.battlefield.match;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Per-viewer outline glow (teammates, spotted enemies) without touching the target's real flag.
 *
 * <p>The glow is a {@code ClientboundSetEntityDataPacket} with the target's shared-flags byte
 * plus the glowing bit, sent to one viewer only. Vanilla re-sends the real byte to every tracker
 * whenever it changes (sprint, sneak, swim, fire), and on every new tracking pairing, which clears
 * the faked bit. This class therefore remembers who is shown what and re-asserts the glow:
 * <ul>
 *   <li>at the end of each server tick, for targets whose real byte changed this tick (vanilla
 *       sends its update inside the tick, before {@code ServerTickEvent} END, so ours follows it
 *       on the same connection);</li>
 *   <li>when a viewer starts tracking a target (after vanilla's pairing data).</li>
 * </ul>
 *
 * <p>Server thread only. Register on the Forge event bus.
 */
public final class GlowSync {
   public static final GlowSync INSTANCE = new GlowSync();

   /** Entity data slot 0: the shared flags byte (see {@code Entity.DATA_SHARED_FLAGS_ID}). */
   private static final EntityDataAccessor<Byte> SHARED_FLAGS = new EntityDataAccessor<>(0, EntityDataSerializers.BYTE);
   private static final int FLAG_GLOWING = 6;

   /** Viewer → target entity id → target, for every glow this class currently shows. */
   private static final Map<UUID, Map<Integer, Entity>> SHOWN = new HashMap<>();
   /** Target entity id → its real flags byte when last checked. */
   private static final Map<Integer, Byte> LAST_FLAGS = new HashMap<>();

   private GlowSync() {
   }

   public static void showGlowTo(ServerPlayer viewer, Entity target) {
      if (viewer == null || target == null) {
         return;
      }

      SHOWN.computeIfAbsent(viewer.getUUID(), ignored -> new HashMap<>()).put(target.getId(), target);
      LAST_FLAGS.put(target.getId(), realFlags(target));
      send(viewer, target, true);
   }

   public static void hideGlowFrom(ServerPlayer viewer, Entity target) {
      if (viewer == null || target == null) {
         return;
      }

      Map<Integer, Entity> shown = SHOWN.get(viewer.getUUID());
      if (shown != null) {
         shown.remove(target.getId());
         if (shown.isEmpty()) {
            SHOWN.remove(viewer.getUUID());
         }
      }

      send(viewer, target, false);
   }

   public static boolean isShown(ServerPlayer viewer, Entity target) {
      Map<Integer, Entity> shown = viewer == null || target == null ? null : SHOWN.get(viewer.getUUID());
      return shown != null && shown.get(target.getId()) == target;
   }

   @SubscribeEvent
   public void onServerTick(TickEvent.ServerTickEvent event) {
      if (event.phase == TickEvent.Phase.END && !SHOWN.isEmpty()) {
         refresh(event.getServer());
      }
   }

   @SubscribeEvent
   public void onStartTracking(PlayerEvent.StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer viewer && isShown(viewer, event.getTarget())) {
         send(viewer, event.getTarget(), true);
      }
   }

   @SubscribeEvent
   public void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
      SHOWN.remove(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public void onServerStopped(ServerStoppedEvent event) {
      SHOWN.clear();
      LAST_FLAGS.clear();
   }

   /** Re-sends the glow for targets whose real flags changed; drops removed targets and offline viewers. */
   private static void refresh(MinecraftServer server) {
      Set<Integer> changed = new HashSet<>();
      Set<Integer> live = new HashSet<>();
      Iterator<Map.Entry<UUID, Map<Integer, Entity>>> viewers = SHOWN.entrySet().iterator();
      while (viewers.hasNext()) {
         Map.Entry<UUID, Map<Integer, Entity>> entry = viewers.next();
         if (server.getPlayerList().getPlayer(entry.getKey()) == null) {
            viewers.remove();
            continue;
         }

         entry.getValue().values().removeIf(Entity::isRemoved);
         if (entry.getValue().isEmpty()) {
            viewers.remove();
            continue;
         }

         for (Entity target : entry.getValue().values()) {
            int id = target.getId();
            if (live.add(id)) {
               byte flags = realFlags(target);
               Byte last = LAST_FLAGS.put(id, flags);
               if (last == null || last != flags) {
                  changed.add(id);
               }
            }
         }
      }

      LAST_FLAGS.keySet().retainAll(live);
      if (changed.isEmpty()) {
         return;
      }

      for (Map.Entry<UUID, Map<Integer, Entity>> entry : SHOWN.entrySet()) {
         ServerPlayer viewer = server.getPlayerList().getPlayer(entry.getKey());
         for (Entity target : entry.getValue().values()) {
            if (changed.contains(target.getId())) {
               send(viewer, target, true);
            }
         }
      }
   }

   private static void send(ServerPlayer viewer, Entity target, boolean glow) {
      byte flags = realFlags(target);
      boolean on = glow || target.hasGlowingTag();
      flags = on ? (byte)(flags | 1 << FLAG_GLOWING) : (byte)(flags & ~(1 << FLAG_GLOWING));
      DataValue<Byte> value = DataValue.create(SHARED_FLAGS, flags);
      viewer.connection.send(new ClientboundSetEntityDataPacket(target.getId(), List.of(value)));
   }

   /** The byte vanilla would send now: fire, sneak key, sprint, swim, invisible, real glow, elytra. */
   private static byte realFlags(Entity target) {
      return target.getEntityData().get(SHARED_FLAGS);
   }
}
