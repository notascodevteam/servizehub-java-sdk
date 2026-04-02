package com.servizehub;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;

class VendorClientTest {

    private final String DUMMY_API_KEY = "vnd_test_12345";

    @Test
    void testConstructor_requiresApiKey() {
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            new VendorClient(null);
        });
        assertEquals("API key is required", exception.getMessage());

        exception = assertThrows(IllegalArgumentException.class, () -> {
            new VendorClient("");
        });
        assertEquals("API key is required", exception.getMessage());
    }

    @Test
    void testSendBooking_invalidDate() {
        VendorClient client = new VendorClient(DUMMY_API_KEY);
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            client.sendBooking("2026-13-01", "cleaning", "available");
        });
        assertEquals("Invalid date format, expected YYYY-MM-DD", exception.getMessage());
    }

    @Test
    void testSendBooking_invalidStatus() {
        VendorClient client = new VendorClient(DUMMY_API_KEY);
        Exception exception = assertThrows(IllegalArgumentException.class, () -> {
            client.sendBooking("2026-04-02", "cleaning", "busy");
        });
        assertEquals("Invalid status value", exception.getMessage());
    }

    @Test
    void testSendMultipleBookings_invalidEntries() throws Exception {
        VendorClient client = new VendorClient(DUMMY_API_KEY);

        List<Map<String, String>> bookings = List.of(
            Map.of("date", "2026-04-03", "serviceType", "cleaning", "status", "available"),
            Map.of("date", "invalid-date", "serviceType", "plumbing", "status", "available"),
            Map.of("date", "2026-04-04", "serviceType", "cleaning") // missing status
        );

        Map<String, Object> result = client.sendMultipleBookings(bookings);

        assertEquals("Some bookings failed", result.get("message"));
        assertTrue(result.containsKey("failedBookings"));
        List<?> failed = (List<?>) result.get("failedBookings");
        assertEquals(2, failed.size());
    }
}