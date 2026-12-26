package com.inncosa.rentals.notifications.push;

import static com.inncosa.rentals.notifications.push.WebPushCrypto.fromBase64Url;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class WebPushCryptoTest {

    /** RFC 8291, Appendix A. */
    @Test
    void encryptsTheRfc8291Example() {
        byte[] plaintext = "When I grow up, I want to be a watermelon".getBytes(StandardCharsets.UTF_8);
        KeyPair as = new KeyPair(
                WebPushCrypto.publicKey(fromBase64Url("BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8")),
                WebPushCrypto.privateKey(fromBase64Url("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw")));
        byte[] uaPublic = fromBase64Url("BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4");
        byte[] authSecret = fromBase64Url("BTBZMqHH6r4Tts7J_aSIgg");
        byte[] salt = fromBase64Url("DGv6ra1nlYgDCS1FRnbzlw");

        byte[] body = WebPushCrypto.encrypt(plaintext, uaPublic, authSecret, as, salt);

        assertThat(WebPushCrypto.base64Url(body)).isEqualTo(
                "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN");
    }

    @Test
    void theBrowserCanDecryptAMessageWithFreshKeys() throws Exception {
        KeyPair browser = WebPushCrypto.generateKeyPair();
        byte[] uaPublic = WebPushCrypto.rawPublicKey((ECPublicKey) browser.getPublic());
        byte[] authSecret = new byte[16];
        Arrays.fill(authSecret, (byte) 7);
        byte[] message = "{\"title\":\"Devolución hoy\"}".getBytes(StandardCharsets.UTF_8);

        byte[] body = WebPushCrypto.encrypt(message, uaPublic, authSecret);

        assertThat(decrypt(body, (ECPrivateKey) browser.getPrivate(), uaPublic, authSecret)).isEqualTo(message);
    }

    @Test
    void refusesKeysThatAreNotOnTheCurve() {
        byte[] raw = WebPushCrypto.rawPublicKey((ECPublicKey) WebPushCrypto.generateKeyPair().getPublic());
        raw[64] ^= 1;
        assertThatThrownBy(() -> WebPushCrypto.publicKey(raw)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WebPushCrypto.publicKey(new byte[33])).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesMessagesTooLongForOnePush() {
        byte[] uaPublic = WebPushCrypto.rawPublicKey((ECPublicKey) WebPushCrypto.generateKeyPair().getPublic());
        assertThatThrownBy(() -> WebPushCrypto.encrypt(new byte[WebPushCrypto.MAX_PLAINTEXT + 1], uaPublic, new byte[16]))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(WebPushCrypto.encrypt(new byte[WebPushCrypto.MAX_PLAINTEXT], uaPublic, new byte[16])).hasSize(4096);
    }

    @Test
    void vapidTokenIsSignedForTheEndpointOrigin() throws Exception {
        KeyPair keys = WebPushCrypto.generateKeyPair();
        String publicKey = WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey((ECPublicKey) keys.getPublic()));
        Vapid vapid = Vapid.of(publicKey, WebPushCrypto.base64Url(WebPushCrypto.rawPrivateKey((ECPrivateKey) keys.getPrivate())),
                "mailto:admin@example.com");
        Instant now = Instant.parse("2026-12-24T12:00:00Z");

        String header = vapid.authorization(URI.create("https://fcm.googleapis.com/fcm/send/abc"), now);

        assertThat(header).startsWith("vapid t=").endsWith(", k=" + publicKey);
        String token = header.substring("vapid t=".length(), header.indexOf(", k="));
        String[] parts = token.split("\\.");
        assertThat(parts).hasSize(3);
        String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        assertThat(claims).isEqualTo("{\"aud\":\"https://fcm.googleapis.com\",\"exp\":" + now.plus(Vapid.TOKEN_LIFETIME).getEpochSecond()
                + ",\"sub\":\"mailto:admin@example.com\"}");
        assertThat(vapid.verify(Base64.getUrlDecoder().decode(parts[2]),
                (parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII))).isTrue();
    }

    @Test
    void vapidRefusesKeysThatDoNotMatch() {
        String publicKey = WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey((ECPublicKey) WebPushCrypto.generateKeyPair().getPublic()));
        String otherPrivate = WebPushCrypto.base64Url(WebPushCrypto.rawPrivateKey((ECPrivateKey) WebPushCrypto.generateKeyPair().getPrivate()));
        assertThatThrownBy(() -> Vapid.of(publicKey, otherPrivate, "mailto:a@example.com"))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("does not belong");
        assertThatThrownBy(() -> Vapid.of("nope", otherPrivate, "mailto:a@example.com"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** The receiving side of RFC 8291, as a browser does it, written separately from the sender. */
    private static byte[] decrypt(byte[] body, ECPrivateKey uaPrivate, byte[] uaPublic, byte[] authSecret) throws Exception {
        ByteBuffer buffer = ByteBuffer.wrap(body);
        byte[] salt = new byte[16];
        buffer.get(salt);
        assertThat(buffer.getInt()).isEqualTo(4096);
        byte[] asPublic = new byte[buffer.get()];
        buffer.get(asPublic);
        byte[] ciphertext = new byte[buffer.remaining()];
        buffer.get(ciphertext);

        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(uaPrivate);
        agreement.doPhase(WebPushCrypto.publicKey(asPublic), true);
        byte[] ecdh = agreement.generateSecret();
        byte[] info = join("WebPush: info\0".getBytes(StandardCharsets.US_ASCII), uaPublic, asPublic, new byte[] {1});
        byte[] ikm = hmac(hmac(authSecret, ecdh), info);
        byte[] prk = hmac(salt, ikm);
        byte[] cek = Arrays.copyOf(hmac(prk, join("Content-Encoding: aes128gcm\0".getBytes(StandardCharsets.US_ASCII), new byte[] {1})), 16);
        byte[] nonce = Arrays.copyOf(hmac(prk, join("Content-Encoding: nonce\0".getBytes(StandardCharsets.US_ASCII), new byte[] {1})), 12);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(cek, "AES"), new GCMParameterSpec(128, nonce));
        byte[] padded = cipher.doFinal(ciphertext);
        assertThat(padded[padded.length - 1]).isEqualTo((byte) 2);
        return Arrays.copyOf(padded, padded.length - 1);
    }

    private static byte[] hmac(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }

    private static byte[] join(byte[]... parts) {
        int length = Arrays.stream(parts).mapToInt(p -> p.length).sum();
        ByteBuffer buffer = ByteBuffer.allocate(length);
        for (byte[] part : parts) buffer.put(part);
        return buffer.array();
    }
}
