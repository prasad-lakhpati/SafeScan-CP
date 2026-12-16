package com.safescan.backend.validation;

import com.safescan.backend.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class UpiNormalizerTest {

    @Test
    void normalizeUpiId_trimsAndLowercases() {
        assertEquals("merchant@okicici", UpiNormalizer.normalizeUpiId("  Merchant@OKICICI "));
    }

    @Test
    void normalizeUpiId_rejectsInvalidFormat() {
        assertThrows(BadRequestException.class, () -> UpiNormalizer.normalizeUpiId("not-a-upi-id"));
        assertThrows(BadRequestException.class, () -> UpiNormalizer.normalizeUpiId(""));
    }

    @Test
    void parseUpiUri_extractsAllFields() {
        String qr = "upi://pay?pa=Shop.One@okaxis&pn=Shop%20One&am=500.50&cu=INR&tr=TXN123&mc=5411";
        UpiNormalizer.ParsedUpiUri parsed = UpiNormalizer.parseUpiUri(qr);

        assertEquals("shop.one@okaxis", parsed.getUpiId());
        assertEquals("Shop One", parsed.getReceiverName());
        assertEquals(new BigDecimal("500.50"), parsed.getAmount());
        assertTrue(parsed.isAmountFromQr());
        assertEquals("INR", parsed.getCurrency());
        assertEquals("TXN123", parsed.getTransactionReference());
        assertEquals("5411", parsed.getMerchantCode());
    }

    @Test
    void parseUpiUri_rejectsNonUpiOrMissingPa() {
        assertThrows(BadRequestException.class,
                () -> UpiNormalizer.parseUpiUri("https://example.com/pay"));
        assertThrows(BadRequestException.class,
                () -> UpiNormalizer.parseUpiUri("upi://pay?pn=NoPa&am=100"));
        assertThrows(BadRequestException.class,
                () -> UpiNormalizer.parseUpiUri("upi://pay?pa=valid@upi&am=abc"));
    }
}
