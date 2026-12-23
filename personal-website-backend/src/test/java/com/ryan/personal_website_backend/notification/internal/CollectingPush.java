package com.ryan.personal_website_backend.notification.internal;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Stands in for Apple's and Google's push services: remembers what it got; addresses with "gone" answer 410. */
@TestConfiguration(proxyBeanMethods = false)
public class CollectingPush {

    public static final List<String> DELIVERED = new CopyOnWriteArrayList<>();

    @Bean
    @Primary
    PushClient collectingPushClient() {
        return new PushClient() {
            @Override
            int post(URI endpoint, String authorization, byte[] body) {
                if (endpoint.getPath().contains("gone")) return 410;
                DELIVERED.add(endpoint.toString());
                return 201;
            }
        };
    }
}
