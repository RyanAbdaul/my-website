package com.ryan.personal_website_backend.shared;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.util.matcher.IpAddressMatcher;

import java.util.List;
import java.util.stream.Stream;

/**
 * Where a request comes from. Visitors reach the server through the site's worker at Cloudflare, so the connection itself
 * comes from Cloudflare for all of them. The worker passes the visitor's own address on in a header, and that header only
 * counts on a connection that really comes from Cloudflare: anyone else could write whatever they like in it.
 *
 * @param own     the visitor's own address
 * @param gateway Cloudflare's address when it came through there, otherwise null
 */
public record VisitorAddress(String own, String gateway) {

    /** From https://www.cloudflare.com/ips-v4 and ips-v6. When one is missing, its visitors just share a limit, as before. */
    private static final List<IpAddressMatcher> CLOUDFLARE = Stream.of(
            "173.245.48.0/20", "103.21.244.0/22", "103.22.200.0/22", "103.31.4.0/22", "141.101.64.0/18", "108.162.192.0/18", "190.93.240.0/20",
            "188.114.96.0/20", "197.234.240.0/22", "198.41.128.0/17", "162.158.0.0/15", "104.16.0.0/13", "104.24.0.0/14", "172.64.0.0/13", "131.0.72.0/22",
            "2400:cb00::/32", "2606:4700::/32", "2803:f800::/32", "2405:b500::/32", "2405:8100::/32", "2a06:98c0::/29", "2c0f:f248::/32")
            .map(IpAddressMatcher::new).toList();
    private static final String ADDRESS = "[0-9A-Fa-f.:]{3,45}";

    public static VisitorAddress of(HttpServletRequest request) {
        // Our own proxy (Caddy) writes this header; the last entry is who connected to it.
        String forwarded = request.getHeader("X-Forwarded-For");
        String connected = forwarded == null || forwarded.isBlank() ? request.getRemoteAddr() : forwarded.substring(forwarded.lastIndexOf(',') + 1).trim();
        if (connected == null || !connected.matches(ADDRESS)) return new VisitorAddress("unknown", null);
        String passedOn = request.getHeader("X-Visitor-Address");
        if (passedOn == null || !passedOn.trim().matches(ADDRESS) || !fromCloudflare(connected)) return new VisitorAddress(connected, null);
        return new VisitorAddress(passedOn.trim(), connected);
    }

    /** One home or phone has a whole block of the newer long addresses, so the block counts as one visitor. */
    String household() {
        if (!own.contains(":")) return own;
        try {
            byte[] bytes = java.net.InetAddress.getByName(own).getAddress();
            return bytes.length == 16 ? java.util.HexFormat.of().formatHex(bytes, 0, 8) : own;
        } catch (java.net.UnknownHostException notAnAddress) {
            return own;
        }
    }

    private static boolean fromCloudflare(String address) {
        try {
            return CLOUDFLARE.stream().anyMatch(range -> range.matches(address));
        } catch (IllegalArgumentException notAnAddress) {
            return false;
        }
    }
}
