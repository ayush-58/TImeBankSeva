package com.timebankseva.model;

import java.math.BigDecimal;

/**
 * Interface for objects representing measurable Time Credits (1 hour = 1 credit).
 */
public interface Valuable {
    BigDecimal getCreditValue();

    default String describeCreditValue() {
        BigDecimal val = getCreditValue();
        return (val != null ? val.stripTrailingZeros().toPlainString() : "0") + " Time Credit(s)";
    }
}
