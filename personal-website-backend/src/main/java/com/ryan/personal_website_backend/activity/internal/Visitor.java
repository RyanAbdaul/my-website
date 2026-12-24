package com.ryan.personal_website_backend.activity.internal;

import com.ryan.personal_website_backend.shared.VisitorAddress;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Who sent a request. Only for reading: the visit and the device are whatever the browser says,
 * so nothing may be allowed or refused because of them.
 *
 * @param id      random, from the browser; lasts until the tab closes
 * @param address the visitor's internet address
 * @param device  for example "Chrome on Android"
 */
record Visitor(String id, String address, String device) {

    static Visitor of(HttpServletRequest request) {
        String id = request.getHeader("X-Visit");
        return new Visitor(id != null && id.matches("[0-9a-f-]{8,36}") ? id : null, VisitorAddress.of(request).own(), device(request.getHeader("User-Agent")));
    }

    static String device(String agent) {
        if (agent == null || agent.isBlank()) return null;
        // The order matters: every browser also claims to be the ones after it.
        String browser = agent.contains("Edg") ? "Edge" : agent.contains("OPR/") ? "Opera" : agent.contains("SamsungBrowser") ? "Samsung Internet"
                : agent.contains("Firefox/") || agent.contains("FxiOS") ? "Firefox" : agent.contains("Chrome/") || agent.contains("CriOS") ? "Chrome"
                : agent.contains("Safari/") ? "Safari" : null;
        String system = agent.contains("iPhone") ? "iPhone" : agent.contains("iPad") ? "iPad" : agent.contains("Android") ? "Android"
                : agent.contains("Windows") ? "Windows" : agent.contains("Mac OS X") ? "Mac" : agent.contains("Linux") ? "Linux" : null;
        if (browser == null && system == null) return agent.length() > 40 ? agent.substring(0, 40) : agent;
        return browser == null ? system : system == null ? browser : browser + " on " + system;
    }
}
