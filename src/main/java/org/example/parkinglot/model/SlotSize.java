package org.example.parkinglot.model;

/**
 * Physical size category of a parking slot.
 *
 * <p><b>Ordinal ordering is load-bearing.</b> The enum constants are declared in
 * ascending size order (SMALL=0, MEDIUM=1, LARGE=2) so that
 * {@link org.example.parkinglot.strategy.FallbackSlotAssignmentStrategy#selectSlot}
 * can use {@code Comparator.comparingInt(s -> s.getSlotSize().ordinal())} to pick
 * the smallest compatible slot first without any additional mapping. Changing the
 * declaration order would silently break the best-fit assignment logic.
 */
public enum SlotSize {
    SMALL,
    MEDIUM,
    LARGE
}
