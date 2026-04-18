package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.util.List;

public class PricingBreakdown {

    private final List<SlabLine> slabs;
    private final BigDecimal total;

    public PricingBreakdown(List<SlabLine> slabs, BigDecimal total) {
        this.slabs = slabs;
        this.total = total;
    }

    public List<SlabLine> getSlabs() {
        return slabs;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
