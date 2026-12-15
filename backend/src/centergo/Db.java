package centergo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// The MySQL connection shared by the console, the public site and MySQL
// Workbench. Accounts and stock live in the center_go database; the console
// and Workbench therefore read and write the same rows.
//
// One connection is opened per unit of work. This is a local station with a
// handful of operators, so a pool would be more machinery than the job needs.
//
// Connection details come from database/app.ini, or from the file named by
// -Dcentergo.db=<path>. The file is git-ignored and holds the application
// user's password; the administrator login stays in database/root.ini.
final class Db {

  private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
  private static final String DEFAULT_DATABASE = "center_go";
  private static final String DEFAULT_HOST = "127.0.0.1";
  private static final String DEFAULT_PORT = "3306";

  private final String host;
  private final String port;
  private final String database;
  private final String user;
  private final String password;
  private final String url;

  // The schema file and whether it has been applied. The backend starts even
  // when MySQL is down, so these let it wait and try again later.
  private Path schemaFile;
  private boolean ready;
  private String startupError = "MySQL has not answered yet.";

  private Db(String host, String port, String database, String user, String password) {
    this.host = host;
    this.port = port;
    this.database = database;
    this.user = user;
    this.password = password;
    // The session's time zone is forced to UTC as well, so NOW(), TIMESTAMP
    // columns and the driver all speak the same clock. Without this, a session
    // written at 21:00 UTC can look already expired to a +08:00 server.
    this.url = "jdbc:mysql://" + host + ":" + port + "/" + database
        + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
        + "&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
        + "&characterEncoding=UTF-8&rewriteBatchedStatements=true";
  }

  // Builds the database handle. This only fails for a problem in the project
  // itself (missing settings or driver). If MySQL is down, the handle is
  // returned anyway so the console can start and report the outage.
  static Db connect(Path projectRoot) {
    Path configFile = configFile(projectRoot);
    Map<String, String> settings = readConfig(configFile);

    String host = value(settings, "host", DEFAULT_HOST);
    String port = value(settings, "port", DEFAULT_PORT);
    String database = value(settings, "database", DEFAULT_DATABASE);
    String user = value(settings, "user", "");
    String password = value(settings, "password", "");

    if (user.isEmpty()) {
      throw new IllegalStateException("The MySQL connection file " + configFile
          + " has no user. Copy the application user and password from database/credentials.txt.");
    }

    try {
      Class.forName(DRIVER);
    } catch (ClassNotFoundException missing) {
      throw new IllegalStateException("The MySQL driver is missing. It belongs in backend/lib/: "
          + "backend/lib/mysql-connector-j-8.4.0.jar");
    }

    Db db = new Db(host, port, database, user, password);
    db.schemaFile = projectRoot.resolve("database").resolve("schema.sql");
    db.prepare();
    return db;
  }

  // Connects, applies the schema and folds the barangay list into the
  // barangays table. Returns false instead of throwing when MySQL is down, so
  // the caller can start the console and retry once the database is back.
  synchronized boolean prepare() {
    if (ready) return true;
    try {
      test();
      applySchema(schemaFile);
      ensureBarangays();
      ensureAnnouncementStation();
      ensureArchiveColumns();
      ready = true;
      startupError = "";
      return true;
    } catch (SQLException down) {
      startupError = "MySQL did not answer at " + host + ":" + port
          + " (" + message(down) + ").";
      return false;
    } catch (RuntimeException broken) {
      startupError = broken.getMessage() == null
          ? broken.getClass().getSimpleName() : broken.getMessage();
      return false;
    }
  }

  boolean isReady() {
    return ready;
  }

  String lastError() {
    return startupError;
  }

  // Where the connection details are read from.
  static Path configFile(Path projectRoot) {
    String override = System.getProperty("centergo.db", "").trim();
    if (!override.isEmpty()) {
      return Path.of(override).toAbsolutePath().normalize();
    }
    Path root = projectRoot == null ? Path.of(".") : projectRoot;
    return root.resolve("database").resolve("app.ini").toAbsolutePath().normalize();
  }

