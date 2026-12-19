package ua.sumdu.staff.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public final class ConnectionManager {
    private static final ConnectionManager INSTANCE = new ConnectionManager();

    private String url;
    private String user;
    private char[] password;

    private ConnectionManager() {
    }

    public static ConnectionManager getInstance() {
        return INSTANCE;
    }

    public static String buildUrl(String host, int port, String database) {
        return "jdbc:postgresql://" + host.trim() + ":" + port + "/" + database.trim();
    }

    public void configure(String url, String user, char[] password) {
        Objects.requireNonNull(url);
        try (Connection c = DriverManager.getConnection(url, user, new String(password))) {
            c.isValid(3);
        } catch (SQLException e) {
            throw DataAccessException.from("Підключення до БД", e);
        }
        this.url = url;
        this.user = user;
        this.password = password.clone();
    }

    public Connection getConnection() throws SQLException {
        if (url == null) {
            throw new IllegalStateException("Підключення до бази даних ще не налаштовано.");
        }
        return DriverManager.getConnection(url, user, new String(password));
    }

    public boolean isConfigured() {
        return url != null;
    }

    public String getUrl() { return url; }
    public String getUser() { return user; }
}
