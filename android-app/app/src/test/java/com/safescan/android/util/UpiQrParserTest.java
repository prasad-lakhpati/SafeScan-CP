package com.safescan.android.util;

import org.junit.Test;

import static org.junit.Assert.*;

public class UpiQrParserTest {

    @Test
    public void parse_validUpiUri_extractsFields() {
        UpiQrParser.ParsedQrResult res = UpiQrParser.parse(
                "upi://pay?pa=ShopOne@okicici&pn=Shop%20One&am=250.00&cu=INR&tr=REF1&mc=5411");

        assertTrue(res.valid);
        assertEquals("shopone@okicici", res.upiId);
        assertEquals("Shop One", res.receiverName);
        assertEquals("250.00", res.amount);
        assertEquals("INR", res.currency);
        assertEquals("REF1", res.transactionReference);
        assertEquals("5411", res.merchantCode);
    }

    @Test
    public void parse_nonUpiQr_returnsInvalid() {
        UpiQrParser.ParsedQrResult res = UpiQrParser.parse("https://evil.example.com/login");
        assertFalse(res.valid);
        assertNotNull(res.errorMessage);
    }

    @Test
    public void parse_missingPa_returnsInvalid() {
        UpiQrParser.ParsedQrResult res = UpiQrParser.parse("upi://pay?pn=Someone&am=100");
        assertFalse(res.valid);
    }

    @Test
    public void parse_invalidAmount_returnsInvalid() {
        UpiQrParser.ParsedQrResult res = UpiQrParser.parse("upi://pay?pa=test@upi&am=-50");
        assertFalse(res.valid);
    }

    @Test
    public void isValidUpiId_validatesFormat() {
        assertTrue(UpiQrParser.isValidUpiId("user.name@okaxis"));
        assertFalse(UpiQrParser.isValidUpiId("invalid-upi"));
    }
}
