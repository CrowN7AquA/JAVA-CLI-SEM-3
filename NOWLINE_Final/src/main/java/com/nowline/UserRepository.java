package com.nowline;

import java.sql.*;
import java.util.*;

public class UserRepository implements GenericRepository<User> {
    public List<User> findAll() throws SQLException {
        List<User> result = new ArrayList<>();
        try (Connection c=DB.open(); PreparedStatement ps=c.prepareStatement("SELECT user_id,name,email FROM users ORDER BY name,user_id"); ResultSet rs=ps.executeQuery()) {
            while(rs.next()) result.add(map(rs));
        }
        return result;
    }
    public User findById(int id) throws SQLException {
        try (Connection c=DB.open(); PreparedStatement ps=c.prepareStatement("SELECT user_id,name,email FROM users WHERE user_id=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()) { return rs.next()?map(rs):null; }
        }
    }
    private User map(ResultSet rs) throws SQLException { return new User(rs.getInt(1),rs.getString(2),rs.getString(3)); }
    public boolean canQuiz(int id) throws SQLException { try(Connection c=DB.open()) { return canQuiz(c,id); } }
    boolean canQuiz(Connection c,int id) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement("SELECT is_active,quiz_enabled FROM users WHERE user_id=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()) { return rs.next() && rs.getBoolean(1) && rs.getBoolean(2); }
        }
    }
    public boolean isActive(int id) throws SQLException {
        try(Connection c=DB.open(); PreparedStatement ps=c.prepareStatement("SELECT is_active FROM users WHERE user_id=?")) {
            ps.setInt(1,id); try(ResultSet rs=ps.executeQuery()) { return rs.next() && rs.getBoolean(1); }
        }
    }
    public void setAccess(int id, boolean quiz, boolean enabled) throws SQLException {
        String sql=quiz?"UPDATE users SET quiz_enabled=? WHERE user_id=?":"UPDATE users SET is_active=? WHERE user_id=?";
        try(Connection c=DB.open(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setBoolean(1,enabled); ps.setInt(2,id); ps.executeUpdate();
        }
    }
}
