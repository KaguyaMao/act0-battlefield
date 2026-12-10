package org.shee33.act0.battlefield.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

final class HudShapes {
   private static final int HEX_SIDES = 6;

   private HudShapes() {
   }

   private static void beginDraw() {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::m_172811_);
   }

   private static void endDraw(BufferBuilder bb) {
      BufferUploader.m_231202_(bb.m_231175_());
      RenderSystem.disableBlend();
   }

   private static void vertex(BufferBuilder bb, Matrix4f m, float x, float y, int argb, float alphaMul) {
      float a = (argb >>> 24 & 0xFF) / 255.0F * alphaMul;
      float r = (argb >>> 16 & 0xFF) / 255.0F;
      float g = (argb >>> 8 & 0xFF) / 255.0F;
      float b = (argb & 0xFF) / 255.0F;
      bb.m_252986_(m, x, y, 0.0F).m_85950_(r, g, b, a).m_5752_();
   }

   private static float hexX(float cx, float r, int i) {
      return cx + r * (float)Math.cos(Math.toRadians(-90 + 60 * i));
   }

   private static float hexY(float cy, float r, int i) {
      return cy + r * (float)Math.sin(Math.toRadians(-90 + 60 * i));
   }

   static void fillHex(GuiGraphics gg, float cx, float cy, float r, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(r <= 0.0F)) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_FAN, DefaultVertexFormat.f_85815_);
         vertex(bb, m, cx, cy, argb, alphaMul);

         for (int i = 0; i <= 6; i++) {
            int idx = i % 6;
            vertex(bb, m, hexX(cx, r, idx), hexY(cy, r, idx), argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void strokeHex(GuiGraphics gg, float cx, float cy, float r, float thickness, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(r <= 0.0F)) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_STRIP, DefaultVertexFormat.f_85815_);
         float inner = Math.max(0.0F, r - thickness);

         for (int i = 0; i <= 6; i++) {
            int idx = i % 6;
            vertex(bb, m, hexX(cx, r, idx), hexY(cy, r, idx), argb, alphaMul);
            vertex(bb, m, hexX(cx, inner, idx), hexY(cy, inner, idx), argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void ringArc(GuiGraphics gg, float cx, float cy, float radius, float thickness, float fraction, int argb, float alphaMul) {
      float f = Math.max(0.0F, Math.min(1.0F, fraction));
      if (!(f <= 0.0F) && !(alphaMul <= 0.0F) && !(radius <= 0.0F)) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_STRIP, DefaultVertexFormat.f_85815_);
         float sweepDeg = 360.0F * f;
         int segs = Math.max(1, (int)Math.ceil(sweepDeg / 6.0F));
         float inner = Math.max(0.0F, radius - thickness);

         for (int i = 0; i <= segs; i++) {
            float deg = -90.0F + sweepDeg * ((float)i / segs);
            float rad = (float)Math.toRadians(deg);
            float cos = (float)Math.cos(rad);
            float sin = (float)Math.sin(rad);
            vertex(bb, m, cx + radius * cos, cy + radius * sin, argb, alphaMul);
            vertex(bb, m, cx + inner * cos, cy + inner * sin, argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void ringSegment(GuiGraphics gg, float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(radius <= 0.0F) && sweepDeg != 0.0F) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_STRIP, DefaultVertexFormat.f_85815_);
         int segs = Math.max(1, (int)Math.ceil(Math.abs(sweepDeg) / 6.0F));
         float inner = Math.max(0.0F, radius - thickness);

         for (int i = 0; i <= segs; i++) {
            float deg = -90.0F + startDeg + sweepDeg * ((float)i / segs);
            float rad = (float)Math.toRadians(deg);
            float cos = (float)Math.cos(rad);
            float sin = (float)Math.sin(rad);
            vertex(bb, m, cx + radius * cos, cy + radius * sin, argb, alphaMul);
            vertex(bb, m, cx + inner * cos, cy + inner * sin, argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void sector(GuiGraphics gg, float cx, float cy, float radius, float facingDeg, float spreadDeg, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(radius <= 0.0F)) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_FAN, DefaultVertexFormat.f_85815_);
         vertex(bb, m, cx, cy, argb, alphaMul);
         int segs = Math.max(2, (int)Math.ceil(spreadDeg / 6.0F));

         for (int i = 0; i <= segs; i++) {
            float deg = -90.0F + facingDeg - spreadDeg / 2.0F + spreadDeg * ((float)i / segs);
            float rad = (float)Math.toRadians(deg);
            vertex(bb, m, cx + radius * (float)Math.cos(rad), cy + radius * (float)Math.sin(rad), argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void triangle(GuiGraphics gg, float cx, float cy, float size, float facingDeg, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(size <= 0.0F)) {
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.TRIANGLE_STRIP, DefaultVertexFormat.f_85815_);

         for (float offset : new float[]{0.0F, 130.0F, -130.0F}) {
            float rad = (float)Math.toRadians(-90.0F + facingDeg + offset);
            float r = offset == 0.0F ? size : size * 0.75F;
            vertex(bb, m, cx + r * (float)Math.cos(rad), cy + r * (float)Math.sin(rad), argb, alphaMul);
         }

         endDraw(bb);
      }
   }

   static void ringTrack(GuiGraphics gg, float cx, float cy, float radius, float thickness, int argb, float alphaMul) {
      ringArc(gg, cx, cy, radius, thickness, 1.0F, argb, alphaMul);
   }

   static void fillSkewedRect(GuiGraphics gg, float x, float y, float w, float h, float skewDeg, int argb, float alphaMul) {
      if (!(alphaMul <= 0.0F) && !(w <= 0.0F) && !(h <= 0.0F)) {
         float shift = h / 2.0F * (float)Math.tan(Math.toRadians(-skewDeg));
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.QUADS, DefaultVertexFormat.f_85815_);
         vertex(bb, m, x + shift, y, argb, alphaMul);
         vertex(bb, m, x - shift, y + h, argb, alphaMul);
         vertex(bb, m, x + w - shift, y + h, argb, alphaMul);
         vertex(bb, m, x + w + shift, y, argb, alphaMul);
         endDraw(bb);
      }
   }

   static void edgeVignette(GuiGraphics gg, int screenW, int screenH, int argb, float alphaMul, float inset) {
      if (!(alphaMul <= 0.0F)) {
         float ix = screenW * inset / 2.0F;
         float iy = screenH * inset / 2.0F;
         float cx = screenW / 2.0F;
         float cy = screenH / 2.0F;
         float l = cx - ix;
         float r = cx + ix;
         float t = cy - iy;
         float b = cy + iy;
         beginDraw();
         Matrix4f m = gg.m_280168_().m_85850_().m_252922_();
         BufferBuilder bb = Tesselator.m_85913_().m_85915_();
         bb.m_166779_(Mode.QUADS, DefaultVertexFormat.f_85815_);
         quadFade(bb, m, 0.0F, 0.0F, screenW, 0.0F, r, t, l, t, argb, alphaMul);
         quadFade(bb, m, 0.0F, screenH, screenW, screenH, r, b, l, b, argb, alphaMul);
         quadFade(bb, m, 0.0F, 0.0F, 0.0F, screenH, l, b, l, t, argb, alphaMul);
         quadFade(bb, m, screenW, 0.0F, screenW, screenH, r, b, r, t, argb, alphaMul);
         endDraw(bb);
      }
   }

   private static void quadFade(
      BufferBuilder bb, Matrix4f m, float ox1, float oy1, float ox2, float oy2, float ix2, float iy2, float ix1, float iy1, int argb, float alphaMul
   ) {
      vertex(bb, m, ox1, oy1, argb, alphaMul);
      vertex(bb, m, ox2, oy2, argb, alphaMul);
      vertex(bb, m, ix2, iy2, argb, 0.0F);
      vertex(bb, m, ix1, iy1, argb, 0.0F);
   }

   static void flatBar(GuiGraphics gg, int x, int y, int w, int h, int fillW, int bgColor, int fillColor, float alphaMul) {
      gg.m_280509_(x, y, x + w, y + h, withAlpha(bgColor, alphaMul));
      int fw = Math.max(0, Math.min(w, fillW));
      if (fw > 0) {
         gg.m_280509_(x, y, x + fw, y + h, withAlpha(fillColor, alphaMul));
      }
   }

   private static int withAlpha(int color, float alphaMul) {
      int a = Math.round((color >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, alphaMul)));
      return color & 16777215 | a << 24;
   }
}
