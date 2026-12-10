package org.shee33.act0.battlefield.client;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.shee33.act0.battlefield.client.screen.editor.FormationEditorListScreen;
import org.shee33.act0.battlefield.client.screen.editor.FormationEditorScreen;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationDraft;
import org.shee33.act0.battlefield.formation.FormationException;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.ChunkedText;
import org.shee33.act0.battlefield.network.FormationEditorActionPacket;
import org.shee33.act0.battlefield.network.FormationEditorChunk;
import org.shee33.act0.battlefield.network.FormationEditorStateDto;
import org.shee33.act0.battlefield.network.FormationEditorUploadPacket;
import org.slf4j.Logger;

/**
 * Client end of the formation editor: keeps the last list snapshot, reassembles formations sent
 * for editing, and uploads saves in chunks. Screens read state from here.
 */
public final class ClientFormationEditor {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final AtomicInteger NEXT_UPLOAD = new AtomicInteger(1);
   @Nullable
   private static FormationEditorStateDto state;
   @Nullable
   private static ChunkedText.Assembler download;
   /** Source id → new id of a requested copy; the next download of that source opens as new. */
   @Nullable
   private static String copySource;
   @Nullable
   private static String copyTarget;

   private ClientFormationEditor() {
   }

   @Nullable
   public static FormationEditorStateDto state() {
      return state;
   }

   public static void acceptState(FormationEditorStateDto dto) {
      state = dto;
      Minecraft mc = Minecraft.getInstance();
      if (dto.openScreen() && !(mc.screen instanceof FormationEditorListScreen) && !(mc.screen instanceof FormationEditorScreen)) {
         mc.setScreen(new FormationEditorListScreen());
         return;
      }

      if (mc.screen instanceof FormationEditorScreen editor) {
         editor.onServerState(dto);
      } else if (mc.screen instanceof FormationEditorListScreen list) {
         list.onServerState(dto);
      }
   }

   public static void acceptDocChunk(FormationEditorChunk chunk) {
      try {
         if (chunk.index() == 0) {
            download = new ChunkedText.Assembler(chunk.transferId(), chunk.total());
         } else if (download == null) {
            return;
         }

         String json = download.accept(chunk.transferId(), chunk.index(), chunk.total(), chunk.data());
         if (json == null) {
            return;
         }

         download = null;
         FormationDef def = FormationJson.parse(chunk.formationId(), json);
         FormationDraft draft = FormationDraft.from(def);
         boolean createNew = false;
         if (def.id().equals(copySource) && copyTarget != null) {
            draft.id = copyTarget;
            draft.name = FormationDef.cut(def.name() + " 副本", FormationDef.MAX_NAME_LENGTH);
            createNew = true;
         }

         copySource = null;
         copyTarget = null;
         Minecraft mc = Minecraft.getInstance();
         Screen parent = mc.screen instanceof FormationEditorListScreen ? mc.screen : new FormationEditorListScreen();
         mc.setScreen(new FormationEditorScreen(parent, draft, createNew));
      } catch (IllegalArgumentException | FormationException e) {
         download = null;
         LOGGER.warn("[ACT0 编制] 编辑器收到的编制无法打开：{}", e.getMessage());
      }
   }

   /** Loads {@code sourceId} and opens it as a new formation named {@code newId}. */
   public static void requestCopy(String sourceId, String newId) {
      copySource = sourceId;
      copyTarget = newId;
      request(FormationEditorActionPacket.Action.LOAD, sourceId, "");
   }

   public static void request(FormationEditorActionPacket.Action action, String formationId, String argument) {
      BattlefieldNetwork.CHANNEL.sendToServer(new FormationEditorActionPacket(action, formationId, argument));
   }

   /** Writes the draft as JSON and uploads it; the server answers with a state packet. */
   public static void upload(FormationDraft draft, boolean createNew) {
      String json = FormationJson.write(draft.toDef());
      List<byte[]> chunks = ChunkedText.split(json);
      int transferId = NEXT_UPLOAD.getAndIncrement();
      for (int i = 0; i < chunks.size(); i++) {
         FormationEditorChunk chunk = new FormationEditorChunk(transferId, draft.id, createNew, i, chunks.size(), chunks.get(i));
         BattlefieldNetwork.CHANNEL.sendToServer(new FormationEditorUploadPacket(chunk));
      }
   }

   public static void clear() {
      state = null;
      download = null;
   }
}
