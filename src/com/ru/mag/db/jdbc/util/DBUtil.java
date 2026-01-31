package com.ru.mag.db.jdbc.util;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetFactory;
import javax.sql.rowset.RowSetProvider;
import java.sql.*;

public class DBUtil {

    private Connection cachedConnection = null;
    private static final DBUtil instance = new DBUtil();

    private DBUtil() { }

    public static DBUtil getInstance() {
        return instance;
    }

    public Connection getConnection() {
        try {
            if (cachedConnection == null || cachedConnection.isClosed() || !cachedConnection.isValid(10)) {
                System.out.println("Опит за свързване с Oracle в Docker...");
                Class.forName("oracle.jdbc.OracleDriver");

                // URL за Docker - SID е 'xe'
                String url = "jdbc:oracle:thin:@localhost:1521/xe";
                String user = "exercise";
                String pass = "123456";

                cachedConnection = DriverManager.getConnection(url, user, pass);
                System.out.println("Връзката е успешна!");
            }
        } catch (ClassNotFoundException e) {
            System.err.println("Драйверът ojdbc7.jar не е намерен!");
            e.printStackTrace();
        } catch (SQLException e) {
            System.err.println("SQL грешка: " + e.getMessage());
            e.printStackTrace();
        }
        return this.cachedConnection;
    }


    public ResultSet getAllFromTable(String tableName) {
        try {
            Connection conn = getConnection();
            if (conn != null) {
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName.toUpperCase());

                // Прехвърляме данните в кеш, за да не се затворят със Statement-а
                RowSetFactory factory = RowSetProvider.newFactory();
                CachedRowSet crs = factory.createCachedRowSet();
                crs.populate(rs);

                stmt.close(); // Вече можем безопасно да затворим
                return crs;
            }
        } catch (SQLException e) {
            System.err.println("Грешка при SELECT: " + e.getMessage());
        }
        return null;
    }

    public ResultSet getStudentsForCourse(int course) {
        ResultSet result = null;
        String query = "SELECT FACNUM as \"Fakulteten nomer\", NAME as Ime FROM student WHERE course = ?";
        try {
            Connection conn = getConnection();
            if (conn != null) {
                PreparedStatement pstmt = conn.prepareStatement(query);
                pstmt.setInt(1, course);
                result = pstmt.executeQuery();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }
}