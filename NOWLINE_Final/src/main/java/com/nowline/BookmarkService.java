package com.nowline;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class BookmarkService {

    public void menu(int userId, Scanner scanner) {
        show(userId);
        System.out.print("Enter bookmark article ID to remove (0 to return): ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            if (id == 0) return;
            try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM bookmarks WHERE user_id=? AND article_id=?")) {
                ps.setInt(1, userId);
                ps.setInt(2, id);
                System.out.println(ps.executeUpdate() == 1 ? "Bookmark removed." : "Bookmark not found.");
            }
        } catch (SQLException | NumberFormatException e) {
            System.out.println("Could not remove bookmark: " + e.getMessage());
        }
    }

    public void save(int userId, Article article) {
        String sql = "INSERT INTO bookmarks(user_id,article_id) " +
                     "SELECT ?,article_id FROM articles WHERE url=?";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, article.getUrl());
            int rows = ps.executeUpdate();
            System.out.println(rows == 1 ? "Article bookmarked." : "Article not cached; refresh news and retry.");
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            System.out.println(e.getErrorCode() == 1062 ? "Already bookmarked." : "Could not save: invalid user or article.");
        } catch (SQLException e) {
            System.out.println("Bookmark failed: " + e.getMessage());
        }
    }

    public void show(int userId) {
        String sql = "SELECT a.article_id,a.title,a.source,a.published_at,a.url " +
                     "FROM articles a JOIN bookmarks b ON a.article_id=b.article_id " +
                     "WHERE b.user_id=? ORDER BY b.saved_at DESC";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n========== YOUR BOOKMARKS ==========");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("\n" + rs.getInt("article_id") + ". " + rs.getString("title"));
                    System.out.println("Source: " + rs.getString("source") + " | Published: " + rs.getString("published_at"));
                    System.out.println(rs.getString("url"));
                }
                if (!found) System.out.println("No bookmarks saved yet.");
            }
        } catch (SQLException e) {
            System.out.println("Could not load bookmarks: " + e.getMessage());
        }
    }
}
