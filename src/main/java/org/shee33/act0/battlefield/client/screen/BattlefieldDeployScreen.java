package org.shee33.act0.battlefield.client.screen;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.shee33.act0.battlefield.client.BattlefieldKeyMappings;
import org.shee33.act0.battlefield.client.ClientDeployStatus;
import org.shee33.act0.battlefield.client.ClientSquadSpectate;
import org.shee33.act0.battlefield.client.DeployClassBar;
import org.shee33.act0.battlefield.client.DeployConfirmFx;
import org.shee33.act0.battlefield.client.DeployMapPanel;
import org.shee33.act0.battlefield.client.DeployModeLabel;
import org.shee33.act0.battlefield.client.DeployPresetDropdown;
import org.shee33.act0.battlefield.client.ClientFormationFlow;
import org.shee33.act0.battlefield.client.ClientFormationLoadout;
import org.shee33.act0.battlefield.client.FormationFlowLine;
import org.shee33.act0.battlefield.client.FormationKitColumn;
import org.shee33.act0.battlefield.formation.FlowStep;
import org.shee33.act0.battlefield.network.FormationFlowDto;
import org.shee33.act0.battlefield.network.FormationLoadoutDto;
import org.lwjgl.glfw.GLFW;
import org.shee33.act0.battlefield.network.BattlefieldNetwork;
import org.shee33.act0.battlefield.network.DeployActionPacket;
import org.shee33.act0.battlefield.network.DeployPointDto;
import org.shee33.act0.battlefield.network.DeploySquadMateDto;
import org.shee33.act0.battlefield.network.DeployStatusDto;

public final class BattlefieldDeployScreen extends Screen {
   private static final int HEADER_H = 30;
   private static final int HINT_H = 26;
   private static final int SIDE_W = 208;
   private static final int MAP_MARGIN = 10;
   private static final int WEAPON_BAR_MARGIN = 6;
   /** BF4 deploy button (formation matches), bottom right above the hint bar. */
   private static final int DEPLOY_BUTTON_H = 24;
   private int[] deployButton = new int[4];

   public BattlefieldDeployScreen() {
      super(Component.literal("部署"));
      DeployMapPanel.onOpened();
      DeployPresetDropdown.onOpened();
      DeployModeLabel.onOpened();
   }

   public void onDeployUpdated() {
   }

   public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
      DeployStatusDto st = ClientDeployStatus.status();
      gg.fill(0, 0, this.width, 28, -2013265920);
      gg.fill(0, 28, this.width, 30, -11890471);
      DeployModeLabel.render(gg, this.font, st, 8, 4);
      int ready = st == null ? 0 : Math.max(0, st.readyInTicks());
      String timer = ready > 0 ? "§7可部署倒计时 §f" + (ready + 19) / 20 + " 秒" : "§a可以部署";
      gg.drawString(this.font, timer, this.width - 8 - this.font.width(timer), 10, -1, false);
      this.updateSquadSpectate(st);
      FormationFlowDto flow = ClientFormationFlow.current();
      if (flow != null && this.width > 520) {
         FormationFlowLine.renderCentered(gg, this.font, this.width / 2, 10, FlowStep.byOrdinal(flow.flowStep()));
      }

      if (FormationKitColumn.isActive()) {
         this.renderFormationLayout(gg, st, ready, mouseX, mouseY);
         return;
      }

