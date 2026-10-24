package com.nowline;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class AdminService {
    private final UserRepository users = new UserRepository();
    private final QuizService quiz = new QuizService();
    private final ArticleRepository articles = new ArticleRepository();
    private final NewsService news = new NewsService();

    public void menu(Scanner sc) {
        while (true) {
            System.out.println("\n========== NOWLINE | ADMIN ==========");
            System.out.println("1. User management\n2. User quiz attempts & preferences\n3. Activity overview\n4. Cached news\n0. Logout");

            try {
                switch (Input.ask(sc, "Enter choice: ")) {
                    case "1" -> userMenu(sc);
                    case "2" -> {
                        User u = selectUser(sc);
                        if (u != null) details(u, sc);
                    }
                    case "3" -> report();
                    case "4" -> newsMenu(sc);
                    case "0" -> { return; }
                    default -> System.out.println("Invalid choice.");
                }
            } catch (SQLException e) {
                System.out.println("Admin action failed: " + e.getMessage());
            }
        }
    }

    private void userMenu(Scanner sc) throws SQLException {
        while (true) {
            System.out.println("\n========== USER MANAGEMENT ==========");
            System.out.println("1. List users\n2. Search by name/email\n3. Activate/deactivate account\n4. Enable/disable quiz access\n0. Back");

            String choice = Input.ask(sc, "Enter choice: ");

            switch (choice) {
                case "1" -> listUsers("");
                case "2" -> listUsers(Input.ask(sc, "Search: "));

                case "3", "4" -> {
                    User u = selectUser(sc);
                    if (u == null) continue;

                    String action = Input.ask(sc,
                            "1. Enable  2. Disable  0. Cancel\nEnter choice: ");

                    if (action.equals("0")) continue;

                    if (!action.equals("1") && !action.equals("2")) {
                        System.out.println("Invalid choice.");
                        continue;
                    }

                    users.setAccess(
                            u.getId(),
                            choice.equals("4"),
                            action.equals("1")
                    );

                    System.out.println("Access updated for " + u.getName());
                }

                case "0" -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void listUsers(String term) throws SQLException {
        String sql = "SELECT user_id,name,email,is_active,quiz_enabled "
                + "FROM users WHERE (name LIKE ? OR email LIKE ?) "
                + "AND LOWER(email) <> LOWER(?) ORDER BY name,user_id";

        try (Connection c = DB.open();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, "%" + term + "%");
            ps.setString(2, "%" + term + "%");
            ps.setString(3, AuthService.ADMIN_EMAIL);

            try (ResultSet rs = ps.executeQuery()) {
                int count = 0;

                while (rs.next()) {
                    count++;

                    System.out.printf(
                            "%d | %s | %s | Account: %s | Quiz: %s%n",
                            rs.getInt(1),
                            rs.getString(2),
                            rs.getString(3),
                            rs.getBoolean(4) ? "ACTIVE" : "DISABLED",
                            rs.getBoolean(5) ? "ENABLED" : "DISABLED"
                    );
                }

                System.out.println("Users found: " + count);
            }
        }
    }

    private User selectUser(Scanner sc) throws SQLException {
        listUsers("");

        try {
            int id = Integer.parseInt(
                    Input.ask(sc, "Enter user ID (0 to cancel): ")
            );

            if (id == 0) return null;

            User u = users.findById(id);

            if (u == null) {
                System.out.println("User not found.");
                return null;
            }

            // Protect admin account
            if (AuthService.ADMIN_EMAIL.equalsIgnoreCase(u.getEmail())) {
                System.out.println("Cannot manage admin account.");
                return null;
            }

            return u;

        } catch (NumberFormatException e) {
            System.out.println("Invalid ID.");
            return null;
        }
    }

    private void details(User u, Scanner sc) throws SQLException {
        System.out.println("\nUser: " + u.getName() + " | " + u.getEmail());

        String sql = "SELECT category FROM user_preferences "
                + "WHERE user_id=? ORDER BY category";

        try (Connection c = DB.open();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, u.getId());

            try (ResultSet rs = ps.executeQuery()) {
                List<String> prefs = new ArrayList<>();

                while (rs.next()) {
                    prefs.add(rs.getString(1));
                }

                System.out.println("Preferences: "
                        + (prefs.isEmpty() ? "None" : String.join(", ", prefs)));
            }
        }

        quiz.history(u.getId(), sc);
    }

    private void report() throws SQLException {
        List<User> all = users.findAll();

        // Exclude admin from user activity report
        all.removeIf(u ->
                AuthService.ADMIN_EMAIL.equalsIgnoreCase(u.getEmail()));

        System.out.println("Total users: " + all.size());

        for (User u : all) {
            List<QuizAttempt> attempts = quiz.loadAttempts(u.getId());

            double avg = attempts.stream()
                    .mapToDouble(QuizAttempt::getPercentage)
                    .average()
                    .orElse(0);

            System.out.printf(
                    "%s | %d attempts | Avg %.1f%% | Account %s%n",
                    u.getName(),
                    attempts.size(),
                    avg,
                    users.isActive(u.getId()) ? "active" : "disabled"
            );
        }
    }

    private void newsMenu(Scanner sc) throws SQLException {
        while (true) {
            System.out.println("\n========== CACHED NEWS ==========");
            System.out.println("1. View cached articles\n2. Refresh latest headlines\n3. Export CSV\n0. Back");

            switch (Input.ask(sc, "Enter choice: ")) {
                case "1" -> articles.findAll().stream()
                        .limit(30)
                        .forEach(a -> System.out.println(
                                a.getId() + " | "
                                + a.getTitle() + " | "
                                + a.getSource()
                        ));

                case "2" -> news.refreshForAdmin("top");
                case "3" -> exportNews();
                case "0" -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void exportNews() throws SQLException {
        File folder = new File("exports");
        folder.mkdirs();

        try (BufferedWriter writer = new BufferedWriter(
                new FileWriter(
                        new File(folder, "cached_news.csv"),
                        java.nio.charset.StandardCharsets.UTF_8))) {

            writer.write("id,title,category,source,url\n");

            for (Article a : articles.findAll()) {
                writer.write(
                        a.getId() + ","
                        + csv(a.getTitle()) + ","
                        + csv(a.getCategory()) + ","
                        + csv(a.getSource()) + ","
                        + csv(a.getUrl())
                );

                writer.newLine();
            }

            System.out.println("Exported to exports/cached_news.csv");

        } catch (IOException e) {
            System.out.println("Export failed: " + e.getMessage());
        }
    }

    private String csv(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }
}
