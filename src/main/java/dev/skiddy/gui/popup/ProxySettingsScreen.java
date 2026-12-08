package dev.skiddy.gui.popup;

import dev.skiddy.SkiddyClient;
import dev.skiddy.animation.Animations;
import dev.skiddy.gui.GuiRenderer;
import dev.skiddy.gui.Rect;
import dev.skiddy.gui.widget.HitWidget;
import dev.skiddy.gui.widget.TextField;
import dev.skiddy.module.impl.Proxy;
import dev.skiddy.module.impl.mode.ProxyType;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;

public class ProxySettingsScreen extends PopupScreen {
   private static final String[] PROTOCOL_LABELS = new String[]{"SOCKS5", "SOCKS4"};
   private final Proxy proxy;
   private final Screen parent;
   private final TextField hostField;
   private final TextField portField;
   private final TextField usernameField;
   private final TextField passwordField;
   private final Runnable[] protocolActions = new Runnable[]{() -> this.selectSocks5(), () -> this.selectSocks4()};
   private ProxyType proxyType;
   private boolean enabled;
   private boolean authentication;
   private boolean showPassword;
   private String error = "";
   private Rect rect;
   private double scroll;
   private double scrollTarget;
   private double maxScroll;
   private double contentHeight;
   private double protocolThumb;

   public ProxySettingsScreen(Proxy proxy, Screen parent) {
      super("Proxy Settings");
      this.proxy = proxy;
      this.parent = parent;
      this.enabled = proxy.isEnabled();
      this.proxyType = proxy.type.getValue();
      this.protocolThumb = this.proxyType == ProxyType.SOCKS5 ? 0.0 : 1.0;
      this.hostField = this.createField("host", proxy.host.getValue(), 512);
      this.portField = this.createField("port", proxy.port.getValue(), 16);
      this.usernameField = this.createField("username", proxy.username.getValue(), 512);
      this.passwordField = this.createField("password", proxy.password.getValue(), 512);
      this.passwordField.setPassword(true);
      this.authentication = !this.usernameField.getText().isBlank() || !this.passwordField.getText().isEmpty();
   }

   private TextField createField(String id, String value, int maxLength) {
      TextField field = new TextField(value, Math.max(maxLength, value.length()));
      field.setListener(() -> this.clearError());
      this.registerTextField(id, field);
      return field;
   }

   @Override
   public void close() {
      SkiddyClient.minecraftClient.setScreen(this.parent);
   }

   @Override
   public double getPopupWidth() {
      return 560.0;
   }

   @Override
   public double getPopupHeight() {
      return 560.0;
   }

   @Override
   public void tick() {
      this.scroll = Animations.approach(this.scroll, this.scrollTarget, 0.12);
      this.protocolThumb = this.proxyType == ProxyType.SOCKS5 ? 0.0 : 1.0;
   }

   @Override
   public void renderContent(GuiRenderer renderer) {
      double headerHeight = 58.0;
      this.textButton(
         renderer, "cancel", "Cancel", this.popupBounds.x() + 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, false, false, PopupScreen.LINK, this::close
      );
      this.drawLabel(
         renderer, "Proxy", new Rect(this.popupBounds.x(), this.popupBounds.y() + 12.0, this.popupBounds.width(), 34.0), 16.5, PopupScreen.LABEL, true
      );
      this.textButton(
         renderer, "save", "Save", this.popupBounds.right() - 14.0, this.popupBounds.y() + 12.0, 34.0, 14.8, true, true, PopupScreen.LINK, () -> this.save()
      );
      if (this.scroll > 1.0) {
         renderer.fillBox(
            this.popupBounds.x(),
            this.popupBounds.y() + headerHeight - 1.0,
            this.popupBounds.right(),
            this.popupBounds.y() + headerHeight,
            PopupScreen.SEPARATOR
         );
      }

      this.rect = new Rect(this.popupBounds.x(), this.popupBounds.y() + headerHeight, this.popupBounds.width(), this.popupBounds.height() - headerHeight);
      double left = this.popupBounds.x() + 24.0;
      double width = this.popupBounds.width() - 48.0;
      renderer.pushScissorRectangle(this.rect.x(), this.rect.y(), this.rect.width(), this.rect.height());

      try {
         double top = this.rect.y() + 8.0 - this.scroll;
         double bottom = this.renderEnableCard(renderer, left, top, width);
         this.contentHeight = bottom - top + 24.0;
      } finally {
         renderer.popScissorRectangle();
      }

      this.maxScroll = Math.max(0.0, this.contentHeight - this.rect.height());
      this.scrollTarget = PopupScreen.clamp(this.scrollTarget, 0.0, this.maxScroll);
      this.scroll = PopupScreen.clamp(this.scroll, 0.0, this.maxScroll);
   }