      int barTopY = this.height - 26 - 6 - DeployPresetDropdown.barHeight();
      int classBarTopY = barTopY - DeployClassBar.barHeight();
      int mapX = 10;
      int mapY = 36;
      int mapW = Math.max(160, this.width - 208 - mapX - 8);
      int mapH = Math.max(120, classBarTopY - mapY - 6);
      DeployMapPanel.render(gg, this.font, st, mapX, mapY, mapW, mapH, mouseX, mouseY);
      int sideX = this.width - 208;
      DeployMapPanel.renderCard(gg, this.font, sideX, mapY, 200);
      String hint = ready > 0 ? "§7点击/悬停地图选点，倒计时结束后部署 · R 刷新" : "§f点击地图标记或按 Enter 部署 · R 刷新";
      gg.fill(0, this.height - 26, this.width, this.height, -2013265920);
      gg.drawString(this.font, hint, this.width / 2 - this.font.width(hint) / 2, this.height - 18, -1, false);
      this.renderSpectateFade(gg);
      DeployClassBar.render(gg, this.font, this.width, classBarTopY, mouseX, mouseY);
      DeployPresetDropdown.render(gg, this.font, this.width, barTopY + DeployPresetDropdown.barHeight(), mouseX, mouseY);
   }

   /**
    * BF4 layout for formation matches: kit column on the left, map in the middle, spawn card and
    * deploy button on the right. Legacy class chips and the preset bar are not shown.
    */
   private void renderFormationLayout(GuiGraphics gg, DeployStatusDto st, int ready, int mouseX, int mouseY) {
      int top = 36;
      int bottom = this.height - 26 - 6;
      int kitW = FormationKitColumn.widthFor(this.width);
      FormationKitColumn.render(gg, this.font, 8, top, kitW, bottom - top, mouseX, mouseY);
      int mapX = 8 + kitW + 6;
      int sideX = this.width - 208;
      int mapW = Math.max(120, sideX - mapX - 8);
      DeployMapPanel.render(gg, this.font, st, mapX, top, mapW, bottom - top, mouseX, mouseY);
      DeployMapPanel.renderCard(gg, this.font, sideX, top, 200);

      boolean selected = selectedKind(st) != null;
      boolean enabled = selected && ready <= 0;
      String label = !selected ? "选择部署点" : ready > 0 ? "部署（" + (ready + 19) / 20 + "）" : "部署";
      this.deployButton = new int[]{sideX, bottom - DEPLOY_BUTTON_H, 200, DEPLOY_BUTTON_H};
      boolean hovered = mouseX >= sideX && mouseX < sideX + 200 && mouseY >= bottom - DEPLOY_BUTTON_H && mouseY < bottom;
      Bf4Style.button(gg, this.font, sideX, bottom - DEPLOY_BUTTON_H, 200, DEPLOY_BUTTON_H, label, hovered, enabled, true);

      gg.fill(0, this.height - 26, this.width, this.height, -2013265920);
      int hintY = this.height - 19;
      int x = 10;
      x += Bf4Style.keyHint(gg, this.font, x, hintY, "Enter", "部署") + 12;
      x += Bf4Style.keyHint(gg, this.font, x, hintY, "C", "自定义配装") + 12;
      x += Bf4Style.keyHint(gg, this.font, x, hintY, "R", "刷新") + 12;
      String mapHint = "点击地图标记选择部署点";
      if (x + this.font.width(mapHint) < this.width - 10) {
         gg.drawString(this.font, mapHint, this.width - 10 - this.font.width(mapHint), hintY + 2, Bf4Style.TEXT_DIM, false);
      }

      this.renderSpectateFade(gg);
      FormationKitColumn.renderTooltip(gg, this.font, mouseX, mouseY);
   }

   private void openCustomize(String classId, String slotId) {
      this.minecraft.setScreen(new FormationCustomizeScreen(this, classId, slotId));
   }

   private void deploySelected() {
      DeployStatusDto st = ClientDeployStatus.status();
      DeployActionPacket.DeployKind kind = selectedKind(st);
      if (kind != null) {
         BattlefieldNetwork.CHANNEL.sendToServer(new DeployActionPacket(kind, st.selectedTarget()));
         maybeTriggerDeployConfirmFx(st);
      }
   }

   private void updateSquadSpectate(DeployStatusDto st) {
      if (st != null && !st.selectedKind().isBlank()) {
         if ("squad".equals(st.selectedKind()) && !st.selectedTarget().isBlank()) {
            ClientSquadSpectate.clearLocationFocus();

            for (DeploySquadMateDto mate : st.squadMates()) {
               if (mate.id().equals(st.selectedTarget())) {
                  ClientSquadSpectate.focus(mate.entityId());
                  return;
               }
            }

            ClientSquadSpectate.clear();
         } else {
            ClientSquadSpectate.clear();
            this.focusSelectedLocation(st);
         }
      } else {
         ClientSquadSpectate.clear();
         ClientSquadSpectate.clearLocationFocus();
      }
   }

   private void focusSelectedLocation(DeployStatusDto st) {
      if ("point".equals(st.selectedKind())) {
         for (DeployPointDto point : st.points()) {
            if (point.id().equals(st.selectedTarget())) {
               ClientSquadSpectate.focusLocation("point:" + point.id(), point.x(), point.y(), point.z());
               return;
            }
         }

         ClientSquadSpectate.clearLocationFocus();
      } else if ("base".equals(st.selectedKind())) {
         ClientSquadSpectate.focusLocation("base", st.baseX(), st.baseY(), st.baseZ());
      } else {
         ClientSquadSpectate.clearLocationFocus();
      }
   }

   private void renderSpectateFade(GuiGraphics gg) {
      int alpha = ClientSquadSpectate.fadeAlpha();
      if (alpha > 0) {
         gg.fill(0, 0, this.width, this.height, alpha << 24);
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (button == 0 && FormationKitColumn.isActive()) {
         FormationKitColumn.Click click = FormationKitColumn.handleClick(mouseX, mouseY);
         if (click.customizeClassId() != null) {
            this.openCustomize(click.customizeClassId(), click.customizeSlotId());
            return true;
         }

         if (click.consumed()) {
            return true;
         }

         int[] b = this.deployButton;
         if (mouseX >= b[0] && mouseX < b[0] + b[2] && mouseY >= b[1] && mouseY < b[1] + b[3]) {
            this.deploySelected();
            return true;
         }
      }

      if (button == 0) {
         if (!FormationKitColumn.isActive() && DeployClassBar.handleClick(mouseX, mouseY)) {
            DeployPresetDropdown.close();
            return true;
         }

         if (!FormationKitColumn.isActive() && DeployPresetDropdown.handleClick(mouseX, mouseY, button)) {
            return true;
         }

         DeployMapPanel.ClickOutcome outcome = DeployMapPanel.handleClick(mouseX, mouseY);
         if (outcome.selection() != null) {
            DeployStatusDto stBeforeClick = ClientDeployStatus.status();
            BattlefieldNetwork.CHANNEL.sendToServer(new DeployActionPacket(outcome.selection().kind(), outcome.selection().targetId()));
            maybeTriggerDeployConfirmFx(stBeforeClick);
            return true;
         }

         if (outcome.insideMap()) {
            return true;
         }
      }

      return super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollDelta) {
      return !FormationKitColumn.isActive() && DeployPresetDropdown.handleScroll(scrollDelta) ? true : super.mouseScrolled(mouseX, mouseY, scrollDelta);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (keyCode == 256 && DeployPresetDropdown.handleEscape()) {
         return true;
      }

      if (BattlefieldKeyMappings.SPECTATE_NEXT.matches(keyCode, scanCode)) {
         DeployStatusDto current = ClientDeployStatus.status();
         if (current != null) {
            List<DeploySquadMateDto> deployable = current.squadMates().stream().filter(DeploySquadMateDto::deployable).toList();
            DeploySquadMateDto focused = ClientSquadSpectate.cycleNext(deployable, current.spectateEntityId());
            if (focused != null) {
               BattlefieldNetwork.CHANNEL.sendToServer(new DeployActionPacket(DeployActionPacket.DeployKind.SQUAD, focused.id()));
            }
         }

         return true;
      } else {
         if (keyCode == GLFW.GLFW_KEY_C && FormationKitColumn.isActive()) {
            FormationLoadoutDto loadout = ClientFormationLoadout.current();
            this.openCustomize(loadout == null ? null : loadout.selectedClassId(), null);
            return true;
         }

         if (keyCode == 82) {
            BattlefieldNetwork.CHANNEL.sendToServer(new DeployActionPacket(DeployActionPacket.DeployKind.REFRESH));
            return true;
         }

         if (keyCode == 257 || keyCode == 335 || keyCode == 32) {
            DeployStatusDto st = ClientDeployStatus.status();
            DeployActionPacket.DeployKind kind = selectedKind(st);
            if (kind != null) {
               BattlefieldNetwork.CHANNEL.sendToServer(new DeployActionPacket(kind, st.selectedTarget()));
               maybeTriggerDeployConfirmFx(st);
               return true;
            }
         }

         return super.keyPressed(keyCode, scanCode, modifiers);
      }
   }

   private static void maybeTriggerDeployConfirmFx(DeployStatusDto st) {
      if (st != null && st.active() && Math.max(0, st.readyInTicks()) <= 0) {
         DeployConfirmFx.trigger();
      }
   }

   private static DeployActionPacket.DeployKind selectedKind(DeployStatusDto st) {
      if (st != null && st.active() && !st.selectedKind().isBlank()) {
         return switch (st.selectedKind()) {
            case "base" -> DeployActionPacket.DeployKind.BASE;
            case "point" -> DeployActionPacket.DeployKind.POINT;
            case "squad" -> DeployActionPacket.DeployKind.SQUAD;
            default -> null;
         };
      } else {
         return null;
      }
   }

   public void removed() {
      ClientSquadSpectate.clear();
      DeployMapPanel.onClosed();
      DeployPresetDropdown.onClosed();
      DeployModeLabel.onClosed();
      super.removed();
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean isPauseScreen() {
      return false;
   }
}
