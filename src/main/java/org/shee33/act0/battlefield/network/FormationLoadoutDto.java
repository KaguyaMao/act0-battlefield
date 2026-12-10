package org.shee33.act0.battlefield.network;

import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Everything the BF4-style deploy class list and the customize screen need for the viewer's
 * formation: every class with live head-counts, and every slot pool with the viewer's effective pick.
 *
 * @param active          false = no formation for the viewer (legacy presets apply)
 * @param selectedClassId class the viewer will deploy as
 * @param classes         classes in formation order
 */
public record FormationLoadoutDto(boolean active, String formationId, String formationName, int color, String selectedClassId, List<ClassView> classes) {
   private static final int MAX_CLASSES = 32;
   private static final int MAX_SLOTS = 8;
   private static final int MAX_OPTIONS = 128;

   public static FormationLoadoutDto inactive() {
      return new FormationLoadoutDto(false, "", "", 0, "", List.of());
   }

   /**
    * @param sideCount  players of the viewer's side currently in this class (including the viewer)
    * @param squadCount same inside the viewer's squad
    * @param selectable whether the viewer may switch to it now
    * @param reason     why not, when not selectable
    * @param armor      helmet, chest, legs, boots item ids (blank = none)
    */
   public record ClassView(
      String id,
      String name,
      String description,
      String role,
      String icon,
      int maxPlayers,
      int maxPerSquad,
      int sideCount,
      int squadCount,
      boolean selectable,
      String reason,
      List<String> armor,
      List<SlotView> slots
   ) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id);
         buf.writeUtf(this.name);
         buf.writeUtf(this.description);
         buf.writeUtf(this.role);
         buf.writeUtf(this.icon);
         buf.writeVarInt(this.maxPlayers);
         buf.writeVarInt(this.maxPerSquad);
         buf.writeVarInt(this.sideCount);
         buf.writeVarInt(this.squadCount);
         buf.writeBoolean(this.selectable);
         buf.writeUtf(this.reason);
         NetLists.write(buf, this.armor, (value, out) -> out.writeUtf(value));
         NetLists.write(buf, this.slots, SlotView::encode);
      }

      static ClassView decode(FriendlyByteBuf buf) {
         return new ClassView(
            buf.readUtf(),
            buf.readUtf(),
            buf.readUtf(),
            buf.readUtf(),
            buf.readUtf(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readVarInt(),
            buf.readBoolean(),
            buf.readUtf(),
            NetLists.read(buf, 4, FriendlyByteBuf::readUtf),
            NetLists.read(buf, MAX_SLOTS, SlotView::decode)
         );
      }
   }

   /**
    * @param slotId       {@code LoadoutSlot} id
    * @param optional     the player may leave it empty
    * @param pickedId     option the viewer will receive; blank = empty slot
    * @param options      pool in display order
    */
   public record SlotView(String slotId, boolean optional, String pickedId, List<OptionView> options) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.slotId);
         buf.writeBoolean(this.optional);
         buf.writeUtf(this.pickedId);
         NetLists.write(buf, this.options, OptionView::encode);
      }

      static SlotView decode(FriendlyByteBuf buf) {
         return new SlotView(buf.readUtf(), buf.readBoolean(), buf.readUtf(), NetLists.read(buf, MAX_OPTIONS, OptionView::decode));
      }
   }

   /** One pickable item; {@code nbt} lets the client render guns with their attachments. */
   public record OptionView(String id, String itemId, String label, int ammo, int count, String nbt) {
      void encode(FriendlyByteBuf buf) {
         buf.writeUtf(this.id);
         buf.writeUtf(this.itemId);
         buf.writeUtf(this.label);
         buf.writeVarInt(this.ammo);
         buf.writeVarInt(this.count);
         buf.writeUtf(this.nbt, NetLists.MAX_SNBT_CHARS);
      }

      static OptionView decode(FriendlyByteBuf buf) {
         return new OptionView(buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(NetLists.MAX_SNBT_CHARS));
      }
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.active);
      buf.writeUtf(this.formationId);
      buf.writeUtf(this.formationName);
      buf.writeInt(this.color);
      buf.writeUtf(this.selectedClassId);
      NetLists.write(buf, this.classes, ClassView::encode);
   }

   public static FormationLoadoutDto decode(FriendlyByteBuf buf) {
      return new FormationLoadoutDto(
         buf.readBoolean(), buf.readUtf(), buf.readUtf(), buf.readInt(), buf.readUtf(), NetLists.read(buf, MAX_CLASSES, ClassView::decode)
      );
   }
}
