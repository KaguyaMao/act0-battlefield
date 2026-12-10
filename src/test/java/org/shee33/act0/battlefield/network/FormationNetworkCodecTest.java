package org.shee33.act0.battlefield.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import org.shee33.act0.battlefield.core.arena.LoadoutPresetDef;
import org.shee33.act0.battlefield.core.arena.LoadoutSlot;
import org.shee33.act0.battlefield.formation.ClassLimits;
import org.shee33.act0.battlefield.formation.FormationClassDef;
import org.shee33.act0.battlefield.formation.FormationDef;
import org.shee33.act0.battlefield.formation.FormationJson;
import org.shee33.act0.battlefield.formation.FormationPayloadBudget;
import org.shee33.act0.battlefield.formation.FormationPicks;
import org.shee33.act0.battlefield.formation.FormationTestData;

/**
 * Wire contract of the formation snapshots: what the server encodes, the client decodes
 * unchanged, and no accepted formation produces a loadout packet larger than its estimate
 * (and therefore larger than Minecraft's clientbound payload limit).
 */
class FormationNetworkCodecTest {
   /** Worst per-viewer values: full counts and the longest refusal reason. */
   private static final ClassLimits.Availability FULL = new ClassLimits.Availability(false, 128, 16, "本方已满 128 人");

   @Test
   void loadoutSnapshotRoundTrips() throws Exception {
      FormationDef def = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));
      FormationClassDef current = def.classes().get(1);
      FormationPicks picks = FormationPicks.NONE.withSelectedClass(current.id());
      FormationLoadoutDto dto = FormationLoadoutDto.build(def, current, picks, classDef -> FULL, true);

      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      dto.encode(buf);
      FormationLoadoutDto decoded = FormationLoadoutDto.decode(buf);

      assertEquals(dto, decoded);
      assertEquals(0, buf.readableBytes(), "decoder must consume exactly what the encoder wrote");
      assertTrue(decoded.classes().get(1).selectable(), "own class stays selectable even when full");
      assertEquals(129, decoded.classes().get(1).sideCount(), "own class count includes the viewer");
   }

   @Test
   void flowSnapshotRoundTripsWithAndWithoutDecisions() throws Exception {
      FormationDef example = FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json"));
      FormationCardDto card = FormationCardDto.of(example);
      FormationFlowDto voting = new FormationFlowDto(
         true, 0, 0, "征服", "ALPHA", "ALPHA", "ALPHA", 400, 400, "蓝军", "红军", List.of(card), List.of(3), card.id(), 3, 5, null, null
      );
      FormationFlowDto revealed = new FormationFlowDto(
         true, 2, 2, "突破", "BRAVO", "ALPHA", "", 120, 120, "机械化", "空降", List.of(), List.of(), "", 0, 0, card, card
      );

      for (FormationFlowDto dto : List.of(voting, revealed, FormationFlowDto.inactive())) {
         FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
         dto.encode(buf);
         assertEquals(dto, FormationFlowDto.decode(buf));
         assertEquals(0, buf.readableBytes());
      }
   }

   @Test
   void estimateBoundsTheEncodedLoadout() throws Exception {
      List<FormationDef> formations = List.of(
         FormationJson.parse("example_mech_infantry", FormationTestData.resource("/formations/example_mech_infantry.json")),
         FormationTestData.largeFormation(16, 64, "九五式自动步枪", 0),
         FormationTestData.largeFormation(4, 64, "长标签长标签长标签", 1_500),
         FormationTestData.largeFormation(1, 1, "", 32_768)
      );

      for (FormationDef def : formations) {
         long encoded = worstCaseEncodedBytes(def);
         long estimate = FormationPayloadBudget.estimateLoadoutBytes(def);
         assertTrue(encoded <= estimate, def.id() + ": encoded " + encoded + " > estimate " + estimate);
      }
   }

   /**
    * Grows option SNBT until validation refuses the formation; the last accepted one must still
    * encode under Minecraft's clientbound payload limit.
    */
   @Test
   void largestAcceptedFormationFitsClientboundPayloadLimit() {
      FormationDef lastAccepted = null;
      for (int nbtChars = 0; nbtChars <= FormationJson.MAX_OPTION_NBT_CHARS; nbtChars += 64) {
         FormationDef def = FormationTestData.largeFormation(16, 64, "步枪", nbtChars);
         if (!FormationJson.validate(def).isEmpty()) {
            break;
         }

         lastAccepted = def;
      }

      assertFalse(lastAccepted == null, "the plain maximal formation must be accepted");
      long encoded = worstCaseEncodedBytes(lastAccepted);
      assertTrue(encoded <= FormationPayloadBudget.MAX_LOADOUT_BYTES, "encoded " + encoded);
      assertTrue(encoded < FormationPayloadBudget.CLIENTBOUND_PAYLOAD_LIMIT, "encoded " + encoded);
   }

   /** Encodes the snapshot with every per-viewer value at its largest: longest picks, full classes. */
   private static long worstCaseEncodedBytes(FormationDef def) {
      FormationPicks picks = FormationPicks.NONE;
      for (FormationClassDef classDef : def.classes()) {
         for (LoadoutSlot slot : LoadoutPresetDef.PRESET_SLOTS) {
            String longest = null;
            for (var option : classDef.pool(slot).options()) {
               if (longest == null || option.id().length() > longest.length()) {
                  longest = option.id();
               }
            }

            if (longest != null) {
               picks = picks.withPick(classDef.id(), slot, longest);
            }
         }
      }

      String longestClassId = def.classes().stream().map(FormationClassDef::id).reduce("", (a, b) -> b.length() > a.length() ? b : a);
      FormationClassDef current = def.classDef(longestClassId);
      Function<FormationClassDef, ClassLimits.Availability> availability = classDef -> FULL;
      FormationLoadoutDto dto = FormationLoadoutDto.build(def, current, picks, availability, true);
      FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
      dto.encode(buf);
      return buf.writerIndex();
   }
}
