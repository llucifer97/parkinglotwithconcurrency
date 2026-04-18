package org.example.parkinglot.model;

import java.math.BigDecimal;

public class SlabLine {

    private final String slabLabel;
    private final BigDecimal rate;

    public SlabLine(String slabLabel, BigDecimal rate) {
        this.slabLabel = slabLabel;
        this.rate = rate;
    }

    public String getSlabLabel() {
        return slabLabel;
    }

    public BigDecimal getRate() {
        return rate;
    }
}
