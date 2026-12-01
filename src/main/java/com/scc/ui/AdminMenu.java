package com.scc.ui;

import com.scc.dao.ActivityLogDao;
import com.scc.dao.UserDao;
import com.scc.model.ActivityLog;
import com.scc.model.User;
import com.scc.util.InputUtil;

import java.util.List;
import java.util.Scanner;

public class AdminMenu {
    private final UserDao userDao;
    private final ActivityLogDao activityLogDao;
    private final Scanner scanner;
    private final User currentAdmin;

    public AdminMenu(UserDao userDao, ActivityLogDao activityLogDao, Scanner scanner, User currentAdmin) {
        this.userDao = userDao;
        this.activityLogDao = activityLogDao;
        this.scanner = scanner;
        this.currentAdmin = currentAdmin;
    }

    public void showMenu() {
        int choice;
        do {
            System.out.println("\n=== SYSTEM ADMINISTRATOR MENU ===");
            System.out.println("1. View All System Users");
            System.out.println("2. View Pending Registrations");
            System.out.println("3. Approve User Account");
            System.out.println("4. Update User Role & Status");
            System.out.println("5. View System Audit Logs");
            System.out.println("6. Logout");

            choice = readIntInput("Choose an option: ");

            switch (choice) {
                case 1 -> viewAllUsers();
                case 2 -> viewPendingUsers();
                case 3 -> approveUserAccount();
                case 4 -> updateUserRoleAndStatus();
                case 5 -> auditLogMenu();
                case 6 -> System.out.println("Logging out from Admin session...");
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (choice != 6);
    }

    // ===================== INPUT VALIDATION WRAPPERS =====================

    /** Keeps asking until the user types a valid whole number. Never throws. */
    private int readIntInput(String prompt) {
        return InputUtil.readInt(scanner, prompt);
    }

    /** Returns a valid role in UPPERCASE, or null if the admin enters 0 to cancel. */
    private String readValidRole() {
        while (true) {
            System.out.println("Valid roles: FRONT DESK AGENT, HOUSEKEEPING SUPERVISOR, SYSTEM ADMINISTRATOR");
            System.out.print("Enter new role (or 0 to cancel): ");
            String input = scanner.nextLine().trim().toUpperCase();

            if (input.equals("0")) {
                return null;
            }
            if (input.equals("FRONT DESK AGENT")
                    || input.equals("HOUSEKEEPING SUPERVISOR")
                    || input.equals("SYSTEM ADMINISTRATOR")) {
                return input;
            }
            System.out.println("Invalid role. Please type one of the valid roles exactly as shown.");
        }
    }

    /** Returns a valid status in UPPERCASE, or null if the admin enters 0 to cancel. */
    private String readValidStatus() {
        while (true) {
            System.out.println("Valid statuses: APPROVED, PENDING");
            System.out.print("Enter new status (or 0 to cancel): ");
            String input = scanner.nextLine().trim().toUpperCase();

            if (input.equals("0")) {
                return null;
            }
            if (input.equals("APPROVED") || input.equals("PENDING")) {
                return input;
            }
            System.out.println("Invalid status. Please type APPROVED or PENDING.");
        }
    }

    // ===================== MENU ACTIONS =====================

    private void viewAllUsers() {
        List<User> users = userDao.getAllUsers();
        printUserTable(users, "ALL SYSTEM USERS");
    }

    private void viewPendingUsers() {
        List<User> users = userDao.getPendingUsers();
        printUserTable(users, "PENDING REGISTRATIONS");
    }

    private void approveUserAccount() {
        List<User> pendingUsers = userDao.getPendingUsers();
        if (pendingUsers.isEmpty()) {
            System.out.println("\nNo pending registrations found.");
            return;
        }

        printUserTable(pendingUsers, "PENDING ACCOUNTS AVAILABLE FOR APPROVAL");

        int targetId = readIntInput("Enter Target User ID to approve (or enter 0 to cancel): ");

        if (targetId == 0) {
            System.out.println("Approval action cancelled.");
            return;
        }

        boolean existsInPending = pendingUsers.stream().anyMatch(u -> u.getUserId() == targetId);
        if (!existsInPending) {
            System.out.println("Error: User ID " + targetId + " is not found in the pending list.");
            return;
        }

        boolean success = userDao.approveUser(currentAdmin.getUserId(), targetId);
        if (success) {
            System.out.println("Success: User ID " + targetId + " has been updated to 'APPROVED'.");
        } else {
            System.out.println("Failed to approve user account.");
        }
    }

    private void updateUserRoleAndStatus() {
        List<User> users = userDao.getAllUsers();
        printUserTable(users, "ALL SYSTEM USERS");

        int targetUserId = readIntInput("Enter Target User ID to update (or enter 0 to cancel): ");
        if (targetUserId == 0) {
            System.out.println("Update cancelled.");
            return;
        }

        // Self-edit restriction
        if (targetUserId == currentAdmin.getUserId()) {
            System.out.println("WARNING: Modifying the currently active admin account is restricted.");
            return;
        }

        boolean exists = users.stream().anyMatch(u -> u.getUserId() == targetUserId);
        if (!exists) {
            System.out.println("Error: User ID " + targetUserId + " was not found.");
            return;
        }

        String newRole = readValidRole();
        if (newRole == null) {
            System.out.println("Update cancelled.");
            return;
        }

        String newStatus = readValidStatus();
        if (newStatus == null) {
            System.out.println("Update cancelled.");
            return;
        }

        boolean success = userDao.updateUserRoleAndStatus(currentAdmin.getUserId(), targetUserId, newRole, newStatus);
        if (success) {
            System.out.println("Success: User ID " + targetUserId + " updated to role '"
                    + newRole + "' and status '" + newStatus + "'.");
        } else {
            System.out.println("Failed to update user account.");
        }
    }

    // ===================== AUDIT LOG MENU (Deliverable 8) =====================

    private void auditLogMenu() {
        int choice;
        do {
            System.out.println("\n=== SYSTEM AUDIT LOGS ===");
            System.out.println("1. View All System Logs");
            System.out.println("2. Filter Logs by User ID");
            System.out.println("3. Clear All Logs");
            System.out.println("4. Back to Admin Menu");

            choice = readIntInput("Choose an option: ");

            switch (choice) {
                case 1 -> printLogTable(activityLogDao.getAllLogs(), "ALL SYSTEM AUDIT LOGS");
                case 2 -> filterLogsByUser();
                case 3 -> clearLogs();
                case 4 -> System.out.println("Returning to Admin menu...");
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (choice != 4);
    }

    private void filterLogsByUser() {
        int userId = readIntInput("Enter User ID to filter by (or enter 0 to cancel): ");
        if (userId == 0) {
            System.out.println("Filter cancelled.");
            return;
        }
        printLogTable(activityLogDao.getLogsByUserId(userId), "AUDIT LOGS FOR USER ID " + userId);
    }

    /** Safe clear: needs the admin to type CONFIRM, and the clear itself is logged afterwards. */
    private void clearLogs() {
        System.out.println("WARNING: This permanently deletes ALL audit log records.");
        System.out.print("Type CONFIRM to proceed (anything else cancels): ");
        String answer = scanner.nextLine().trim();
        if (!answer.equals("CONFIRM")) {
            System.out.println("Clear cancelled. No logs were deleted.");
            return;
        }
        int deleted = activityLogDao.clearAllLogs();
        if (deleted < 0) {
            System.out.println("Failed to clear logs.");
            return;
        }
        activityLogDao.logAction(currentAdmin.getUserId(), "LOGS_CLEARED",
                "Admin [" + currentAdmin.getUserId() + "] cleared " + deleted + " audit log record(s)");
        System.out.println("Success: " + deleted + " log record(s) cleared.");
    }

    private static final int DESC_WIDTH = 35;
    private static final String LOG_FORMAT = "%-5s | %-8s | %-18s | %-35s | %-20s%n";
    private static final String LOG_LINE = "=".repeat(5 + 3 + 8 + 3 + 18 + 3 + DESC_WIDTH + 3 + 20);

    /** Aligned console table; long descriptions wrap onto extra lines so columns never shift. */
    private void printLogTable(List<ActivityLog> logs, String title) {
        System.out.println("\n" + LOG_LINE);
        System.out.println(" " + title);
        System.out.println(LOG_LINE);
        if (logs.isEmpty()) {
            System.out.println(" No log records found.");
            System.out.println(LOG_LINE);
            return;
        }
        System.out.printf(LOG_FORMAT, "ID", "User ID", "Action Type", "Description", "Timestamp");
        System.out.println("-".repeat(LOG_LINE.length()));
        for (ActivityLog log : logs) {
            String desc = log.description();
            boolean first = true;
            do {
                String chunk = desc.length() > DESC_WIDTH ? desc.substring(0, DESC_WIDTH) : desc;
                desc = desc.substring(chunk.length()).stripLeading();
                if (first) {
                    System.out.printf(LOG_FORMAT, log.id(), log.userId(), log.actionType(), chunk, log.timestamp());
                } else {
                    System.out.printf(LOG_FORMAT, "", "", "", chunk, "");
                }
                first = false;
            } while (!desc.isEmpty());
        }
        System.out.println(LOG_LINE);
    }

    // Structured table rendering helper
    private void printUserTable(List<User> users, String title) {
        System.out.println("\n=========================================================================");
        System.out.println(" " + title);
        System.out.println("=========================================================================");
        if (users.isEmpty()) {
            System.out.println(" No records found.");
            System.out.println("=========================================================================");
            return;
        }

        String format = "| %-8s | %-20s | %-25s | %-10s |%n";
        System.out.printf(format, "User ID", "Username", "Role", "Status");
        System.out.println("|----------|----------------------|---------------------------|------------|");
        for (User user : users) {
            System.out.printf(format,
                    user.getUserId(),
                    user.getUsername(),
                    user.getRole(),
                    user.getStatus()
            );
        }
        System.out.println("=========================================================================");
    }
}
