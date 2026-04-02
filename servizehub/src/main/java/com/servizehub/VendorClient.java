package com.servizehub;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class VendorClient {

    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public VendorClient(String apiKey) {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalArgumentException("API key is required");
        }
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    private boolean isValidDate(String date) {
        try {
            LocalDate.parse(date, DateTimeFormatter.ISO_LOCAL_DATE);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public Map<String, Object> sendBooking(String date, String serviceType, String status) throws Exception {
        if (date == null || serviceType == null || status == null) {
            throw new IllegalArgumentException("All booking details are required");
        }
        if (!isValidDate(date)) {
            throw new IllegalArgumentException("Invalid date format, expected YYYY-MM-DD");
        }
        if (!status.equals("available") && !status.equals("unavailable")) {
            throw new IllegalArgumentException("Invalid status value");
        }

        Map<String, String> payload = Map.of(
                "date", date,
                "serviceType", serviceType,
                "status", status
        );

        String body = objectMapper.writeValueAsString(payload);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://servizehubuserdev.notasco.in/external/capture-availability"))
                .header("Content-Type", "application/json")
                .header("servizhub-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return Map.of("message", "Booking availability sent successfully");
        } else {
            Map<String, Object> errorResponse = objectMapper.readValue(response.body(), Map.class);
            throw new Exception(errorResponse.getOrDefault("message", "Booking failed").toString());
        }
    }

    public Map<String, Object> sendMultipleBookings(List<Map<String, String>> bookings) throws Exception {
        if (bookings == null || bookings.isEmpty()) {
            throw new IllegalArgumentException("Bookings array is required");
        }

        List<Map<String, Object>> failedBookings = new ArrayList<>();

        for (Map<String, String> booking : bookings) {
            try {
                sendBooking(booking.get("date"), booking.get("serviceType"), booking.get("status"));
            } catch (Exception e) {
                failedBookings.add(Map.of(
                        "booking", booking,
                        "error", e.getMessage()
                ));
            }
        }

        if (failedBookings.isEmpty()) {
            return Map.of("message", "Booking availability sent successfully");
        } else {
            return Map.of(
                    "message", "Some bookings failed",
                    "failedBookings", failedBookings
            );
        }
    }
}