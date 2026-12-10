package org.shee33.act0.battlefield.network;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Formation editor list view, sent after every editor action.
 *
 * @param openScreen   true asks the client to open the editor list (the command was used)
 * @param formations   loaded formations, sorted by id
 * @param rejected     files that failed to load, with their problems
 * @param arenaKeys    map keys the server knows, for the "maps" chooser
 * @param directory    config directory, shown so admins know where files live
 * @param resultOk     outcome of the last action; ignored when {@code resultMessage} is blank
 * @param resultMessage short outcome text, blank when there is nothing to report
 * @param problems     validation problems of a refused save
 */
public record FormationEditorStateDto(
   boolean openScreen,
   List<Entry> formations,
   List<Rejected> rejected,
   List<String> arenaKeys,
   String directory,
   boolean resultOk,
   String resultMessage,
   List<String> problems
) {
   private static final int MAX_ENTRIES = 512;
   private static final int MAX_PROBLEMS = 128;
   private static final int MAX_MAPS = 256;

   public record Entry(String id, String name, String factionId, int color, int classCount, List<String> maps, List<String> sides) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id);
         buf.writeUtf(this.name);
         buf.writeUtf(this.factionId);
         buf.writeInt(this.color);
         buf.writeVarInt(this.classCount);
         NetLists.write(buf, this.maps, (value, out) -> out.writeUtf(value));
         NetLists.write(buf, this.sides, (value, out) -> out.writeUtf(value));
      }

      static Entry decode(FriendlyByteBuf buf) {
         return new Entry(
            buf.readUtf(),
            buf.readUtf(),
            buf.readUtf(),
            buf.readInt(),
            buf.readVarInt(),
            NetLists.read(buf, MAX_MAPS, FriendlyByteBuf::readUtf),
            NetLists.read(buf, 2, FriendlyByteBuf::readUtf)
         );
      }
   }

   public record Rejected(String id, List<String> problems) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id);
         NetLists.write(buf, this.problems, (value, out) -> out.writeUtf(value));
      }

      static Rejected decode(FriendlyByteBuf buf) {
         return new Rejected(buf.readUtf(), NetLists.read(buf, MAX_PROBLEMS, FriendlyByteBuf::readUtf));
      }
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.openScreen);
      NetLists.write(buf, this.formations, Entry::encode);
      NetLists.write(buf, this.rejected, Rejected::encode);
      NetLists.write(buf, this.arenaKeys, (value, out) -> out.writeUtf(value));
      buf.writeUtf(this.directory);
      buf.writeBoolean(this.resultOk);
      buf.writeUtf(this.resultMessage);
      NetLists.write(buf, this.problems, (value, out) -> out.writeUtf(value));
   }

   public static FormationEditorStateDto decode(FriendlyByteBuf buf) {
      return new FormationEditorStateDto(
         buf.readBoolean(),
         NetLists.read(buf, MAX_ENTRIES, Entry::decode),
         NetLists.read(buf, MAX_ENTRIES, Rejected::decode),
         NetLists.read(buf, MAX_MAPS, FriendlyByteBuf::readUtf),
         buf.readUtf(),
         buf.readBoolean(),
         buf.readUtf(),
         NetLists.read(buf, MAX_PROBLEMS, FriendlyByteBuf::readUtf)
      );
   }
}
