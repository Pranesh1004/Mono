package com.genc.arfoms1.service;

import java.security.SecureRandom;

import org.springframework.stereotype.Service;

import com.genc.arfoms1.model.Booking;

@Service
public class MockPaymentService {

    private static final char[] ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    public MockPaymentResult processBookingPayment(Booking booking) {
        return new MockPaymentResult(generatePnr(), "CONFIRMED");
    }

    public String generatePnr() {
        return generateToken(8);
    }

    private String generateToken(int length) {
        StringBuilder token = new StringBuilder(length);
        for (int index = 0; index < length; index++) {
            token.append(ALPHANUMERIC[RANDOM.nextInt(ALPHANUMERIC.length)]);
        }
        return token.toString();
    }

    public record MockPaymentResult(String pnr, String bookingStatus) {
    }
}