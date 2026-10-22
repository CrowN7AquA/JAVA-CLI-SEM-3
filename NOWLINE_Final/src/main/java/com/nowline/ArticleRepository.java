package com.nowline;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ArticleRepository implements GenericRepository<Article> {

    @Override
    public List<Article> findAll() throws SQLException {
        String sql = "SELECT article_id,title,description,category,source,published_at,url,importance " +
                     "FROM articles ORDER BY published_at DESC, article_id DESC";
        List<Article> articles = new ArrayList<>();

        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) articles.add(mapArticle(rs));
        }
        return articles;
    }

    @Override
    public Article findById(int id) throws SQLException {
        String sql = "SELECT article_id,title,description,category,source,published_at,url,importance " +
                     "FROM articles WHERE article_id=?";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapArticle(rs);
            }
        }
        return null;
    }

    private Article mapArticle(ResultSet rs) throws SQLException {
        return new Article(
                rs.getInt("article_id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("category"),
                rs.getString("source"),
                rs.getString("published_at"),
                rs.getString("url"),
                rs.getString("importance")
        );
    }
}
