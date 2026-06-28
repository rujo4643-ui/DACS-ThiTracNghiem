package com.myproject;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class Server {
    public static void start() {
        Sql.connect();
        App.connect();
    }

    public static void main(String[] args) {
        start();
    }
}

class Sql {
    final static String url = "jdbc:sqlserver://LAPTOP-O00U3M36:1433;databaseName=THITRACNGHIEM;encrypt=true;trustServerCertificate=true;";
    final static String username = "sa";
    final static String password = "123456";
    public static Statement statement;

    public static void connect() {
        try {
            Connection connection = DriverManager.getConnection(url, username, password);
            statement = connection.createStatement();
            System.out.println("Connected with database!");
        } catch (SQLException e) {
            System.err.println(e);
        }
    }

    public static void executeUpdate(String url) {
        try {
            statement.executeUpdate(url);
        } catch (SQLException e) {
            System.err.println(e);
        }
    }

    public static ResultSet executeQuery(String url) throws SQLException {
        return statement.executeQuery(url);
    }

    public static boolean isExist(String table, String[] columns, String[] values) {
        try {
            List<String> where = new ArrayList<>();
            for (String column : columns) {
                where.add(column + " = '" + values[where.size()] + "'");
            }

            ResultSet rs = executeQuery(String.format("SELECT * FROM %s WHERE %s", table, String.join(" AND ", where)));
            return rs.isBeforeFirst();
        } catch (SQLException e) {
            System.err.println(e);
        }

        return false;
    }
}


