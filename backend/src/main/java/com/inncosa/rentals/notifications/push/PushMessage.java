package com.inncosa.rentals.notifications.push;

/**
 * What the service worker shows (see frontend/public/sw.js).
 *
 * @param url opened when the notification is tapped; a path inside the app
 * @param tag a newer notification with the same tag replaces the older one on the device
 */
public record PushMessage(String title, String body, String url, String tag) {

    public String toJson() {
        return "{\"title\":" + quote(title) + ",\"body\":" + quote(body) + ",\"url\":" + quote(url)
                + ",\"tag\":" + quote(tag) + "}";
    }

    private static String quote(String value) {
        if (value == null) return "null";
        StringBuilder out = new StringBuilder(value.length() + 2).append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }
}
