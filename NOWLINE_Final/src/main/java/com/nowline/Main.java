package com.nowline;

import java.util.Scanner;

public class Main {
    static String databasePassword = "";
    private static final Scanner sc = new Scanner(System.in);
    private static final AuthService auth = new AuthService();
    private static final NewsService news = new NewsService();
    private static final QuizService quiz = new QuizService();
    private static final BookmarkService bookmarks = new BookmarkService();
    private static final FavoriteService favorites = new FavoriteService();
    private static final SettingsService settings = new SettingsService();
    private static final AdminService admin = new AdminService();

    public static void main(String[] args) {
        databasePassword = System.getenv("NOWLINE_DB_PASSWORD");
        try {
            if (databasePassword == null) databasePassword = Input.password(sc, "Enter MySQL password: ");
        } catch (java.util.NoSuchElementException e) { return; }

        try {
            try (java.sql.Connection c = DB.open(); java.sql.PreparedStatement ps = c.prepareStatement("SELECT is_active,quiz_enabled FROM users LIMIT 1")) { ps.executeQuery().close(); }
            System.out.println("MySQL connected.");
        } catch (java.sql.SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
            return;
        }

        try { accountMenu(); }
        catch (java.util.NoSuchElementException e) { System.out.println("\nInput ended."); }
        finally { System.out.println("Thank you for using NOWLINE!"); }
    }

    private static void accountMenu() {
        while (true) {
            System.out.println("\n========== NOWLINE | YOUR WORLD. YOUR NEWS. ==========");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("0. Exit");
            int choice = readChoice();
            if (choice == 0) return;
            if (choice == 1) {
                User user = auth.login(sc);
                if (user != null) {
                    if (user.getId() == -1) admin.menu(sc);
                    else dashboard(user);
                }
            } else if (choice == 2) auth.register(sc);
            else System.out.println("Invalid choice.");
        }
    }

    private static void dashboard(User user) {
        while (true) {
            try {
                if (!new UserRepository().isActive(user.getId())) { System.out.println("Account deactivated."); return; }
            } catch (java.sql.SQLException e) { System.out.println("Cannot verify account: " + e.getMessage()); return; }
            System.out.println("\n========== NOWLINE DASHBOARD ==========");
            System.out.println("Welcome, " + user.getName());
            System.out.println("1. News Categories");
            System.out.println("2. Daily Briefing");
            System.out.println("3. Quiz (News & General Knowledge)");
            System.out.println("4. Saved News");
            System.out.println("5. Settings");
            System.out.println("6. My Quiz History");
            System.out.println("7. Search News");
            System.out.println("0. Logout");
            int choice = readChoice();
            switch (choice) {
                case 1 -> categoryMenu(user);
                case 2 -> news.dailyBriefing(user.getId());
                case 3 -> quiz.start(user.getId(), sc);
                case 4 -> savedNewsMenu(user);
                case 5 -> settings.menu(user.getId(), sc);
                case 6 -> quiz.history(user.getId(), sc);
                case 7 -> news.search(user.getId(), sc);
                case 0 -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void categoryMenu(User user) {
        while (true) {
            System.out.println("\n========== NEWS CATEGORIES ==========");
            System.out.println("1. Latest Available Headlines");
            System.out.println("2. National News");
            System.out.println("3. International News");
            System.out.println("4. Politics");
            System.out.println("5. Sports");
            System.out.println("6. Awards & Achievements");
            System.out.println("7. Business & Finance");
            System.out.println("8. Science & Technology");
            System.out.println("9. News Based on My Preferences");
            System.out.println("0. Back to Dashboard");
            int choice = readChoice();
            switch (choice) {
                case 1 -> news.showNews("top", user.getId(), sc);
                case 2 -> news.showNews("national", user.getId(), sc);
                case 3 -> news.showNews("international", user.getId(), sc);
                case 4 -> news.showNews("politics", user.getId(), sc);
                case 5 -> news.showNews("sports", user.getId(), sc);
                case 6 -> news.showNews("awards", user.getId(), sc);
                case 7 -> news.showNews("finance", user.getId(), sc);
                case 8 -> news.showNews("science", user.getId(), sc);
                case 9 -> news.showPreferenceNews(user.getId(), sc);
                case 0 -> { return; }
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private static void savedNewsMenu(User user) {
        while (true) {
            System.out.println("\n========== SAVED NEWS ==========");
            System.out.println("1. Bookmarks");
            System.out.println("2. My Favourite News");
            System.out.println("0. Back to Dashboard");
            int choice = readChoice();
            if (choice == 1) bookmarks.menu(user.getId(), sc);
            else if (choice == 2) favorites.menu(user.getId(), sc);
            else if (choice == 0) return;
            else System.out.println("Invalid choice.");
        }
    }

    private static int readChoice() {
        System.out.print("Enter choice: ");
        try { return Integer.parseInt(sc.nextLine().trim()); }
        catch (NumberFormatException e) { return -1; }
    }
}