   private double renderEnableCard(GuiRenderer renderer, double left, double top, double width) {
      Rect enableBox = new Rect(left, top, width, 46.0);
      this.card(renderer, enableBox);
      this.switchRow(renderer, enableBox, 0, 1, "enabled", "Use Proxy", null, this.enabled, () -> this.toggleEnabled(), this.rect);
      double y = this.paragraph(
         renderer,
         this.enabled ? "New server connections go through the proxy." : "Servers are reached directly.",
         left + 16.0,
         enableBox.bottom() + 8.0,
         width - 32.0
      );
      boolean socks5 = this.proxyType == ProxyType.SOCKS5;
      double connectionTop = this.sectionHeader(renderer, "CONNECTION", left, y + 22.0);
      Rect connectionBox = new Rect(left, connectionTop, width, 138.0);
      this.card(renderer, connectionBox);
      Rect protocolRow = this.listRow(connectionBox, 0);
      this.drawText(renderer, "Protocol", protocolRow.x() + 16.0, this.textY(renderer, protocolRow.y(), protocolRow.height(), 14.8), 14.8, PopupScreen.LABEL);
      this.segmentedControl(
         renderer,
         "protocol",
         new Rect(protocolRow.right() - 12.0 - 180.0, protocolRow.y() + 9.0, 180.0, 28.0),
         PROTOCOL_LABELS,
         socks5 ? 0 : 1,
         this.protocolThumb,
         this.protocolActions,
         12.5
      );
      this.rowSeparator(renderer, protocolRow, 16.0);
      this.fieldRow(renderer, connectionBox, 1, 3, "host", "Server", this.hostField, "proxy.example.com", 0.0);
      this.fieldRow(renderer, connectionBox, 2, 3, "port", "Port", this.portField, "1080", 0.0);
      y = this.sectionHeader(renderer, "AUTHENTICATION", connectionBox.x(), connectionBox.bottom() + 22.0);
      int authRows = !this.authentication ? 1 : (socks5 ? 3 : 2);
      Rect authBox = new Rect(left, y, width, authRows * 46.0);
      this.card(renderer, authBox);
      String authTitle = socks5 ? "Authentication" : "User Identification";
      this.switchRow(renderer, authBox, 0, authRows, "authentication", authTitle, null, this.authentication, () -> this.toggleAuthentication(), this.rect);
      if (this.authentication) {
         this.fieldRow(renderer, authBox, 1, authRows, "username", socks5 ? "Username" : "User ID", this.usernameField, "Required", 0.0);
         if (socks5) {
            String toggleText = this.showPassword ? "Hide" : "Show";
            double toggleWidth = this.textWidth(renderer, toggleText, 13.8) + 24.0;
            this.fieldRow(renderer, authBox, 2, authRows, "password", "Password", this.passwordField, "Optional", toggleWidth);
            Rect passwordRow = this.listRow(authBox, 2);
            this.textButton(
               renderer,
               "show-password",
               toggleText,
               passwordRow.right() - 8.0,
               passwordRow.y() + 6.0,
               passwordRow.height() - 12.0,
               13.8,
               false,
               true,
               PopupScreen.LINK,
               () -> this.togglePasswordVisible()
            );
         }
      }

      y = this.paragraph(
         renderer,
         socks5 ? "Use the details supplied by your proxy provider." : "SOCKS4 identifies you with a user ID and no password.",
         left + 16.0,
         authBox.bottom() + 8.0,
         width - 32.0
      );
      if (!this.error.isEmpty()) {
         this.drawText(renderer, this.truncate(renderer, this.error, width - 32.0, 12.5), left + 16.0, y + 10.0, 12.5, PopupScreen.RED);
         y += 28.0;
      }

      return this.paragraph(renderer, "Changes apply to your next server connection.", left + 16.0, y + 14.0, width - 32.0);
   }

   private void fieldRow(
      GuiRenderer renderer, Rect box, int index, int rowCount, String id, String label, TextField field, String placeholder, double rightInset
   ) {
      Rect row = this.listRow(box, index);
      double labelWidth = 118.0;
      this.drawText(renderer, label, row.x() + 16.0, this.textY(renderer, row.y(), row.height(), 14.8), 14.8, PopupScreen.LABEL);
      field.setPlaceholder(placeholder);
      double fieldWidth = row.width() - labelWidth - 16.0 - rightInset;
      double fieldY = renderer.centerTextY(row.y(), row.height());
      field.renderText(renderer, row.x() + labelWidth, fieldY, fieldWidth);
      if (index < rowCount - 1) {
         this.rowSeparator(renderer, row, 16.0);
      }

      Rect clickBox = new Rect(row.x() + labelWidth - 8.0, row.y(), row.width() - labelWidth + 8.0 - rightInset, row.height());
      this.addHitWidget(renderer, id, clickBox, 8.0, null, field, this.rect, 0);
   }

