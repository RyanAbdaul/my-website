package com.ryan.personal_website_backend.notification.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

record PushSettings(String publicKey, List<PushDevice> devices) {
}

record PushSubscriptionRequest(@NotBlank @Size(max = 2000) String endpoint, @NotBlank @Size(max = 255) String p256dh,
                               @NotBlank @Size(max = 255) String auth, @NotBlank @Size(max = 120) String device) {
}

@RestController
@RequestMapping("/admin/push")
@RequiredArgsConstructor
class PushController {

    private final PushService push;

    @GetMapping
    PushSettings settings() {
        return new PushSettings(push.publicKey(), push.devices());
    }

    @PostMapping("/subscriptions")
    PushSettings subscribe(@Valid @RequestBody PushSubscriptionRequest request) {
        push.subscribe(request.endpoint(), request.p256dh(), request.auth(), request.device());
        return settings();
    }

    @DeleteMapping("/subscriptions/{id}")
    PushSettings forget(@PathVariable UUID id) {
        push.forget(id);
        return settings();
    }

    @PostMapping("/test")
    Map<String, Integer> test() {
        return Map.of("delivered", push.send(new AdminAlert("Alerts are on", "New payments and code to review will show up like this.", "/admin")));
    }
}
