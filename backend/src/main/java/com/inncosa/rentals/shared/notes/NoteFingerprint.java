package com.inncosa.rentals.shared.notes;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
public final class NoteFingerprint {
    private NoteFingerprint() { }
    public static String of(String... values) {
        StringBuilder content = new StringBuilder();
        for (String value : values) content.append(value == null ? "-1:" : value.length() + ":" + value);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(content.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
}
