package com.ryan.personal_website_backend.notification.internal;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class WebPushTest {

    /** The worked example in RFC 8291, appendix A: anything a phone couldn't decrypt would differ from it. */
    @Test
    void encryptsLikeTheStandardsExample() throws Exception {
        KeyPair sender = new KeyPair(
                WebPush.publicKey(WebPush.decode("BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8")),
                WebPush.privateKey(WebPush.decode("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw")));
        byte[] encrypted = WebPush.encrypt("When I grow up, I want to be a watermelon".getBytes(StandardCharsets.UTF_8),
                WebPush.decode("BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4"),
                WebPush.decode("BTBZMqHH6r4Tts7J_aSIgg"), sender, WebPush.decode("DGv6ra1nlYgDCS1FRnbzlw"));
        assertThat(WebPush.encode(encrypted)).isEqualTo("DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN");
    }

    @Test
    void signsAProofThatChecksOutWithThePublicKey() throws Exception {
        KeyPair keys = WebPush.newKeyPair();
        String header = WebPush.authorization("https://push.example", "https://academy.example", Instant.ofEpochSecond(2_000_000_000),
                (ECPrivateKey) keys.getPrivate(), "PUBLIC");
        assertThat(header).startsWith("vapid t=").endsWith(", k=PUBLIC");
        String[] parts = header.substring("vapid t=".length(), header.indexOf(',')).split("\\.");
        assertThat(new String(WebPush.decode(parts[1]), StandardCharsets.UTF_8))
                .isEqualTo("{\"aud\":\"https://push.example\",\"exp\":2000000000,\"sub\":\"https://academy.example\"}");
        Signature check = Signature.getInstance("SHA256withECDSAinP1363Format");
        check.initVerify(keys.getPublic());
        check.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
        assertThat(check.verify(WebPush.decode(parts[2]))).isTrue();
    }

    /** Coordinates with leading zeros are rare and easy to get wrong. */
    @Test
    void keysSurviveBeingStoredAsText() throws Exception {
        for (int i = 0; i < 600; i++) {
            KeyPair keys = WebPush.newKeyPair();
            assertThat(WebPush.publicKey(WebPush.encode((ECPublicKey) keys.getPublic())).getW()).isEqualTo(((ECPublicKey) keys.getPublic()).getW());
            assertThat(WebPush.privateKey(WebPush.encode((ECPrivateKey) keys.getPrivate())).getS()).isEqualTo(((ECPrivateKey) keys.getPrivate()).getS());
        }
    }
}
