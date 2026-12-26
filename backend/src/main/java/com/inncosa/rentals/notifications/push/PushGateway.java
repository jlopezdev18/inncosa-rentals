package com.inncosa.rentals.notifications.push;

/** Hands one message to the push service of one browser subscription. */
public interface PushGateway {

    /**
     * @param p256dh     the subscription's public key, base64url
     * @param authSecret the subscription's auth secret, base64url
     */
    record Target(String endpoint, String p256dh, String authSecret) { }

    enum Outcome {
        DELIVERED,
        /** The browser dropped the subscription (404 or 410): delete it. */
        GONE,
        /** Anything else; the subscription is kept and the message is lost. */
        FAILED
    }

    Outcome send(Target target, PushMessage message);
}
