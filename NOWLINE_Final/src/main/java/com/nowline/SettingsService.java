package com.nowline;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Scanner;
import java.util.Set;

public class SettingsService {
    private static final String[] CATEGORIES =
            {"national", "international", "politics", "sports", "awards", "finance", "science"};

    public void menu(int userId, Scanner sc) {
        while (true) {
            System.out.println("\n========== SETTINGS ==========");
            System.out.println("1. Personalize news interests");
            System.out.println("2. View my preferences");
            System.out.println("0. Back");
            System.out.print("Enter choice: ");
            String choice = sc.nextLine().trim();
            if (choice.equals("0")) return;
            if (choice.equals("1")) update(userId, sc);
            else if (choice.equals("2")) view(userId);
            else System.out.println("Invalid choice.");
        }
    }

    private void update(int userId, Scanner sc) {
        System.out.println("Available: " + String.join(", ", CATEGORIES));
        System.out.print("Enter preferred categories separated by commas (0 to cancel): ");
        String input = sc.nextLine();
        if (input.trim().equals("0")) return;
        Set<String> selected = new LinkedHashSet<>();
        for (String item : input.toLowerCase().split(",")) {
            String category = item.trim();
            if (Arrays.asList(CATEGORIES).contains(category)) selected.add(category);
            else if (!category.isEmpty()) System.out.println("Ignored unknown category: " + category);
        }

        if (selected.isEmpty()) {
            System.out.println("No valid category selected. Existing preferences were not changed.");
            return;
        }

        String delete = "DELETE FROM user_preferences WHERE user_id=?";
        String insert = "INSERT INTO user_preferences(user_id,category) VALUES(?,?)";
        Connection connection = null;
        try {
            connection = DB.open();
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(delete)) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = connection.prepareStatement(insert)) {
                for (String category : selected) {
                    ps.setInt(1, userId);
                    ps.setString(2, category);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            connection.commit();
            System.out.println("Preferences updated: " + String.join(", ", selected));
        } catch (SQLException e) {
            if (connection != null) {
                try { connection.rollback(); } catch (SQLException rollbackError) {
                    System.out.println("Rollback failed: " + rollbackError.getMessage());
                }
            }
            System.out.println("Could not update preferences: " + e.getMessage());
        } finally {
            if (connection != null) {
                try { connection.close(); }
                catch (SQLException e) { System.out.println("Could not close connection: " + e.getMessage()); }
            }
        }
    }

    private void view(int userId) {
        String sql = "SELECT category FROM user_preferences WHERE user_id=? ORDER BY category";
        try (Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("Your interests:");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("- " + rs.getString(1));
                }
                if (!found) System.out.println("No preferences selected.");
            }
        } catch (SQLException e) {
            System.out.println("Could not load preferences: " + e.getMessage());
        }
    }
}
