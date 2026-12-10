package org.shee33.act0.battlefield.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import org.shee33.act0.battlefield.formation.FormationClassDef;
import org.shee33.act0.battlefield.formation.FormationDef;

/** A formation as shown on a vote or reveal card. */
public record FormationCardDto(
   String id,
   String name,
   String shortName,
   String description,
   String factionId,
   int color,
   String icon,
   String image,
   List<ClassBrief> classes
) {
   private static final int MAX_CLASSES = 32;

   /** Class line on a card: name, role icon and caps. */
   public record ClassBrief(String id, String name, String icon, int maxPlayers, int maxPerSquad) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id);
         buf.writeUtf(this.name);
         buf.writeUtf(this.icon);
         buf.writeVarInt(this.maxPlayers);
         buf.writeVarInt(this.maxPerSquad);
      }

      static ClassBrief decode(FriendlyByteBuf buf) {
         return new ClassBrief(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt());
      }
   }

   public static FormationCardDto of(FormationDef def) {
      List<ClassBrief> classes = new ArrayList<>(def.classes().size());
      for (FormationClassDef classDef : def.classes()) {
         classes.add(new ClassBrief(classDef.id(), classDef.name(), classDef.effectiveIcon(), classDef.maxPlayers(), classDef.maxPerSquad()));
      }

      return new FormationCardDto(def.id(), def.name(), def.shortName(), def.description(), def.factionId(), def.color(), def.icon(), def.image(), classes);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeUtf(this.id);
      buf.writeUtf(this.name);
      buf.writeUtf(this.shortName);
      buf.writeUtf(this.description);
      buf.writeUtf(this.factionId);
      buf.writeInt(this.color);
      buf.writeUtf(this.icon);
      buf.writeUtf(this.image);
      NetLists.write(buf, this.classes, ClassBrief::encode);
   }

   public static FormationCardDto decode(FriendlyByteBuf buf) {
      return new FormationCardDto(
         buf.readUtf(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readUtf(),
         buf.readInt(),
         buf.readUtf(),
         buf.readUtf(),
         NetLists.read(buf, MAX_CLASSES, ClassBrief::decode)
      );
   }
}
