package com.nowline;
import java.sql.*;
public class DB {
    public static Connection open() throws SQLException {
        String url=System.getenv().getOrDefault("NOWLINE_DB_URL","jdbc:mysql://localhost:3306/nowline_db?serverTimezone=UTC&connectTimeout=5000&socketTimeout=10000");
        String user=System.getenv().getOrDefault("NOWLINE_DB_USER","root");
        return DriverManager.getConnection(url,user,Main.databasePassword);
    }
}
