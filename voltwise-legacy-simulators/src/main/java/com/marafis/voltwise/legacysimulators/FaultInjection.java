package com.marafis.voltwise.legacysimulators;

import jakarta.servlet.http.HttpServletRequest;

final class FaultInjection {

    private FaultInjection() {}

    static boolean partial(HttpServletRequest request) {
        return "partial".equalsIgnoreCase(request.getHeader("X-Fault"));
    }
}
