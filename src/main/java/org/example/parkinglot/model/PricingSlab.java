package org.example.parkinglot.model;

import java.math.BigDecimal;
import java.util.UUID;

public class PricingSlab {

    private final String id;
    private final String buildingId;
    private final VehicleType vehicleType;
    private final int fromHour;
    // null means the slab is open-ended (no upper bound)
    private final Integer toHour;
    private final BigDecimal ratePerHour;

    public PricingSlab(String buildingId, VehicleType vehicleType,
                       int fromHour, Integer toHour, BigDecimal ratePerHour) {
        this.id = UUID.randomUUID().toString();
        this.buildingId = buildingId;
        this.vehicleType = vehicleType;
        this.fromHour = fromHour;
        this.toHour = toHour;
        this.ratePerHour = ratePerHour;
    }

    public String getId() {
        return id;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public int getFromHour() {
        return fromHour;
    }

    public Integer getToHour() {
        return toHour;
    }

    public BigDecimal getRatePerHour() {
        return ratePerHour;
    }
}
