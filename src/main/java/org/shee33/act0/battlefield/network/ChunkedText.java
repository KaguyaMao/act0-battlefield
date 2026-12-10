package org.shee33.act0.battlefield.network;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Sends a long text (a formation's JSON) as gzip-compressed chunks, because one serverbound
 * custom payload carries at most 32767 bytes in Minecraft 1.20.1.
 *
 * <p>{@link Assembler} accepts chunks strictly in order and enforces hard caps on chunk count,
 * compressed size and decompressed size, so a malformed or hostile upload cannot exhaust memory.
 */
public final class ChunkedText {
   /** Bytes of payload per chunk; leaves room under 32767 for the packet's other fields. */
   public static final int CHUNK_BYTES = 30_000;
   /** At most this many chunks per transfer (about 3.8 MB compressed). */
   public static final int MAX_CHUNKS = 128;
   /** Decompressed text cap in bytes; a formation JSON within validation limits is far smaller. */
   public static final int MAX_TEXT_BYTES = 8 * 1024 * 1024;

   private ChunkedText() {
   }

   /** Compresses and splits; always at least one chunk. */
   public static List<byte[]> split(String text) {
      byte[] compressed = gzip(text.getBytes(StandardCharsets.UTF_8));
      List<byte[]> chunks = new ArrayList<>();
      for (int offset = 0; offset < compressed.length || chunks.isEmpty(); offset += CHUNK_BYTES) {
         int end = Math.min(compressed.length, offset + CHUNK_BYTES);
         byte[] chunk = new byte[end - offset];
         System.arraycopy(compressed, offset, chunk, 0, chunk.length);
         chunks.add(chunk);
      }

      if (chunks.size() > MAX_CHUNKS) {
         throw new IllegalArgumentException("text too large: " + chunks.size() + " chunks");
      }

      return chunks;
   }

   private static byte[] gzip(byte[] raw) {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      try (GZIPOutputStream zip = new GZIPOutputStream(out)) {
         zip.write(raw);
      } catch (IOException e) {
         throw new IllegalStateException("in-memory gzip failed", e);
      }

      return out.toByteArray();
   }

   /** Reassembles one transfer. Not thread-safe; use one per sender and transfer. */
   public static final class Assembler {
      private final int transferId;
      private final int total;
      private final ByteArrayOutputStream compressed = new ByteArrayOutputStream();
      private int received;

      /**
       * @param transferId id the sender put on every chunk
       * @param total      chunk count announced by the sender
       */
      public Assembler(int transferId, int total) {
         if (total < 1 || total > MAX_CHUNKS) {
            throw new IllegalArgumentException("chunk count out of range: " + total);
         }

         this.transferId = transferId;
         this.total = total;
      }

      public int transferId() {
         return this.transferId;
      }

      /**
       * Adds the next chunk.
       *
       * @return the text when this was the last chunk, else null
       * @throws IllegalArgumentException on a wrong transfer, out-of-order chunk, oversize chunk,
       *                                  or text that is not valid gzip within the caps
       */
      public String accept(int transferId, int index, int total, byte[] chunk) {
         if (transferId != this.transferId || total != this.total) {
            throw new IllegalArgumentException("chunk belongs to another transfer");
         }

         if (index != this.received) {
            throw new IllegalArgumentException("expected chunk " + this.received + " but got " + index);
         }

         if (chunk.length > CHUNK_BYTES) {
            throw new IllegalArgumentException("chunk too large: " + chunk.length);
         }

         this.compressed.write(chunk, 0, chunk.length);
         this.received++;
         return this.received == this.total ? gunzip(this.compressed.toByteArray()) : null;
      }

      private static String gunzip(byte[] data) {
         try (InputStream in = new GZIPInputStream(new ByteArrayInputStream(data))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
               if (out.size() + read > MAX_TEXT_BYTES) {
                  throw new IllegalArgumentException("text exceeds " + MAX_TEXT_BYTES + " bytes");
               }

               out.write(buffer, 0, read);
            }

            return out.toString(StandardCharsets.UTF_8);
         } catch (IOException e) {
            throw new IllegalArgumentException("not valid gzip", e);
         }
      }
   }
}
