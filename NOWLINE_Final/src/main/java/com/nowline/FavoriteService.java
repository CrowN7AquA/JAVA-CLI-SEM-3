package com.nowline;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class FavoriteService {

    public void save(int userId, Article article) {
        String sql = "INSERT INTO favorites(user_id,article_id) " +
                     "SELECT ?,article_id FROM articles WHERE url=?";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, article.getUrl());
            int rows = ps.executeUpdate();
            System.out.println(rows == 1 ? "Added to favourites." : "Article not cached; refresh news and retry.");
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            System.out.println(e.getErrorCode() == 1062 ? "Already in favourites." : "Could not save: invalid user or article.");
        } catch (SQLException e) {
            System.out.println("Could not save favourite: " + e.getMessage());
        }
    }

    public void menu(int userId, Scanner scanner) {
        show(userId);
        System.out.print("Enter favourite article ID to remove (0 to return): ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            if (id == 0) return;
            String sql = "DELETE FROM favorites WHERE user_id=? AND article_id=?";
            try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, id);
                System.out.println(ps.executeUpdate() == 1 ? "Favourite removed." : "Favourite not found.");
            }
        } catch (SQLException | NumberFormatException e) {
            System.out.println("Could not remove favourite: " + e.getMessage());
        }
    }

    public void show(int userId) {
        String sql = "SELECT a.article_id,a.title,a.source,a.published_at,a.url " +
                     "FROM articles a JOIN favorites f ON a.article_id=f.article_id " +
                     "WHERE f.user_id=? ORDER BY f.favorited_at DESC";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n========== YOUR FAVOURITES ==========");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("\n" + rs.getInt("article_id") + ". " + rs.getString("title"));
                    System.out.println("Source: " + rs.getString("source") + " | Published: " + rs.getString("published_at"));
                    System.out.println(rs.getString("url"));
                }
                if (!found) System.out.println("No favourite news saved yet.");
            }
        } catch (SQLException e) {
            System.out.println("Could not load favourites: " + e.getMessage());
        }
    }
}
