package org.shee33.act0.battlefield.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Editor upload/download transport: lossless, in order only, bounded. */
class ChunkedTextTest {
   /** Random letters compress poorly, so this text needs several chunks. */
   private static String incompressible(int chars, long seed) {
      Random random = new Random(seed);
      StringBuilder text = new StringBuilder();
      for (int i = 0; i < chars; i++) {
         text.append((char)('a' + random.nextInt(26)));
         if (i % 97 == 0) {
            text.append("编制");
         }
      }

      return text.toString();
   }

   private static String reassemble(List<byte[]> chunks) {
      ChunkedText.Assembler assembler = new ChunkedText.Assembler(7, chunks.size());
      String result = null;
      for (int i = 0; i < chunks.size(); i++) {
         assertNull(result, "text must only appear after the last chunk");
         result = assembler.accept(7, i, chunks.size(), chunks.get(i));
      }

      return result;
   }

   @Test
   void roundTripsShortAndMultiChunkText() {
      for (String text : List.of("", "{}", incompressible(200_000, 1L))) {
         List<byte[]> chunks = ChunkedText.split(text);
         assertTrue(chunks.stream().allMatch(c -> c.length <= ChunkedText.CHUNK_BYTES));
         assertEquals(text, reassemble(chunks));
      }

      assertTrue(ChunkedText.split(incompressible(200_000, 1L)).size() > 1, "test text must span chunks");
   }

   @Test
   void refusesOutOfOrderAndForeignChunks() {
      List<byte[]> chunks = ChunkedText.split(incompressible(100_000, 2L));
      ChunkedText.Assembler assembler = new ChunkedText.Assembler(1, chunks.size());

      assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 1, chunks.size(), chunks.get(1)));
      assertThrows(IllegalArgumentException.class, () -> assembler.accept(2, 0, chunks.size(), chunks.get(0)));
      assertThrows(IllegalArgumentException.class, () -> assembler.accept(1, 0, chunks.size() + 1, chunks.get(0)));
   }

   @Test
   void refusesBadCountsOversizeChunksAndGarbage() {
      assertThrows(IllegalArgumentException.class, () -> new ChunkedText.Assembler(1, 0));
      assertThrows(IllegalArgumentException.class, () -> new ChunkedText.Assembler(1, ChunkedText.MAX_CHUNKS + 1));
      ChunkedText.Assembler oversize = new ChunkedText.Assembler(1, 1);
      assertThrows(IllegalArgumentException.class, () -> oversize.accept(1, 0, 1, new byte[ChunkedText.CHUNK_BYTES + 1]));
      ChunkedText.Assembler garbage = new ChunkedText.Assembler(1, 1);
      assertThrows(IllegalArgumentException.class, () -> garbage.accept(1, 0, 1, new byte[]{1, 2, 3}));
   }

   /** A tiny upload that inflates past the cap is refused instead of filling memory. */
   @Test
   void refusesDecompressionBomb() {
      List<byte[]> chunks = ChunkedText.split("a".repeat(ChunkedText.MAX_TEXT_BYTES + 1));
      assertEquals(1, chunks.size(), "repetitive text compresses into one chunk");

      ChunkedText.Assembler assembler = new ChunkedText.Assembler(3, 1);
      assertThrows(IllegalArgumentException.class, () -> assembler.accept(3, 0, 1, chunks.get(0)));
   }
}
