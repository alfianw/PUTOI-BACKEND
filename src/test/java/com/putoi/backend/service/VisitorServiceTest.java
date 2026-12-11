package com.putoi.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class VisitorServiceTest {

    @Test
    void localAddressesAreSkipped() {
        assertTrue(VisitorService.isLocal("127.0.0.1"));
        assertTrue(VisitorService.isLocal("192.168.1.10"));
        assertTrue(VisitorService.isLocal("10.0.0.5"));
        assertFalse(VisitorService.isLocal("8.8.8.8"));
    }

    @Test
    void clientIpPrefersFirstForwardedAddress() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("10.0.0.1");
        assertEquals("10.0.0.1", VisitorService.clientIp(req));
        req.addHeader("X-Forwarded-For", "203.0.113.7, 10.0.0.1");
        assertEquals("203.0.113.7", VisitorService.clientIp(req));
    }

    @Test
    void countryNameFromCode() {
        assertEquals("Indonesia", VisitorService.countryName("ID"));
        assertEquals("United States", VisitorService.countryName("US"));
    }
}
