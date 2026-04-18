package org.example;

import org.example.parkinglot.exception.DuplicateTicketException;
import org.example.parkinglot.exception.LotFullException;
import org.example.parkinglot.gateway.CashPaymentGateway;
import org.example.parkinglot.gateway.PaymentGateway;
import org.example.parkinglot.model.*;
import org.example.parkinglot.repository.inmemory.*;
import org.example.parkinglot.service.*;
import org.example.parkinglot.strategy.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {

    private static final String BUILDING_ID = "bld-001";
    private static final String FLOOR_1 = "floor-1";
    private static final String FLOOR_2 = "floor-2";

    public static void main(String[] args) throws Exception {
        System.out.println("=== Parking Lot System Demo ===\n");

        // --- Bootstrap repositories ---
        InMemoryParkingSlotRepository slotRepo = new InMemoryParkingSlotRepository();
        InMemoryParkingTicketRepository ticketRepo = new InMemoryParkingTicketRepository();
        InMemoryPaymentRepository paymentRepo = new InMemoryPaymentRepository();
        InMemoryPricingSlabRepository slabRepo = new InMemoryPricingSlabRepository();

        seedSlots(slotRepo);
        seedPricingSlabs(slabRepo);

        // --- Bootstrap strategies and gateways ---
        SlotAssignmentStrategy assignmentStrategy = new FallbackSlotAssignmentStrategy();
        PricingStrategy pricingStrategy = new HourlySlabPricingStrategy();
        PaymentGateway paymentGateway = new CashPaymentGateway();

        // --- Bootstrap services ---
        EntryService entryService = new EntryService(slotRepo, ticketRepo, assignmentStrategy);
        ExitService exitService = new ExitService(ticketRepo, slabRepo, pricingStrategy, 15);
        PaymentService paymentService = new PaymentService(paymentRepo, ticketRepo, slotRepo, paymentGateway);
        AvailabilityService availabilityService = new AvailabilityService(slotRepo);

        // =====================================================
        // Demo 1: Happy path - entry, exit, payment
        // =====================================================
        System.out.println("--- Demo 1: Happy Path ---");
        printAvailability(availabilityService);

        ParkingTicket ticket1 = entryService.issueTicket(BUILDING_ID, "KA01AB1234", VehicleType.CAR, "gate-north-1");
        System.out.println("Issued ticket: " + ticket1.getId());
        System.out.println("  Plate: " + ticket1.getLicensePlate() + ", Slot: " + ticket1.getSlotId());
        System.out.println("  Status: " + ticket1.getStatus());
        printAvailability(availabilityService);

        PricingBreakdown breakdown = exitService.initiateExit(ticket1.getId(), "gate-south-1");
        System.out.println("\nExit initiated. Fee: " + breakdown.getTotal());
        for (SlabLine line : breakdown.getSlabs()) {
            System.out.println("  " + line.getSlabLabel() + " -> " + line.getRate());
        }
        System.out.println("  Ticket status: " + ticket1.getStatus());

        Payment payment = paymentService.processPayment(
                ticket1.getId(), PaymentMethod.CASH, UUID.randomUUID().toString());
        System.out.println("\nPayment: " + payment.getStatus() + " (txn: " + payment.getGatewayTxnId() + ")");
        System.out.println("  Ticket status after payment: " + ticket1.getStatus());
        printAvailability(availabilityService);

        // =====================================================
        // Demo 2: Fallback - motorcycle in a MEDIUM slot
        // =====================================================
        System.out.println("\n--- Demo 2: Fallback Slot Assignment ---");
        List<ParkingTicket> bikeTickets = new ArrayList<ParkingTicket>();
        for (int i = 0; i < 5; i++) {
            ParkingTicket t = entryService.issueTicket(BUILDING_ID, "KA05BIKE" + i, VehicleType.MOTORCYCLE, "gate-north-1");
            bikeTickets.add(t);
        }
        System.out.println("Parked 5 motorcycles, filling all SMALL slots");
        printAvailability(availabilityService);

        ParkingTicket bikeInMedium = entryService.issueTicket(BUILDING_ID, "KA05BIKE99", VehicleType.MOTORCYCLE, "gate-north-1");
        System.out.println("Motorcycle KA05BIKE99 assigned to slot: " + bikeInMedium.getSlotId() + " (fallback to MEDIUM)");

        // Clean up
        for (ParkingTicket bt : bikeTickets) {
            exitService.initiateExit(bt.getId(), "gate-south-1");
            paymentService.processPayment(bt.getId(), PaymentMethod.CASH, UUID.randomUUID().toString());
        }
        exitService.initiateExit(bikeInMedium.getId(), "gate-south-1");
        paymentService.processPayment(bikeInMedium.getId(), PaymentMethod.CASH, UUID.randomUUID().toString());

        // =====================================================
        // Demo 3: Duplicate ticket rejection
        // =====================================================
        System.out.println("\n--- Demo 3: Duplicate Ticket Guard ---");
        ParkingTicket t = entryService.issueTicket(BUILDING_ID, "KA09DUP001", VehicleType.CAR, "gate-north-1");
        System.out.println("First ticket for KA09DUP001: " + t.getId());
        try {
            entryService.issueTicket(BUILDING_ID, "KA09DUP001", VehicleType.CAR, "gate-north-2");
            System.out.println("ERROR: should not reach here");
        } catch (DuplicateTicketException e) {
            System.out.println("Correctly rejected duplicate: " + e.getMessage());
        }
        exitService.initiateExit(t.getId(), "gate-south-1");
        paymentService.processPayment(t.getId(), PaymentMethod.CASH, UUID.randomUUID().toString());

        // =====================================================
        // Demo 4: Payment idempotency
        // =====================================================
        System.out.println("\n--- Demo 4: Payment Idempotency ---");
        ParkingTicket t2 = entryService.issueTicket(BUILDING_ID, "KA09IDEMP", VehicleType.CAR, "gate-north-1");
        exitService.initiateExit(t2.getId(), "gate-south-1");
        String idempKey = UUID.randomUUID().toString();
        Payment p1 = paymentService.processPayment(t2.getId(), PaymentMethod.CASH, idempKey);
        Payment p2 = paymentService.processPayment(t2.getId(), PaymentMethod.CASH, idempKey);
        System.out.println("First payment id:  " + p1.getId());
        System.out.println("Retry payment id:  " + p2.getId());
        System.out.println("Same object? " + (p1.getId().equals(p2.getId())));

        // =====================================================
        // Demo 5: Concurrency Stress Test
        // =====================================================
        System.out.println("\n--- Demo 5: Concurrency Stress Test ---");
        runConcurrencyTest(slotRepo, ticketRepo, assignmentStrategy);

        System.out.println("\n=== All demos complete ===");
    }

    /**
     * 20 threads race for 5 slots. Verifies:
     *  - No slot is double-assigned
     *  - Exactly 5 tickets issued, 15 rejected
     */
    private static void runConcurrencyTest(InMemoryParkingSlotRepository slotRepo,
                                            InMemoryParkingTicketRepository ticketRepo,
                                            SlotAssignmentStrategy strategy) throws Exception {
        String testBuilding = "bld-concurrency";
        for (int i = 0; i < 5; i++) {
            slotRepo.addSlot(new ParkingSlot(
                    "conc-slot-" + i, "conc-floor-1", testBuilding,
                    "C-1-" + String.format("%03d", i),
                    SlotSize.MEDIUM, SlotStatus.AVAILABLE, 0));
        }

        EntryService entryService = new EntryService(slotRepo, ticketRepo, strategy);

        int numThreads = 20;
        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        CountDownLatch startGun = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger lotFullCount = new AtomicInteger(0);
        AtomicInteger otherErrors = new AtomicInteger(0);
        ConcurrentHashMap<String, String> slotToPlate = new ConcurrentHashMap<String, String>();

        List<Future<?>> futures = new ArrayList<Future<?>>();
        for (int i = 0; i < numThreads; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                try {
                    startGun.await();
                    ParkingTicket ticket = entryService.issueTicket(
                            testBuilding, "CONC-" + idx, VehicleType.CAR, "gate-north-1");
                    successCount.incrementAndGet();

                    String prev = slotToPlate.putIfAbsent(ticket.getSlotId(), ticket.getLicensePlate());
                    if (prev != null) {
                        System.out.println("DOUBLE ASSIGNMENT DETECTED! Slot " + ticket.getSlotId()
                                + " assigned to both " + prev + " and " + ticket.getLicensePlate());
                    }
                } catch (LotFullException e) {
                    lotFullCount.incrementAndGet();
                } catch (RuntimeException e) {
                    if (e.getMessage() != null && e.getMessage().contains("Failed to assign slot")) {
                        lotFullCount.incrementAndGet();
                    } else {
                        otherErrors.incrementAndGet();
                        System.out.println("Unexpected error: " + e.getMessage());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }

        startGun.countDown();
        for (Future<?> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        executor.shutdown();

        System.out.println("Threads:           " + numThreads);
        System.out.println("Available slots:   5");
        System.out.println("Tickets issued:    " + successCount.get());
        System.out.println("Lot-full rejects:  " + lotFullCount.get());
        System.out.println("Other errors:      " + otherErrors.get());
        System.out.println("Unique slots used: " + slotToPlate.size());

        boolean pass = true;
        if (successCount.get() != 5) {
            System.out.println("FAIL: Expected exactly 5 tickets, got " + successCount.get());
            pass = false;
        }
        if (lotFullCount.get() != 15) {
            System.out.println("FAIL: Expected 15 lot-full rejects, got " + lotFullCount.get());
            pass = false;
        }
        if (slotToPlate.size() != 5) {
            System.out.println("FAIL: Expected 5 unique slots, got " + slotToPlate.size());
            pass = false;
        }
        if (otherErrors.get() != 0) {
            System.out.println("FAIL: Unexpected errors occurred");
            pass = false;
        }
        if (pass) {
            System.out.println("PASS: No double-assignments. Concurrency invariant holds.");
        }
    }

    private static void seedSlots(InMemoryParkingSlotRepository repo) {
        for (int i = 0; i < 5; i++) {
            repo.addSlot(new ParkingSlot(
                    "slot-s-" + i, FLOOR_1, BUILDING_ID, "B1-1-S" + String.format("%03d", i),
                    SlotSize.SMALL, SlotStatus.AVAILABLE, 0));
        }
        for (int i = 0; i < 5; i++) {
            repo.addSlot(new ParkingSlot(
                    "slot-m-" + i, FLOOR_1, BUILDING_ID, "B1-1-M" + String.format("%03d", i),
                    SlotSize.MEDIUM, SlotStatus.AVAILABLE, 0));
        }
        for (int i = 0; i < 3; i++) {
            repo.addSlot(new ParkingSlot(
                    "slot-l-" + i, FLOOR_2, BUILDING_ID, "B1-2-L" + String.format("%03d", i),
                    SlotSize.LARGE, SlotStatus.AVAILABLE, 0));
        }
        System.out.println("Seeded 13 slots: 5 SMALL, 5 MEDIUM, 3 LARGE");
    }

    private static void seedPricingSlabs(InMemoryPricingSlabRepository repo) {
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.CAR, 0, 2, new BigDecimal("30")));
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.CAR, 2, 4, new BigDecimal("50")));
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.CAR, 4, null, new BigDecimal("80")));
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.MOTORCYCLE, 0, null, new BigDecimal("20")));
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.TRUCK, 0, 2, new BigDecimal("60")));
        repo.addSlab(new PricingSlab(BUILDING_ID, VehicleType.TRUCK, 2, null, new BigDecimal("100")));
        System.out.println("Seeded pricing slabs for CAR, MOTORCYCLE, TRUCK\n");
    }

    private static void printAvailability(AvailabilityService svc) {
        Map<SlotSize, Long> avail = svc.getAvailability(BUILDING_ID);
        System.out.println("Availability: " + avail);
    }
}
