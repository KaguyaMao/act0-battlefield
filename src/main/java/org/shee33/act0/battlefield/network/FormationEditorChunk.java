package org.shee33.act0.battlefield.network;

import net.minecraft.network.FriendlyByteBuf;

/**
 * One piece of a formation JSON transfer ({@link ChunkedText}), used in both directions.
 *
 * @param transferId sender-chosen id shared by all chunks of one transfer
 * @param formationId the formation the JSON is for
 * @param createNew   upload only: refuse if a formation with this id already exists
 * @param index       0-based chunk index
 * @param total       chunk count of the transfer
 * @param data        compressed bytes, at most {@link ChunkedText#CHUNK_BYTES}
 */
public record FormationEditorChunk(int transferId, String formationId, boolean createNew, int index, int total, byte[] data) {
   private static final int MAX_ID = 64;

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.transferId);
      buf.writeUtf(this.formationId, MAX_ID);
      buf.writeBoolean(this.createNew);
      buf.writeVarInt(this.index);
      buf.writeVarInt(this.total);
      buf.writeByteArray(this.data);
   }

   public static FormationEditorChunk decode(FriendlyByteBuf buf) {
      return new FormationEditorChunk(buf.readVarInt(), buf.readUtf(MAX_ID), buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readByteArray(ChunkedText.CHUNK_BYTES));
   }
}
