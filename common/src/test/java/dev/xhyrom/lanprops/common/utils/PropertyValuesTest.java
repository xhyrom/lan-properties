package dev.xhyrom.lanprops.common.utils;

import org.junit.Test;

import static org.junit.Assert.*;

public class PropertyValuesTest {
    @Test
    public void rejectsPartialAndOverflowingNumbersWithoutCrashing() {
        assertTrue(PropertyValues.validNumber("network-compression-threshold", "-1", int.class));
        assertFalse(PropertyValues.validNumber("rate-limit", "-", int.class));
        assertFalse(PropertyValues.validNumber("rate-limit", "", int.class));
        assertFalse(PropertyValues.validNumber("rate-limit", "2147483648", int.class));
        assertTrue(PropertyValues.validNumber("max-tick-time", "2147483648", long.class));
        assertFalse(PropertyValues.validNumber("max-tick-time", "9223372036854775808", long.class));
    }

    @Test
    public void onlyOffersPortsAcceptedByTheLanScreen() {
        assertFalse(PropertyValues.validNumber("server-port", "1023", int.class));
        assertTrue(PropertyValues.validNumber("server-port", "1024", int.class));
        assertTrue(PropertyValues.validNumber("server-port", "65535", int.class));
        assertFalse(PropertyValues.validNumber("server-port", "65536", int.class));
    }
}
