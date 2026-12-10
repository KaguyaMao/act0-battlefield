package org.shee33.act0.battlefield.core;

public final class ChatMessageText {
   private ChatMessageText() {
   }

   public static String bodyOf(String rawText, String decoratedText, String senderName) {
      return rawText != null && !rawText.isBlank() ? rawText : stripNamePrefix(decoratedText == null ? "" : decoratedText, senderName);
   }

   private static String stripNamePrefix(String text, String senderName) {
      if (senderName != null && !senderName.isEmpty()) {
         String prefix = "<" + senderName + ">";
         if (!text.startsWith(prefix)) {
            return text;
         }

         String rest = text.substring(prefix.length());
         return rest.startsWith(" ") ? rest.substring(1) : rest;
      } else {
         return text;
      }
   }
}
