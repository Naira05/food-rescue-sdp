package MVC.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private static Connection connection;

    private Database() {
    }

    public static synchronized void open(String url) throws DataAccessException {
        close();
        try {
            connection = DriverManager.getConnection(url);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS users (
                            id            INTEGER PRIMARY KEY AUTOINCREMENT,
                            role          TEXT NOT NULL
                                          CHECK (role IN ('DONOR','VOLUNTEER','BENEFICIARY','ADMIN')),
                            name          TEXT NOT NULL,
                            email         TEXT NOT NULL UNIQUE COLLATE NOCASE,
                            password_hash TEXT NOT NULL,
                            address       TEXT,
                            skills        TEXT,
                            availability  TEXT,
                            needs         TEXT
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS donations (
                            id            INTEGER PRIMARY KEY AUTOINCREMENT,
                            donor_id      INTEGER NOT NULL REFERENCES users(id),
                            type          TEXT NOT NULL,
                            description   TEXT,
                            quantity      REAL NOT NULL CHECK (quantity > 0),
                            unit          TEXT,
                            expiry_date   TEXT NOT NULL,
                            donation_date TEXT NOT NULL,
                            status        TEXT NOT NULL
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS assignments (
                            id           INTEGER PRIMARY KEY AUTOINCREMENT,
                            volunteer_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            task         TEXT NOT NULL
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS food_requests (
                            id             INTEGER PRIMARY KEY AUTOINCREMENT,
                            beneficiary_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            item           TEXT NOT NULL,
                            quantity       REAL NOT NULL CHECK (quantity > 0),
                            requested_on   TEXT NOT NULL
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS donation_types (
                            id   INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL UNIQUE COLLATE NOCASE
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS notifications (
                            id         INTEGER PRIMARY KEY AUTOINCREMENT,
                            recipient  TEXT NOT NULL,
                            message    TEXT NOT NULL,
                            created_at TEXT NOT NULL
                        )""");
                // core modules: events, volunteer tasks and distributions
                st.execute("""
                        CREATE TABLE IF NOT EXISTS events (
                            id       INTEGER PRIMARY KEY AUTOINCREMENT,
                            title    TEXT NOT NULL,
                            date     TEXT NOT NULL,
                            location TEXT,
                            capacity INTEGER NOT NULL CHECK (capacity > 0)
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS event_attendees (
                            event_id INTEGER NOT NULL REFERENCES events(id) ON DELETE CASCADE,
                            user_id  INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            PRIMARY KEY (event_id, user_id)
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS volunteer_tasks (
                            id              INTEGER PRIMARY KEY AUTOINCREMENT,
                            description     TEXT NOT NULL,
                            required_skills TEXT,
                            hours           REAL NOT NULL CHECK (hours > 0)
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS task_assignments (
                            task_id      INTEGER NOT NULL REFERENCES volunteer_tasks(id) ON DELETE CASCADE,
                            volunteer_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            PRIMARY KEY (task_id, volunteer_id)
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS volunteer_hours (
                            id           INTEGER PRIMARY KEY AUTOINCREMENT,
                            volunteer_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            hours        REAL NOT NULL CHECK (hours > 0),
                            logged_on    TEXT NOT NULL
                        )""");
                st.execute("""
                        CREATE TABLE IF NOT EXISTS distributions (
                            id             INTEGER PRIMARY KEY AUTOINCREMENT,
                            beneficiary_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            donation_id    INTEGER NOT NULL REFERENCES donations(id) ON DELETE CASCADE,
                            quantity       REAL NOT NULL CHECK (quantity > 0),
                            date           TEXT NOT NULL
                        )""");
                // no foreign key: the payment history stays even if the donation is deleted
                st.execute("""
                        CREATE TABLE IF NOT EXISTS payments (
                            id              INTEGER PRIMARY KEY,
                            donation_id     INTEGER NOT NULL,
                            donor_id        INTEGER NOT NULL,
                            amount          REAL NOT NULL,
                            method          TEXT NOT NULL,
                            status          TEXT NOT NULL,
                            transaction_ref TEXT,
                            paid_at         TEXT NOT NULL
                        )""");
                // who claimed a donation (a volunteer or a beneficiary)
                st.execute("""
                        CREATE TABLE IF NOT EXISTS claims (
                            donation_id INTEGER PRIMARY KEY REFERENCES donations(id) ON DELETE CASCADE,
                            user_id     INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE
                        )""");
                // first run only: give the admin a few types to start with
                try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM donation_types")) {
                    if (rs.next() && rs.getInt(1) == 0) {
                        st.executeUpdate("INSERT INTO donation_types(name) VALUES ('Cooked meals')");
                        st.executeUpdate("INSERT INTO donation_types(name) VALUES ('Produce')");
                        st.executeUpdate("INSERT INTO donation_types(name) VALUES ('Packaged food')");
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open database " + url, e);
        }
    }

    public static synchronized Connection get() {
        if (connection == null) {
            throw new IllegalStateException("Call Database.open(...) before using the database");
        }
        return connection;
    }

    /** The id SQLite gave to the last row inserted on this connection. */
    public static synchronized int lastInsertId() throws SQLException {
        try (Statement st = get().createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            throw new SQLException("No generated ID returned");
        }
    }

    public static synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // nothing useful to do on close
            }
            connection = null;
        }

    }
}
