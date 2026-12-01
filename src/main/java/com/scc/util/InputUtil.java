package com.scc.util;

import java.util.Scanner;

/** Shared, crash-proof console input helpers (util layer). Invalid entries re-prompt instead of throwing. */
public final class InputUtil {
    private InputUtil() {}

    /** Keeps asking until the user types a valid whole number. Never throws. */
    public static int readInt(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number (digits only).");
            }
        }
    }

    /** Keeps asking until the user types something that is not blank. Returns the trimmed text. */
    public static String readNonEmpty(Scanner scanner, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) {
                return input;
            }
            System.out.println("Input cannot be empty. Please try again.");
        }
    }
}
