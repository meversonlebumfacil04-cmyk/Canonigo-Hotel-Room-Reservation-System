package com.scc.ui;

import com.scc.dao.ReservationDao;
import com.scc.model.Reservation;
import com.scc.model.User;
import com.scc.util.InputUtil;

import java.util.List;
import java.util.Scanner;

/** Front Desk Agent menu: the hotel's core business process (create reservation, update its status). */
public class FrontDeskMenu {
    private final ReservationDao reservationDao;
    private final Scanner scanner;
    private final User currentUser;

    private static final String[] ROOM_TYPES = {"Standard", "Deluxe", "Suite"};
    private static final double[] ROOM_RATES = {1500.00, 2500.00, 4500.00};

    public FrontDeskMenu(ReservationDao reservationDao, Scanner scanner, User currentUser) {
        this.reservationDao = reservationDao;
        this.scanner = scanner;
        this.currentUser = currentUser;
    }

    public void showMenu() {
        int choice;
        do {
            System.out.println("\n=== FRONT DESK AGENT MENU ===");
            System.out.println("1. Create Reservation");
            System.out.println("2. View All Reservations");
            System.out.println("3. Update Reservation Status");
            System.out.println("4. Logout");
            choice = readInt("Choose an option: ");

            switch (choice) {
                case 1 -> createReservation();
                case 2 -> printReservations(reservationDao.getAllReservations());
                case 3 -> updateReservationStatus();
                case 4 -> System.out.println("Logging out from Front Desk session...");
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (choice != 4);
    }

    private int readInt(String prompt) {
        return InputUtil.readInt(scanner, prompt);
    }

    private void createReservation() {
        String guest;
        do {
            System.out.print("Enter guest name (or 0 to cancel): ");
            guest = scanner.nextLine().trim();
            if (guest.equals("0")) {
                System.out.println("Reservation cancelled.");
                return;
            }
            if (guest.isEmpty()) {
                System.out.println("Guest name cannot be empty.");
            }
        } while (guest.isEmpty());

        int room;
        do {
            System.out.println("Room types:");
            for (int i = 0; i < ROOM_TYPES.length; i++) {
                System.out.printf("%d. %s (P%,.2f per night)%n", i + 1, ROOM_TYPES[i], ROOM_RATES[i]);
            }
            room = readInt("Choose room type (or 0 to cancel): ");
            if (room == 0) {
                System.out.println("Reservation cancelled.");
                return;
            }
            if (room < 1 || room > ROOM_TYPES.length) {
                System.out.println("Invalid room type.");
            }
        } while (room < 1 || room > ROOM_TYPES.length);

        int nights;
        do {
            nights = readInt("Number of nights (or 0 to cancel): ");
            if (nights == 0) {
                System.out.println("Reservation cancelled.");
                return;
            }
            if (nights < 0 || nights > 365) {
                System.out.println("Nights must be between 1 and 365.");
            }
        } while (nights < 0 || nights > 365);

        double total = ROOM_RATES[room - 1] * nights;
        int id = reservationDao.createReservation(currentUser.getUserId(), guest,
                ROOM_TYPES[room - 1], nights, total);
        if (id > 0) {
            System.out.printf("SUCCESS: Reservation #%d created for %s - Total: P%,.2f (Status: BOOKED)%n",
                    id, guest, total);
        } else {
            System.out.println("Failed to create reservation.");
        }
    }

    private void updateReservationStatus() {
        List<Reservation> all = reservationDao.getAllReservations();
        printReservations(all);
        if (all.isEmpty()) {
            return;
        }
        int id = readInt("Enter Reservation ID to update (or 0 to cancel): ");
        if (id == 0) {
            System.out.println("Update cancelled.");
            return;
        }
        Reservation res = all.stream().filter(r -> r.id() == id).findFirst().orElse(null);
        if (res == null) {
            System.out.println("Error: Reservation #" + id + " was not found.");
            return;
        }
        List<String> options = res.allowedNextStatuses();
        if (options.isEmpty()) {
            System.out.println("Reservation #" + id + " is " + res.status() + " and can no longer be changed.");
            return;
        }
        System.out.println("Current status: " + res.status() + ". Move to:");
        for (int i = 0; i < options.size(); i++) {
            System.out.println((i + 1) + ". " + options.get(i));
        }
        int pick;
        do {
            pick = readInt("Choose new status (or 0 to cancel): ");
            if (pick == 0) {
                System.out.println("Update cancelled.");
                return;
            }
            if (pick < 1 || pick > options.size()) {
                System.out.println("Invalid choice.");
            }
        } while (pick < 1 || pick > options.size());

        String newStatus = options.get(pick - 1);
        if (reservationDao.updateStatus(currentUser.getUserId(), id, newStatus)) {
            System.out.println("Success: Reservation #" + id + " status changed from "
                    + res.status() + " to " + newStatus + ".");
        } else {
            System.out.println("Failed to update reservation.");
        }
    }

    private void printReservations(List<Reservation> list) {
        String line = "=".repeat(86);
        System.out.println("\n" + line);
        System.out.println(" RESERVATIONS");
        System.out.println(line);
        if (list.isEmpty()) {
            System.out.println(" No reservations found.");
            System.out.println(line);
            return;
        }
        String fmt = "| %-4s | %-20s | %-9s | %-6s | %-12s | %-12s |%n";
        System.out.printf(fmt, "ID", "Guest", "Room", "Nights", "Total (P)", "Status");
        System.out.println("|------|----------------------|-----------|--------|--------------|--------------|");
        for (Reservation r : list) {
            System.out.printf(fmt, r.id(), r.guestName(), r.roomType(), r.nights(),
                    String.format("%,.2f", r.totalAmount()), r.status());
        }
        System.out.println(line);
    }
}
