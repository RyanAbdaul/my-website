package com.ryan.personal_website_backend.connection.internal;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

record ClaudeKeyRequest(@NotBlank @Size(max = 60) String name, boolean canChange) {
}

/** {@code address}: what to paste into Claude. */
record ClaudeConnection(String address, List<ClaudeKey> keys) {
}

@RestController
@RequestMapping("/admin/claude-keys")
@RequiredArgsConstructor
class ClaudeKeyController {

    private final ClaudeKeys keys;
    @Value("${app.claude.address}")
    private String address;

    @GetMapping
    ClaudeConnection list() {
        return new ClaudeConnection(address, keys.all());
    }

    @PostMapping
    ResponseEntity<ClaudeKeys.NewKey> make(@Valid @RequestBody ClaudeKeyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(keys.make(request.name(), request.canChange()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revoke(@PathVariable UUID id) {
        keys.revoke(id);
    }
}
