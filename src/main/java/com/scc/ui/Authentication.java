package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.ReservationDao;
import com.scc.dao.UserDao;
import com.scc.model.User;
import com.scc.util.InputUtil;
import com.scc.util.Roles;

import java.util.Scanner;

public class Authentication {
    private final UserDao userDao;
    private final ActivityLogDao activityLogDao;
    private final ReservationDao reservationDao;
    private final Scanner scanner;

    public Authentication(UserDao userDao, ActivityLogDao activityLogDao,
                          ReservationDao reservationDao, Scanner scanner) {
        this.userDao = userDao;
        this.activityLogDao = activityLogDao;
        this.reservationDao = reservationDao;
        this.scanner = scanner;
    }

    public void start() {
        int choice;
        do {
            System.out.println("\n=== HOTEL RESERVATION SYSTEM MENU ===");
            System.out.println("1. Register Account");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            choice = readInt("Choose an option: ");

            switch (choice) {
                case 1 -> handleRegistration();
                case 2 -> handleLogin();
                case 3 -> System.out.println("Exiting application. Goodbye!");
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (choice != 3);
    }

    /** Crash-proof integer reader (letters/symbols are rejected and re-prompted). */
    private int readInt(String prompt) {
        return InputUtil.readInt(scanner, prompt);
    }

    private void handleRegistration() {
        String username = InputUtil.readNonEmpty(scanner, "Enter username: ");
        String password = InputUtil.readNonEmpty(scanner, "Enter password: ");

        String role = null;
        while (role == null) {
            System.out.println("Select Role:");
            System.out.println("1. Front Desk Agent");
            System.out.println("2. Housekeeping Supervisor");
            System.out.println("3. System Administrator");
            int roleChoice = readInt("Choose role option: ");
            role = switch (roleChoice) {
                case 1 -> Roles.FRONT_DESK;
                case 2 -> Roles.HOUSEKEEPING;
                case 3 -> Roles.ADMIN;
                default -> null;
            };
            if (role == null) {
                System.out.println("Invalid role option. Please choose 1, 2, or 3.");
            }
        }

        boolean success = userDao.registerUser(username, password, role);
        if (success) {
            System.out.println("Account registered successfully! Status is PENDING until an Admin approves it.");
        } else {
            System.out.println("Registration failed.");
        }
    }

    private void handleLogin() {
        String username = InputUtil.readNonEmpty(scanner, "Enter username: ");
        String password = InputUtil.readNonEmpty(scanner, "Enter password: ");

        User user = userDao.login(username, password);
        if (user == null) {
            System.out.println("Invalid username or password.");
            return;
        }

        // [RBAC] Accounts must be APPROVED by an Admin before they can access the system
        if (!Roles.isApproved(user.getStatus())) {
            System.out.println("\nACCESS DENIED: Your account status is " + user.getStatus()
                    + ". An Administrator must approve it before you can log in.");
            activityLogDao.logAction(user.getUserId(), "LOGIN_BLOCKED",
                    "Blocked login for " + user.getUsername() + " (ID: " + user.getUserId()
                            + ") - account status is " + user.getStatus() + ".");
            return;
        }

        System.out.println("\nLogin Successful!");
        System.out.println("Welcome, " + user.getUsername() + " | Role: " + user.getRole() + " | Status: " + user.getStatus());

        // Audit: successful login
        activityLogDao.logAction(user.getUserId(), "USER_LOGIN",
                "User " + user.getUsername() + " (ID: " + user.getUserId() + ") logged in.");

        // [RBAC] Route to the menu for this role only (case-insensitive: Admin-edited roles are UPPERCASE)
        if (Roles.isAdmin(user.getRole())) {
            new AdminMenu(userDao, activityLogDao, scanner, user).showMenu();
        } else if (Roles.isFrontDesk(user.getRole())) {
            new FrontDeskMenu(reservationDao, scanner, user).showMenu();
        } else {
            runStandardUserSession(user);
        }

        // Audit: logout (runs once the role menu returns)
        logout(user);
    }

    private void runStandardUserSession(User user) {
        int sessionChoice;
        do {
            System.out.println("\n--- USER SESSION (" + user.getRole() + ") ---");
            System.out.println("1. Logout");
            sessionChoice = readInt("Choose option: ");
        } while (sessionChoice != 1);
    }

    /** Records the logout in the audit trail and confirms to the user. */
    private void logout(User user) {
        activityLogDao.logAction(user.getUserId(), "USER_LOGOUT",
                "User " + user.getUsername() + " (ID: " + user.getUserId() + ") logged out.");
        System.out.println("Logged out successfully.");
    }
}
