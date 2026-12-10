package org.shee33.act0.battlefield.editor;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.shee33.act0.battlefield.core.Faction;
import org.shee33.act0.battlefield.core.SoldierClass;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.data.ArenaKey;
import org.shee33.act0.battlefield.data.BattlefieldData;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationException;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.formation.FormationRegistry;
import org.shee33.act0.battlefield.formation.LegacyPresetMigration;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ChunkedText;
import org.shee33.act0.battlefield.network.FormationEditorActionPacket;
import org.shee33.act0.battlefield.network.FormationEditorChunk;
import org.shee33.act0.battlefield.network.FormationEditorStateDto;
import org.slf4j.Logger;

/**
 * Server side of the graphical formation editor: list, load, save (chunked upload), delete,
 * reload and legacy import. Every entry point checks operator permission (level 2), the same
 * level as {@code /aew1 formation}.
 *
 * <p>Saves go through {@link FormationRegistry#save}, which validates the whole formation; a
 * refused save reports every problem back. Running matches keep the formation they started with.
 *
 * <p>Thread model: server thread only.
 */
public final class FormationEditorService {
   public static final int PERMISSION_LEVEL = 2;
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final AtomicInteger NEXT_TRANSFER = new AtomicInteger(1);
   /** One upload in progress per editor (a new first chunk replaces an abandoned one). */
   private static final Map<UUID, Upload> UPLOADS = new HashMap<>();

   private FormationEditorService() {
   }

   private record Upload(ChunkedText.Assembler assembler, String formationId, boolean createNew) {
   }

   /** Outcome of an editor or command action. */
   public record Outcome(boolean ok, String message, List<String> problems) {
      static Outcome ok(String message) {
         return new Outcome(true, message, List.of());
      }

      static Outcome failed(String message) {
         return new Outcome(false, message, List.of());
      }
   }

   /** {@code /aew1 formation editor}: sends the list and opens the editor screen. */
   public static void open(ServerPlayer player) {
      sendState(player, true, null);
   }

   public static void handleAction(ServerPlayer player, FormationEditorActionPacket.Action action, String formationId, String argument) {
      if (!player.hasPermissions(PERMISSION_LEVEL)) {
         return;
      }

      FormationRegistry registry = FormationRegistry.get();
      if (registry == null) {
         sendState(player, false, Outcome.failed("编制库尚未加载"));
         return;
      }

      switch (action) {
         case LIST -> sendState(player, false, null);
         case LOAD -> load(player, registry, formationId);
         case DELETE -> sendState(player, false, delete(registry, formationId));
         case RELOAD -> {
            registry.reload();
            sendState(player, false, Outcome.ok("已重载：" + registry.all().size() + " 个可用，" + registry.rejected().size() + " 个拒载"));
         }
         case IMPORT_LEGACY -> sendState(player, false, importLegacy(player.serverLevel(), argument, formationId));
      }
   }

   private static void load(ServerPlayer player, FormationRegistry registry, String formationId) {
      FormationDef def = registry.byId(formationId);
      if (def == null) {
         sendState(player, false, Outcome.failed("没有编制 " + formationId));
         return;
      }

      List<byte[]> chunks = ChunkedText.split(FormationJson.write(def));
      int transferId = NEXT_TRANSFER.getAndIncrement();
      for (int i = 0; i < chunks.size(); i++) {
         BattlefieldNetwork.sendFormationEditorDoc(player, new FormationEditorChunk(transferId, def.id(), false, i, chunks.size(), chunks.get(i)));
      }
   }

   public static Outcome delete(FormationRegistry registry, String formationId) {
      try {
         if (!registry.delete(formationId)) {
            return Outcome.failed("没有编制 " + formationId);
         }
      } catch (IOException | IllegalArgumentException e) {
         return Outcome.failed("删除失败：" + e.getMessage());
      }

      return Outcome.ok("已删除 " + formationId + "（文件移入 .trash）");
   }

