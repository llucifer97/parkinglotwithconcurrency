package org.example.parkinglot.model;

/**
 * Lifecycle states of a {@link ParkingSlot}.
 *
 * <p>Normal flow: AVAILABLE → OCCUPIED (on vehicle entry via CAS in
 * {@link org.example.parkinglot.repository.inmemory.InMemoryParkingSlotRepository#occupySlot})
 * → AVAILABLE again (on confirmed exit via {@code freeSlot}).
 *
 * <p>RESERVED is available for future pre-booking flows where a slot is held
 * before a vehicle physically arrives. OUT_OF_SERVICE takes a slot offline for
 * maintenance without removing it from the data model.
 *
 * <p>The CAS check in {@code occupySlot} validates that status equals AVAILABLE,
 * so slots in any other state are automatically rejected during slot acquisition.
 */
public enum SlotStatus {
    AVAILABLE,
    OCCUPIED,
    // Held for a pre-booked vehicle; not yet physically occupied.
    RESERVED,
    // Temporarily unavailable (e.g. under repair); excluded from availability queries.
    OUT_OF_SERVICE
}
