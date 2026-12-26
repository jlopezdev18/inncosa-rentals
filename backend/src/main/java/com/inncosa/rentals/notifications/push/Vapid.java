package com.inncosa.rentals.notifications.push;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Duration;
import java.time.Instant;

/**
 * Identifies this server to the push services (RFC 8292). Browsers only accept messages signed with
 * the key pair whose public half the page passed to PushManager.subscribe, so changing the keys
 * invalidates every subscription.
 */
public final class Vapid {
    /** Push services refuse tokens that live longer than 24 hours. */
    static final Duration TOKEN_LIFETIME = Duration.ofHours(12);

    private final ECPublicKey publicKey;
    private final ECPrivateKey privateKey;
    private final String publicKeyBase64;
    private final String subject;

    private Vapid(ECPublicKey publicKey, ECPrivateKey privateKey, String subject) {
        this.publicKey = publicKey;
        this.privateKey = privateKey;
        this.publicKeyBase64 = WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey(publicKey));
        this.subject = subject;
    }

    /**
     * @param publicKey  base64url of the 65-byte uncompressed public key
     * @param privateKey base64url of the 32-byte private key
     * @param subject    a mailto: or https: contact the push services can use to reach the operator
     */
    public static Vapid of(String publicKey, String privateKey, String subject) {
        ECPublicKey pub;
        ECPrivateKey priv;
        try {
            pub = WebPushCrypto.publicKey(WebPushCrypto.fromBase64Url(publicKey));
            priv = WebPushCrypto.privateKey(WebPushCrypto.fromBase64Url(privateKey));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("The VAPID keys are not valid base64url P-256 keys", exception);
        }
        if (subject == null || !(subject.startsWith("mailto:") || subject.startsWith("https://") || subject.startsWith("http://"))
                || subject.chars().anyMatch(c -> c < 0x20 || c == '"' || c == '\\')) {
            throw new IllegalArgumentException("The VAPID subject must be a mailto: or https: address");
        }
        Vapid vapid = new Vapid(pub, priv, subject);
        if (!vapid.verify(vapid.sign("inncosa".getBytes(StandardCharsets.US_ASCII)), "inncosa".getBytes(StandardCharsets.US_ASCII))) {
            throw new IllegalArgumentException("The VAPID public key does not belong to the private key");
        }
        return vapid;
    }

    /** The key the browser passes to PushManager.subscribe as applicationServerKey. */
    public String publicKey() { return publicKeyBase64; }

    /** The Authorization header for a request to this endpoint. */
    public String authorization(URI endpoint, Instant now) {
        String audience = endpoint.getScheme() + "://" + endpoint.getRawAuthority();
        long expires = now.plus(TOKEN_LIFETIME).getEpochSecond();
        String header = encode("{\"typ\":\"JWT\",\"alg\":\"ES256\"}");
        String claims = encode("{\"aud\":\"" + audience + "\",\"exp\":" + expires + ",\"sub\":\"" + subject + "\"}");
        String signingInput = header + "." + claims;
        String signature = WebPushCrypto.base64Url(sign(signingInput.getBytes(StandardCharsets.US_ASCII)));
        return "vapid t=" + signingInput + "." + signature + ", k=" + publicKeyBase64;
    }

    /** Prints a new key pair for the environment variables. */
    public static void main(String[] args) {
        KeyPair keys = WebPushCrypto.generateKeyPair();
        System.out.println("PUSH_VAPID_PUBLIC_KEY=" + WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey((ECPublicKey) keys.getPublic())));
        System.out.println("PUSH_VAPID_PRIVATE_KEY=" + WebPushCrypto.base64Url(WebPushCrypto.rawPrivateKey((ECPrivateKey) keys.getPrivate())));
    }

    /** ES256 signature as JWS wants it: R || S, 64 bytes. */
    byte[] sign(byte[] data) {
        try {
            Signature signature = Signature.getInstance("SHA256withECDSAinP1363Format");
            signature.initSign(privateKey);
            signature.update(data);
            return signature.sign();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Could not sign the VAPID token", exception);
        }
    }

    boolean verify(byte[] signed, byte[] data) {
        try {
            Signature signature = Signature.getInstance("SHA256withECDSAinP1363Format");
            signature.initVerify(publicKey);
            signature.update(data);
            return signature.verify(signed);
        } catch (GeneralSecurityException exception) {
            return false;
        }
    }

    private static String encode(String json) {
        return WebPushCrypto.base64Url(json.getBytes(StandardCharsets.UTF_8));
    }
}