   /**
    * Converts the level's presets of one side into a new formation file (one class per legacy
    * class, every preset's items offered as options). Refuses to overwrite an existing id.
    *
    * @param sideName ALPHA or BRAVO (case-insensitive)
    */
   public static Outcome importLegacy(ServerLevel level, String sideName, String rawId) {
      FormationRegistry registry = FormationRegistry.get();
      if (registry == null) {
         return Outcome.failed("编制库尚未加载");
      }

      Faction faction;
      try {
         faction = Faction.valueOf(sideName.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException e) {
         return Outcome.failed("阵营无效，应为 ALPHA 或 BRAVO");
      }

      String id = rawId.toLowerCase(Locale.ROOT);
      if (registry.byId(id) != null) {
         return Outcome.failed("编制 " + id + " 已存在，请换一个 id");
      }

      BattlefieldData data = BattlefieldData.get(level);
      Map<SoldierClass, List<LoadoutPresetDef>> presets = new EnumMap<>(SoldierClass.class);
      for (SoldierClass soldierClass : SoldierClass.values()) {
         presets.put(soldierClass, data.presetsFor(faction, soldierClass));
      }

      FormationDef def = LegacyPresetMigration.migrate(id, data.factionNames().name(faction), faction, ArenaKey.of(level), presets);
      if (def == null) {
         return Outcome.failed("本地图该阵营没有任何旧配装可导入");
      }

      try {
         registry.save(def);
      } catch (FormationException e) {
         return new Outcome(false, "导入的编制未通过校验", e.problems());
      } catch (IOException e) {
         return Outcome.failed("写入失败：" + e.getMessage());
      }

      return Outcome.ok("已导入为编制 " + id + "（" + def.classes().size() + " 个兵种）");
   }

   public static void handleUploadChunk(ServerPlayer player, FormationEditorChunk chunk) {
      if (!player.hasPermissions(PERMISSION_LEVEL)) {
         return;
      }

      UUID id = player.getUUID();
      Upload upload = UPLOADS.get(id);
      String json;
      try {
         if (chunk.index() == 0) {
            upload = new Upload(new ChunkedText.Assembler(chunk.transferId(), chunk.total()), chunk.formationId(), chunk.createNew());
            UPLOADS.put(id, upload);
         } else if (upload == null || !upload.formationId().equals(chunk.formationId())) {
            throw new IllegalArgumentException("chunk without a started upload");
         }

         json = upload.assembler().accept(chunk.transferId(), chunk.index(), chunk.total(), chunk.data());
      } catch (IllegalArgumentException e) {
         UPLOADS.remove(id);
         LOGGER.warn("[ACT0 编制] {} 的编辑器上传无效：{}", player.getGameProfile().getName(), e.getMessage());
         sendState(player, false, Outcome.failed("上传数据无效，请重试"));
         return;
      }

      if (json == null) {
         return;
      }

      UPLOADS.remove(id);
      sendState(player, false, save(upload.formationId(), upload.createNew(), json, player.getGameProfile().getName()));
   }

   private static Outcome save(String formationId, boolean createNew, String json, String editorName) {
      FormationRegistry registry = FormationRegistry.get();
      if (registry == null) {
         return Outcome.failed("编制库尚未加载");
      }

      if (createNew && registry.byId(formationId) != null) {
         return Outcome.failed("编制 " + formationId + " 已存在，请换一个 id");
      }

      FormationDef def;
      try {
         def = FormationJson.parse(formationId, json);
         registry.save(def);
      } catch (FormationException e) {
         return new Outcome(false, "未保存：有 " + e.problems().size() + " 个问题", e.problems());
      } catch (IOException e) {
         return Outcome.failed("写入失败：" + e.getMessage());
      }

      LOGGER.info("[ACT0 编制] {} 保存了编制 {}", editorName, def.id());
      return Outcome.ok("已保存 " + def.id() + "，下一局起生效");
   }

   /** A player left: drop their half-finished upload. */
   public static void forget(UUID playerId) {
      UPLOADS.remove(playerId);
   }

   private static void sendState(ServerPlayer player, boolean openScreen, Outcome outcome) {
      FormationRegistry registry = FormationRegistry.get();
      List<FormationEditorStateDto.Entry> entries = new ArrayList<>();
      List<FormationEditorStateDto.Rejected> rejected = new ArrayList<>();
      String directory = "";
      if (registry != null) {
         directory = registry.directory().toString();
         for (FormationDef def : registry.all()) {
            List<String> sides = def.sides().stream().map(Enum::name).toList();
            entries.add(new FormationEditorStateDto.Entry(def.id(), def.name(), def.factionId(), def.color(), def.classes().size(), List.copyOf(def.maps()), sides));
         }

         for (Map.Entry<String, List<String>> entry : registry.rejected().entrySet()) {
            rejected.add(new FormationEditorStateDto.Rejected(entry.getKey(), limit(entry.getValue())));
         }
      }

      boolean ok = outcome == null || outcome.ok();
      String message = outcome == null ? "" : outcome.message();
      List<String> problems = outcome == null ? List.of() : limit(outcome.problems());
      List<String> arenaKeys = ArenaKey.knownNames(player.server);
      BattlefieldNetwork.sendFormationEditorState(player, new FormationEditorStateDto(openScreen, entries, rejected, arenaKeys, directory, ok, message, problems));
   }

   /** The state packet carries at most 128 problems per list; the rest are summarized. */
   private static List<String> limit(List<String> problems) {
      if (problems.size() <= 128) {
         return problems;
      }

      List<String> limited = new ArrayList<>(problems.subList(0, 127));
      limited.add("……另有 " + (problems.size() - 127) + " 个问题");
      return limited;
   }
}
