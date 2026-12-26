package com.example.emergencyapp;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SosRulesTest {
    @Test
    public void heartRateLimits() {
        assertTrue(SosRules.isAbnormalHeartRate(59));
        assertFalse(SosRules.isAbnormalHeartRate(60));
        assertFalse(SosRules.isAbnormalHeartRate(120));
        assertTrue(SosRules.isAbnormalHeartRate(121));
    }

    @Test
    public void phoneNumbers() {
        assertTrue(SosRules.isValidPhone("+20 100 123-4567"));
        assertTrue(SosRules.isValidPhone("123"));
        assertFalse(SosRules.isValidPhone(""));
        assertFalse(SosRules.isValidPhone("12"));
        assertFalse(SosRules.isValidPhone("call mom"));
    }
}
