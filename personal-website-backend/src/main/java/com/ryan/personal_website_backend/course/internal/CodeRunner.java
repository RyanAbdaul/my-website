package com.ryan.personal_website_backend.course.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Talks to the locked box that runs students' code (the folder {@code code-runner}). No code ever runs in this process.
 * It is reached through a file ({@code unix:/run/...}), because a network would be open to the students' code as well.
 */
@Component
class CodeRunner {

    /** Far longer than the runner's own limits; only for a runner that hangs. */
    private static final Duration LONGEST = Duration.ofMinutes(4);
    private static final int LARGEST = 20_000_000;

    private final String address;
    private final JsonMapper json;

    CodeRunner(@Value("${app.code-runner}") String address, JsonMapper json) {
        this.address = address.trim();
        this.json = json;
    }

    boolean isSetUp() {
        return !address.isEmpty();
    }

    /** @throws IOException when the runner can't be reached or stops half way */
    JsonNode check(String language, String solution, String code, List<AssignmentCheck> cases) throws IOException {
        if (!isSetUp()) throw new IOException("No code runner is set up.");
        byte[] request = json.writeValueAsBytes(Map.of("language", language, "solution", solution == null ? "" : solution, "code", code, "cases", cases));
        SocketAddress runner = address(address);
        try (SocketChannel channel = SocketChannel.open(runner instanceof UnixDomainSocketAddress
                ? java.net.StandardProtocolFamily.UNIX : java.net.StandardProtocolFamily.INET)) {
            var tooLong = CompletableFuture.delayedExecutor(LONGEST.toSeconds(), TimeUnit.SECONDS);
            var watch = CompletableFuture.runAsync(() -> close(channel), tooLong);
            try {
                channel.connect(runner);
                for (ByteBuffer out = ByteBuffer.wrap(request); out.hasRemaining(); ) channel.write(out);
                channel.write(ByteBuffer.wrap(new byte[]{'\n'}));
                byte[] answer = Channels.newInputStream(channel).readNBytes(LARGEST);
                if (answer.length == 0) throw new IOException("The code runner gave no answer.");
                return json.readTree(answer);
            } catch (tools.jackson.core.JacksonException e) {
                throw new IOException("The code runner's answer was cut off.", e);
            } finally {
                watch.cancel(false);
            }
        }
    }

    private static SocketAddress address(String address) {
        if (address.startsWith("unix:")) return UnixDomainSocketAddress.of(address.substring("unix:".length()));
        int colon = address.lastIndexOf(':');
        return new InetSocketAddress(address.substring(0, colon), Integer.parseInt(address.substring(colon + 1)));
    }

    private static void close(SocketChannel channel) {
        try {
            channel.close();
        } catch (IOException ignored) {
            // It is given up anyway.
        }
    }
}
