package pboprojectakhir.db;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Mengelola koneksi JDBC ke MySQL 8.x menggunakan konfigurasi db.properties.
 */
public final class DatabaseConnection {
    private static String host = "localhost";
    private static String port = "3306";
    private static String dbName = "hotel_nusantara";
    private static String user = "root";
    private static String password = "";
    private static String lastError = "";

    static {
        muatKonfigurasi();
    }

    private DatabaseConnection() {}

    private static void muatKonfigurasi() {
        File propFile = new File("db.properties");
        if (!propFile.exists()) {
            propFile = new File("PboProjectAkhir/db.properties");
        }
        if (!propFile.exists()) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(propFile)) {
            props.load(fis);
            host = props.getProperty("db.host", host).trim();
            port = props.getProperty("db.port", port).trim();
            dbName = props.getProperty("db.name", dbName).trim();
            user = props.getProperty("db.user", user).trim();
            password = props.getProperty("db.password", password);
        } catch (IOException e) {
            lastError = "Gagal membaca db.properties: " + e.getMessage();
        }
    }

    public static String getJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + dbName
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Makassar"
                + "&connectTimeout=3000&socketTimeout=5000";
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            lastError = "Driver MySQL (mysql-connector-j) belum ditambahkan ke Libraries project.";
            throw new SQLException(lastError, e);
        }
        return DriverManager.getConnection(getJdbcUrl(), user, password);
    }

    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            boolean ok = conn != null && !conn.isClosed();
            if (ok) {
                lastError = "";
            }
            return ok;
        } catch (SQLException e) {
            lastError = e.getMessage();
            return false;
        }
    }

    public static String getLastError() {
        return lastError;
    }
}