  // A short line for the start-up banner, with no password in it.
  String describe() {
    return database + " as " + user + " on " + host + ":" + port;
  }

  // A status probe for /api/health and the console. It never throws, because
  // the operator needs the answer most when MySQL is unreachable.
  Map<String, Object> health() {
    // While the database is down, each check retries the full start-up work,
    // so starting MySQL makes /api/health green without restarting the backend.
    if (!prepare()) {
      return Json.map(
          "connected", false,
          "target", describe(),
          "error", startupError);
    }

    long started = System.nanoTime();
    try (Connection connection = open();
         PreparedStatement query = connection.prepareStatement("SELECT 1");
         ResultSet rows = query.executeQuery()) {
      rows.next();
      long milliseconds = (System.nanoTime() - started) / 1000000L;
      return Json.map(
          "connected", true,
          "target", describe(),
          "latencyMs", milliseconds);
    } catch (SQLException failed) {
      return Json.map(
          "connected", false,
          "target", describe(),
          "error", message(failed));
    }
  }

  // MySQL's own message, with the driver's noise removed.
  private static String message(SQLException failed) {
    String text = failed.getMessage();
    if (text == null || text.trim().isEmpty()) {
      return failed.getClass().getSimpleName();
    }
    text = text.trim().replaceAll("\\s+", " ");
    if (text.length() > 240) text = text.substring(0, 240) + "...";
    return text;
  }

  Connection open() throws SQLException {
    return DriverManager.getConnection(url, user, password);
  }

  private void test() throws SQLException {
    try (Connection connection = open();
         PreparedStatement query = connection.prepareStatement("SELECT 1");
         ResultSet rows = query.executeQuery()) {
      rows.next();
    }
  }

