package org.example.parkinglot.repository.inmemory;

import org.example.parkinglot.model.PricingSlab;
import org.example.parkinglot.model.VehicleType;
import org.example.parkinglot.repository.PricingSlabRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory implementation of {@link PricingSlabRepository} backed by a
 * {@link ConcurrentHashMap} keyed on slab id. Slabs are filtered in memory
 * and sorted by {@code fromHour} ascending on each read.
 */
public class InMemoryPricingSlabRepository implements PricingSlabRepository {

    private final ConcurrentHashMap<String, PricingSlab> slabs = new ConcurrentHashMap<>();

    /**
     * Seeds the repository with a pricing slab. Intended for test/demo setup only.
     *
     * @param slab the slab to add
     */
    public void addSlab(PricingSlab slab) {
        slabs.put(slab.getId(), slab);
    }

    @Override
    public List<PricingSlab> findByBuildingAndVehicleType(String buildingId, VehicleType vehicleType) {
        return slabs.values().stream()
                .filter(slab -> buildingId.equals(slab.getBuildingId()))
                .filter(slab -> vehicleType.equals(slab.getVehicleType()))
                .sorted(Comparator.comparingInt(PricingSlab::getFromHour))
                .collect(Collectors.toList());
    }
}