   private void setProtocol(ProxyType type) {
      this.proxyType = type;
      this.error = "";
      this.focus(null);
   }

   private void save() {
      String host = this.hostField.getText().strip();
      if (host.startsWith("[") && host.endsWith("]")) {
         host = host.substring(1, host.length() - 1);
      }

      if (this.enabled && host.isEmpty()) {
         this.showError("Enter a server address before turning on Proxy.", "host");
      } else {
         boolean invalid = host.contains("/") || host.contains("@") || host.contains("?") || host.contains("#");

         for (int i = 0; i < host.length() && !invalid; i++) {
            invalid = Character.isWhitespace(host.charAt(i));
         }

         if (invalid) {
            this.showError("Use a hostname or IP address, not a URL.", "host");
         } else if (!host.contains("[") && !host.contains("]") && (!host.contains(":") || host.indexOf(58) != host.lastIndexOf(58))) {
            int port;
            try {
               port = Integer.parseInt(this.portField.getText().strip());
            } catch (NumberFormatException e) {
               this.showError("Enter a port from 1 to 65535.", "port");
               return;
            }

            if (port < 1 || port > 65535) {
               this.showError("Enter a port from 1 to 65535.", "port");
            } else if (this.authentication && this.usernameField.getText().isBlank()) {
               this.showError(
                  this.proxyType == ProxyType.SOCKS5 ? "Enter a username, or turn Authentication off." : "Enter a user ID, or turn User Identification off.",
                  "username"
               );
            } else {
               this.proxy.host.setValue(host);
               this.proxy.port.setValue(Integer.toString(port));
               this.proxy.type.setValue(this.proxyType);
               this.proxy.username.setValue(this.authentication ? this.usernameField.getText() : "");
               this.proxy.password.setValue(this.authentication ? this.passwordField.getText() : "");
               this.proxy.setEnabled(this.enabled);
               SkiddyClient.skiddyClient.getConfigService().saveActiveConfig();
               this.close();
            }
         } else {
            this.showError("Enter the server address and the port separately.", "host");
         }
      }
   }

   private void showError(String message, String fieldId) {
      this.error = message;
      this.focus(fieldId);

      for (HitWidget widget : this.hitWidgets) {
         if (widget.id().equals(fieldId)) {
            this.onFocusMoved(widget);
         }
      }
   }

   @Override
   public boolean onScroll(double mouseX2, double mouseY2, double amount) {
      if (this.rect != null && this.rect.contains(mouseX2, mouseY2)) {
         this.scrollTarget = PopupScreen.clamp(this.scrollTarget - amount * 42.0, 0.0, this.maxScroll);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean onKey(KeyInput keyInput, int keyCode, boolean control) {
      if (keyCode != 257 && keyCode != 335) {
         return false;
      }

      if (this.keyboardFocus && this.focusedId != null && this.getFocusedField() == null) {
         return false;
      }

      this.save();
      return true;
   }

   @Override
   public void onFocusMoved(HitWidget widget) {
      if (this.rect != null && widget.clip() == this.rect) {
         if (widget.bounds().y() < this.rect.y()) {
            this.scrollTarget = this.scrollTarget - (this.rect.y() - widget.bounds().y() + 8.0);
         } else {
            if (widget.bounds().bottom() > this.rect.bottom()) {
               this.scrollTarget = this.scrollTarget + (widget.bounds().bottom() - this.rect.bottom() + 8.0);
            }
         }
      }
   }

   private void togglePasswordVisible() {
      this.showPassword = !this.showPassword;
      this.passwordField.setPassword(!this.showPassword);
   }

   private void toggleAuthentication() {
      this.authentication = !this.authentication;
      this.error = "";
      this.focus(null);
   }

   private void toggleEnabled() {
      this.enabled = !this.enabled;
      this.error = "";
   }

   private void clearError() {
      this.error = "";
   }

   private void selectSocks4() {
      this.setProtocol(ProxyType.SOCKS4);
   }

   private void selectSocks5() {
      this.setProtocol(ProxyType.SOCKS5);
   }
}