  // Runs database/schema.sql. The script is the one a person would run by
  // hand, minus CREATE DATABASE and USE: the application user already lives
  // inside center_go, so it may create tables but not databases.
  private void applySchema(Path schemaFile) {
    if (!Files.isRegularFile(schemaFile)) {
      throw new IllegalStateException("The MySQL schema file " + schemaFile
          + " is missing. Restore database/schema.sql from the project.");
    }

    String sql;
    try {
      sql = Files.readString(schemaFile, StandardCharsets.UTF_8);
    } catch (IOException unreadable) {
      throw new IllegalStateException("Could not read " + schemaFile + ": "
          + unreadable.getMessage());
    }

    StringBuilder cleaned = new StringBuilder();
    String[] lines = sql.split("\n");
    for (int i = 0; i < lines.length; i++) {
      if (lines[i].trim().startsWith("--")) continue;
      cleaned.append(lines[i]).append('\n');
    }

    try (Connection connection = open()) {
      String[] statements = cleaned.toString().split(";");
      for (int i = 0; i < statements.length; i++) {
        String statement = statements[i].trim();
        if (statement.isEmpty()) continue;

        String upper = statement.toUpperCase(Locale.ROOT);
        if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) continue;

        try (Statement runner = connection.createStatement()) {
          runner.execute(statement);
        } catch (SQLException failed) {
          throw new IllegalStateException("Could not apply database/schema.sql: "
              + failed.getMessage(), failed);
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not connect to MySQL: " + failed.getMessage(), failed);
    }
  }

  // The 25 barangays are part of the program, so their rows are kept current
  // on every start. Accounts and stock point at these codes.
  private void ensureBarangays() {
    String sql = "INSERT INTO barangays (code, name, slug, is_main_station) VALUES (?, ?, ?, ?) "
        + "ON DUPLICATE KEY UPDATE name = VALUES(name), slug = VALUES(slug), "
        + "is_main_station = VALUES(is_main_station)";

    try (Connection connection = open();
         PreparedStatement insert = connection.prepareStatement(sql)) {
      List<Barangays.Barangay> all = Barangays.all();
      for (int i = 0; i < all.size(); i++) {
        Barangays.Barangay barangay = all.get(i);
        insert.setString(1, barangay.code);
        insert.setString(2, barangay.name);
        insert.setString(3, barangay.slug);
        insert.setBoolean(4, barangay.mainStation);
        insert.executeUpdate();
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not write the barangay list to MySQL: "
          + failed.getMessage(), failed);
    }
  }

  // Older databases predate per-station announcements. The schema file only
  // creates the table when it is missing, so add the column to an existing
  // announcements table. The column starts NULL, which keeps every current
  // post visible at all 25 stations.
  private void ensureAnnouncementStation() {
    String check = "SELECT COUNT(*) FROM information_schema.COLUMNS "
        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'announcements' "
        + "AND COLUMN_NAME = 'barangay_code'";

    try (Connection connection = open();
         PreparedStatement query = connection.prepareStatement(check);
         ResultSet rows = query.executeQuery()) {
      rows.next();
      if (rows.getInt(1) > 0) return;
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not check the announcements table: "
          + failed.getMessage(), failed);
    }

    try (Connection connection = open();
         Statement alter = connection.createStatement()) {
      alter.execute("ALTER TABLE announcements ADD COLUMN barangay_code CHAR(6) NULL "
          + "AFTER category");
      alter.execute("ALTER TABLE announcements ADD INDEX ix_announcements_barangay "
          + "(barangay_code)");
      alter.execute("ALTER TABLE announcements ADD CONSTRAINT fk_announcements_barangay "
          + "FOREIGN KEY (barangay_code) REFERENCES barangays (code) "
          + "ON UPDATE CASCADE ON DELETE RESTRICT");
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not add the announcement station column: "
          + failed.getMessage(), failed);
    }
  }

  // The console keeps deleted medicines and accounts instead of erasing them,
  // so an operator can put one back from the Archive tab. Older databases have
  // no deleted_at column yet; add it (NULL means "still in use").
  private void ensureArchiveColumns() {
    addDeletedAt("medicines", "ix_medicines_deleted");
    addDeletedAt("accounts", "ix_accounts_deleted");
    addDeletedAt("announcements", "ix_announcements_deleted");
  }

  private void addDeletedAt(String table, String index) {
    String check = "SELECT COUNT(*) FROM information_schema.COLUMNS "
        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '" + table
        + "' AND COLUMN_NAME = 'deleted_at'";

    try (Connection connection = open();
         PreparedStatement query = connection.prepareStatement(check);
         ResultSet rows = query.executeQuery()) {
      rows.next();
      if (rows.getInt(1) > 0) return;
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not check the " + table + " table: "
          + failed.getMessage(), failed);
    }

    try (Connection connection = open();
         Statement alter = connection.createStatement()) {
      alter.execute("ALTER TABLE " + table + " ADD COLUMN deleted_at TIMESTAMP(3) NULL");
      alter.execute("ALTER TABLE " + table + " ADD INDEX " + index + " (deleted_at)");
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not add the archive column to " + table + ": "
          + failed.getMessage(), failed);
    }
  }

  // ------------------------------------------------------ the settings file

  // Reads key=value lines. Section headers such as [client] are ignored, so
  // the same shape as database/root.ini works.
  private static Map<String, String> readConfig(Path file) {
    if (!Files.isRegularFile(file)) {
      throw new IllegalStateException("No MySQL connection file at " + file
          + ". Create it with the application user and password from database/credentials.txt"
          + " (host, port, database, user, password), or start with -Dcentergo.db=<path>.");
    }

    Map<String, String> settings = new LinkedHashMap<String, String>();
    try {
      List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
      for (int i = 0; i < lines.size(); i++) {
        String line = lines.get(i).trim();
        if (line.isEmpty() || line.startsWith("#") || line.startsWith(";")
            || line.startsWith("[")) {
          continue;
        }
        int equals = line.indexOf('=');
        if (equals < 0) continue;
        String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
        String value = line.substring(equals + 1).trim();
        if (!key.isEmpty()) settings.put(key, value);
      }
    } catch (IOException unreadable) {
      throw new IllegalStateException("Could not read " + file + ": " + unreadable.getMessage());
    }
    return settings;
  }

  private static String value(Map<String, String> settings, String key, String fallback) {
    String found = settings.get(key);
    if (found == null || found.isEmpty()) return fallback;
    return found;
  }
}
