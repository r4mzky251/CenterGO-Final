package centergo;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// The Accounts class keeps the people who may sign in to the console. The
// accounts live in MySQL's `accounts` table and open sign-ins in `sessions`,
// so the console and MySQL Workbench see the same directory and the same
// signed-in browsers. Passwords are kept as salted hashes, never as plain text,
// and a session row stores a hash of its token rather than the token itself.
public final class Accounts {

  public static final String ADMIN = "admin";
  public static final String STAFF = "staff";

  private static final int SESSION_HOURS = 8;
  private static final String BARANGAY_PASSWORD = "care2026";
  private static final int ITERATIONS = 120000;
  private static final int KEY_BITS = 256;
  private static final int SALT_BYTES = 16;
  private static final Pattern USERNAME = Pattern.compile("[a-z0-9][a-z0-9._-]{2,23}");
  private static final SecureRandom RANDOM = new SecureRandom();

  // ------------------------------------------------------ the account class

  // One person who can sign in.
  public static class Account {
    public String id;
    public String name;
    public String username;
    public String role;
    public boolean active;
    public String createdAt;
    public String barangay;
    public byte[] salt;
    public byte[] hash;
    public int iterations;

    public Account(String id, String name, String username, String role, boolean active,
                   String createdAt, byte[] salt, byte[] hash, String barangay,
                   int iterations) {
      this.id = id;
      this.name = name;
      this.username = username;
      this.role = role;
      this.active = active;
      this.createdAt = createdAt;
      this.salt = salt;
      this.hash = hash;
      this.barangay = barangay;
      this.iterations = iterations;
    }

    public boolean isAdmin() {
      return ADMIN.equals(role);
    }

    public String roleLabel() {
      if (isAdmin()) return "Main administrator";
      return "Barangay Staff";
    }

    public Map<String, Object> toJson() {
      return Json.map(
          "id", id,
          "name", name,
          "username", username,
          "role", role,
          "roleLabel", roleLabel(),
          "active", active,
          "createdAt", createdAt,
          "barangay", barangay);
    }
  }

  // ------------------------------------------------------ fields

  private final Db db;
  private final Map<String, Account> byId = new LinkedHashMap<String, Account>();
  private int nextId = 1;

  public Accounts(Db db) {
    this.db = db;

    reloadFromDb();
    if (byId.isEmpty()) {
      // A database that has never held accounts gets the seeded directory.
      seed("CenterGO Municipal Admin", "admin", "centergo2026", ADMIN, "2026-01-06");
      seed("Nurse Elena V. Santos, RN", "bhw", "health2026", STAFF, "2026-01-06");
      seed("Rhea Dela Cruz", "rhea.nurse", "care2026", STAFF, "2026-02-18");
      seed("Marco Dizon", "marco.dizon", "care2026", STAFF, "2026-03-02");
      syncBarangayAccounts();
      saveAllToDb();
      reloadFromDb();
    }
  }

  private void seed(String name, String username, String password, String role,
                    String createdAt) {
    seedStation(name, username, password, role, createdAt, "");
  }

  private void seedStation(String name, String username, String password, String role,
                           String createdAt, String barangay) {
    if (usernameTaken(username)) return;
    String id = nextId();
    byte[] salt = salt();
    byId.put(id, new Account(id, name, username, role, true, createdAt, salt,
        hash(password, salt), barangay, ITERATIONS));
  }

  // One Punong Barangay account for each of the 25 barangays, linked to that station.
  // It looks accounts up by username, so running it twice makes no duplicates.
  private void syncBarangayAccounts() {
    String today = LocalDate.now().toString();
    String[][] captains = {
      { "Alawihao",      "Hon. Robert Espa\u00f1a Palencia",       "capt.alawihao",   "PB-Alawihao@001RP" },
      { "Awitan",        "Hon. Melina Rada Carillo",                "capt.awitan",     "PB-Awitan@002MC" },
      { "Bagasbas",      "Hon. Iluminado Roldan Abordo Jr.",        "capt.bagasbas",   "PB-Bagasbas@003IA" },
      { "Barangay I",    "Hon. Reinier Saspa Morena",               "capt.barangay1",  "PB-BrgyUno@024RM" },
      { "Barangay II",   "Hon. Prescila Ibasco Avila",              "capt.barangay2",  "PB-BrgyDos@025PA" },
      { "Barangay III",  "Hon. Jose Juan Crisostomo Carranceja Jr.", "capt.barangay3", "PB-BrgyTres@026JC" },
      { "Barangay IV",   "Hon. Sonia Katigbak Bermas",              "capt.barangay4",  "PB-BrgyCuatro@027SB" },
      { "Barangay V",    "Hon. Agapito Ambrona Ri\u00f1on Jr.",     "capt.barangay5",  "PB-BrgyCinco@028AR" },
      { "Barangay VI",   "Hon. Arthur Zamudio Barrios",             "capt.barangay6",  "PB-BrgySeis@029AB" },
      { "Barangay VII",  "Hon. Botvinnik Buena Mago",               "capt.barangay7",  "PB-BrgySiete@030BM" },
      { "Barangay VIII", "Hon. William Rivera Villarin",            "capt.barangay8",  "PB-BrgyOcho@031WV" },
      { "Bibirao",       "Hon. Ramil Esguerra Soriano",             "capt.bibirao",    "PB-Bibirao@004RS" },
      { "Borabod",       "Hon. Christian Glenn Sureta Bucalig",     "capt.borabod",    "PB-Borabod@005CB" },
      { "Calasgasan",    "Hon. Crisanto Avellana Clacio",           "capt.calasgasan", "PB-Calasgasan@006CC" },
      { "Camambugan",    "Hon. Antonio Esquillo Sanchez",           "capt.camambugan", "PB-Camambugan@007AS" },
      { "Cobangbang",    "Hon. Abner Romero Bermundo",              "capt.cobangbang", "PB-Cobangbang@008AB" },
      { "Dogongan",      "Hon. Romeo Ogalesco Imperial",            "capt.dogongan",   "PB-Dogongan@012RI" },
      { "Gahonon",       "Hon. Reynante A. Napao",                  "capt.gahonon",    "PB-Gahonon@013RN" },
      { "Gubat",         "Hon. Oliver S. Vasquez",                  "capt.gubat",      "PB-Gubat@014OV" },
      { "Lag-on",        "Hon. Jason Verzo De Guzman",              "capt.lagon",      "PB-Lagon@015JD" },
      { "Magang",        "Hon. Eduardo Carelo Asiao",               "capt.magang",     "PB-Magang@018EA" },
      { "Mambalite",     "Hon. Michelle Belga Ocan",                "capt.mambalite",  "PB-Mambalite@019MO" },
      { "Mancruz",       "Hon. Anna Marie Montalban Quilala",       "capt.mancruz",    "PB-Mancruz@021AQ" },
      { "Pamorangon",    "Hon. Nicanor Bobis Paliza",               "capt.pamorangon", "PB-Pamorangon@023NP" },
      { "San Isidro",    "Hon. Samuel Laborte Zaldua",              "capt.sanisidro",  "PB-SanIsidro@032SZ" }
    };
    for (int i = 0; i < captains.length; i++) {
      seedStation(captains[i][1], captains[i][2], captains[i][3], STAFF, today, captains[i][0]);
    }
  }

  // True when the username belongs to any account row, archived or not. Used
  // while seeding, because MySQL's unique key covers archived rows too.
  private boolean usernameTaken(String username) {
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(
             "SELECT COUNT(*) FROM accounts WHERE username = ?")) {
      query.setString(1, username);
      try (ResultSet rows = query.executeQuery()) {
        rows.next();
        return rows.getInt(1) > 0;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not look up the username in MySQL: "
          + failed.getMessage(), failed);
    }
  }

  // True when the username is still held by a deleted account waiting in the
  // archive. Such a row blocks a new account from using the same username.
  private boolean usernameArchived(String username) {
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(
             "SELECT COUNT(*) FROM accounts WHERE username = ? AND deleted_at IS NOT NULL")) {
      query.setString(1, username);
      try (ResultSet rows = query.executeQuery()) {
        rows.next();
        return rows.getInt(1) > 0;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not look up the username in MySQL: "
          + failed.getMessage(), failed);
    }
  }

  private String nextId() {
    while (byId.containsKey("ACC-" + String.format("%04d", nextId))) {
      nextId++;
    }
    String id = "ACC-" + String.format("%04d", nextId);
    nextId++;
    return id;
  }

  private static byte[] salt() {
    byte[] salt = new byte[SALT_BYTES];
    RANDOM.nextBytes(salt);
    return salt;
  }

  // Turns a password into a hash with salt. Slow on purpose, so guessing is hard.
  private static byte[] hash(String password, byte[] salt) {
    return hash(password, salt, ITERATIONS);
  }

  private static byte[] hash(String password, byte[] salt, int iterations) {
    try {
      SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
      PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
      return factory.generateSecret(spec).getEncoded();
    } catch (NoSuchAlgorithmException error) {
      throw new IllegalStateException("This JVM cannot hash passwords: " + error);
    } catch (InvalidKeySpecException error) {
      throw new IllegalStateException("This JVM cannot hash passwords: " + error);
    }
  }

  private static boolean matches(Account account, String password) {
    if (account.hash == null || account.salt == null || password == null) return false;
    byte[] tryHash = hash(password, account.salt, account.iterations);
    return MessageDigest.isEqual(account.hash, tryHash);
  }

  private static String token() {
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }

  // Sessions are stored under a hash of the token, so the file never holds a
  // token that could be used to sign in.
  private static String tokenKey(String token) {
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      byte[] digest = sha.digest(token.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("This JVM has no SHA-256.", impossible);
    }
  }

  // ------------------------------------------------------ sign in and sign out

  // Throws away sessions that have already expired. Returns how many went.
  private int purge() {
    try (Connection connection = db.open();
         PreparedStatement delete = connection.prepareStatement(
             "DELETE FROM sessions WHERE expires_at < ?")) {
      delete.setTimestamp(1, Timestamp.from(Instant.now()));
      return delete.executeUpdate();
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not clear expired sessions in MySQL: "
          + failed.getMessage(), failed);
    }
  }

  // Removes every session that belongs to one account.
  private void dropSessions(String accountId) {
    try (Connection connection = db.open();
         PreparedStatement delete = connection.prepareStatement(
             "DELETE FROM sessions WHERE account_id = ?")) {
      delete.setString(1, accountId);
      delete.executeUpdate();
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not sign the account out in MySQL: "
          + failed.getMessage(), failed);
    }
  }

  public synchronized Map<String, Object> login(String username, String password) {
    reloadFromDb();
    String wanted = "";
    if (username != null) {
      wanted = username.trim().toLowerCase(Locale.ROOT);
    }

    Account found = null;
    for (Account account : byId.values()) {
      if (account.username.equals(wanted)) {
        found = account;
        break;
      }
    }

    if (found == null || !matches(found, password)) {
      throw new Store.Refused(401, "That username and password do not match a station account.");
    }
    if (!found.active) {
      throw new Store.Refused(403, "That account is switched off. Ask the main administrator.");
    }

    purge();
    String token = token();
    Instant expires = Instant.now().plus(SESSION_HOURS, ChronoUnit.HOURS);

    try (Connection connection = db.open();
         PreparedStatement insert = connection.prepareStatement(
             "INSERT INTO sessions (token_hash, account_id, expires_at) VALUES (?, ?, ?)")) {
      insert.setString(1, tokenKey(token));
      insert.setString(2, found.id);
      insert.setTimestamp(3, Timestamp.from(expires));
      insert.executeUpdate();
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not open the session in MySQL: "
          + failed.getMessage(), failed);
    }

    return Json.map("token", token, "expiresAt", expires.toString(), "account", found.toJson());
  }

  private static String bearer(String authorization) {
    if (authorization == null) return "";
    String value = authorization.trim();
    if (value.length() >= 7 && value.substring(0, 7).equalsIgnoreCase("Bearer ")) {
      return value.substring(7).trim();
    }
    return value;
  }

  // The account behind a token, or null when the token is missing or expired.
  public synchronized Account find(String authorization) {
    String token = bearer(authorization);
    if (token.isEmpty()) return null;

    reloadFromDb();

    String accountId = null;
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(
             "SELECT account_id FROM sessions WHERE token_hash = ? AND expires_at > ?")) {
      query.setString(1, tokenKey(token));
      query.setTimestamp(2, Timestamp.from(Instant.now()));
      try (ResultSet rows = query.executeQuery()) {
        if (rows.next()) accountId = rows.getString(1);
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the session from MySQL: "
          + failed.getMessage(), failed);
    }

    if (accountId == null) return null;

    Account account = byId.get(accountId);
    if (account == null || !account.active) return null;
    return account;
  }

  public synchronized Account require(String authorization) {
    Account account = find(authorization);
    if (account == null) {
      throw new Store.Refused(401, "Sign in to use the console.");
    }
    return account;
  }

  public synchronized String logout(String authorization) {
    String token = bearer(authorization);
    if (!token.isEmpty()) {
      try (Connection connection = db.open();
           PreparedStatement delete = connection.prepareStatement(
               "DELETE FROM sessions WHERE token_hash = ?")) {
        delete.setString(1, tokenKey(token));
        delete.executeUpdate();
      } catch (SQLException failed) {
        throw new IllegalStateException("Could not sign out in MySQL: "
            + failed.getMessage(), failed);
      }
    }
    return "Signed out of this browser.";
  }

  // ------------------------------------------------------ the account list

  public synchronized Map<String, Object> list() {
    reloadFromDb();
    List<Object> rows = new ArrayList<Object>();
    int admins = 0;
    int active = 0;

    for (Account account : byId.values()) {
      rows.add(account.toJson());
      if (account.isAdmin()) admins++;
      if (account.active) active++;
    }

    return Json.map(
        "accounts", rows,
        "summary", Json.map(
            "total", byId.size(),
            "admins", admins,
            "active", active,
            "off", byId.size() - active));
  }

  public synchronized Map<String, Object> create(String actorId, Map<String, Object> body) {
    reloadFromDb();
    String name = clean(Json.text(body, "name"));
    String username = Json.text(body, "username").toLowerCase(Locale.ROOT);
    String password = Json.rawText(body, "password");
    String role = role(Json.text(body, "role"));

    if (name.length() < 3 || name.length() > 60) {
      throw new Store.Refused(400, "A name needs between 3 and 60 characters.");
    }
    if (!USERNAME.matcher(username).matches()) {
      throw new Store.Refused(400,
          "A username is 3 to 24 characters: lowercase letters, digits, dot, dash or underscore.");
    }
    if (password.length() < 8) {
      throw new Store.Refused(400, "A password needs at least 8 characters.");
    }

    for (Account account : byId.values()) {
      if (account.username.equals(username)) {
        throw new Store.Refused(409, "The username " + username + " is already taken.");
      }
    }
    if (usernameArchived(username)) {
      throw new Store.Refused(409, "The username " + username + " belongs to an account in the archive. Restore that account or choose another username.");
    }

    String barangay = "";
    if (!role.equals(ADMIN)) {
      barangay = barangay(Json.text(body, "barangay"));
    }

    String id = nextId();
    byte[] salt = salt();
    Account account = new Account(id, name, username, role, true,
        LocalDate.now().toString(), salt, hash(password, salt), barangay, ITERATIONS);

    insertAccount(account);
    reloadFromDb();
    Account saved = byId.get(id);
    if (saved == null) saved = account;

    String detail = "Created as " + saved.roleLabel()
        + (saved.barangay.isEmpty() ? "." : " at " + saved.barangay + ".");
    record(actorId, saved, "created", detail);

    return Json.map("message", "Created " + saved.name + " (" + saved.roleLabel() + ").",
        "account", saved.toJson());
  }

  public synchronized Map<String, Object> update(String actorId, Map<String, Object> body) {
    reloadFromDb();
    String id = Json.text(body, "id");
    Account account = findById(id);

    String name = account.name;
    if (body.containsKey("name")) {
      name = clean(Json.text(body, "name"));
    }

    String username = account.username;
    if (body.containsKey("username")) {
      username = Json.text(body, "username").toLowerCase(Locale.ROOT);
    }

    String role = account.role;
    if (body.containsKey("role")) {
      role = role(Json.text(body, "role"));
    }

    boolean active = account.active;
    if (body.containsKey("active")) {
      active = Json.flag(body, "active", true);
    }

    if (name.length() < 3 || name.length() > 60) {
      throw new Store.Refused(400, "A name needs between 3 and 60 characters.");
    }
    if (!USERNAME.matcher(username).matches()) {
      throw new Store.Refused(400,
          "A username is 3 to 24 characters: lowercase letters, digits, dot, dash or underscore.");
    }

    for (Account other : byId.values()) {
      if (!other.id.equals(id) && other.username.equals(username)) {
        throw new Store.Refused(409, "The username " + username + " is already taken.");
      }
    }
    if (!username.equals(account.username) && usernameArchived(username)) {
      throw new Store.Refused(409, "The username " + username + " belongs to an account in the archive. Restore that account or choose another username.");
    }

    boolean wasAdmin = account.isAdmin() && account.active;
    boolean stillAdmin = ADMIN.equals(role) && active;
    if (wasAdmin && !stillAdmin && activeAdmins() <= 1) {
      throw new Store.Refused(409,
          "This is the last active main administrator \u2014 keep one account that can manage accounts.");
    }    if (!active && account.id.equals(actorId)) {
      throw new Store.Refused(409, "You cannot switch off the account you are signed in with.");
    }

    String barangay = account.barangay;
    if (body.containsKey("barangay")) {
      barangay = barangay(Json.text(body, "barangay"));
    }
    if (role.equals(ADMIN)) {
      barangay = "";
    }

    Account saved = new Account(id, name, username, role, active, account.createdAt,
        account.salt, account.hash, barangay, account.iterations);
    updateAccount(saved);
    reloadFromDb();
    Account stored = byId.get(id);
    if (stored == null) stored = saved;

    if (!active) {
      dropSessions(id);
    }

    String action = "updated";
    if (account.active && !stored.active) {
      action = "disabled";
    } else if (!account.active && stored.active) {
      action = "enabled";
    }
    record(actorId, stored, action, describeChanges(account, stored));

    return Json.map("message", "Saved " + stored.name + ".", "account", stored.toJson());
  }

  public synchronized Map<String, Object> setPassword(String actorId, Map<String, Object> body) {
    reloadFromDb();
    String id = Json.text(body, "id");
    Account account = findById(id);
    String password = Json.rawText(body, "password");

    if (password.length() < 8) {
      throw new Store.Refused(400, "A password needs at least 8 characters.");
    }

    byte[] salt = salt();
    Account saved = new Account(account.id, account.name, account.username, account.role,
        account.active, account.createdAt, salt, hash(password, salt), account.barangay,
        ITERATIONS);
    updateAccount(saved);

    dropSessions(id);
    record(actorId, saved, "password",
        "Password replaced; every session for this account ended.");
    return Json.map("message", "New password set for " + saved.name + ".", "account",
        saved.toJson());
  }

  public synchronized Map<String, Object> remove(String actorId, Map<String, Object> body) {
    reloadFromDb();
    String id = Json.text(body, "id");
    Account account = findById(id);

    if (account.id.equals(actorId)) {
      throw new Store.Refused(409, "You cannot remove the account you are signed in with.");
    }
    if (account.isAdmin() && account.active && activeAdmins() <= 1) {
      throw new Store.Refused(409, "The last active main administrator cannot be removed.");
    }

    // Soft delete: the row stays so the Archive tab can restore the account,
    // but every read path (sign-in, account list, sessions) skips it.
    try (Connection connection = db.open();
         PreparedStatement archive = connection.prepareStatement(
             "UPDATE accounts SET deleted_at = ?, active = 0 WHERE id = ? AND deleted_at IS NULL")) {
      archive.setTimestamp(1, Timestamp.from(Instant.now()));
      archive.setString(2, id);
      if (archive.executeUpdate() == 0) {
        throw new Store.Refused(404, "No account with the id " + id + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not move the account to the archive in MySQL: "
          + failed.getMessage(), failed);
    }

    dropSessions(id);
    reloadFromDb();
    record(actorId, account, "removed", "Account moved to the archive; changes stay listed there.");
    return Json.map("message", "Moved " + account.name + " to the archive.", "id", id);
  }

  // Puts an archived account back and lets it sign in again.
  public synchronized Map<String, Object> restore(String actorId, Map<String, Object> body) {
    reloadFromDb();
    String id = Json.text(body, "id");

    String name = "";
    String username = "";
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(
             "SELECT name, username FROM accounts WHERE id = ? AND deleted_at IS NOT NULL")) {
      query.setString(1, id);
      try (ResultSet rows = query.executeQuery()) {
        if (rows.next()) {
          name = rows.getString("name");
          username = rows.getString("username");
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived account: "
          + failed.getMessage(), failed);
    }

    if (name.isEmpty()) {
      throw new Store.Refused(404, "No archived account has the id " + id + ".");
    }
    for (Account other : byId.values()) {
      if (other.username.equals(username)) {
        throw new Store.Refused(409, "The username " + username
            + " now belongs to an active account, so this one cannot come back.");
      }
    }

    try (Connection connection = db.open();
         PreparedStatement restore = connection.prepareStatement(
             "UPDATE accounts SET deleted_at = NULL, active = 1 WHERE id = ? AND deleted_at IS NOT NULL")) {
      restore.setString(1, id);
      restore.executeUpdate();
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not restore the account in MySQL: "
          + failed.getMessage(), failed);
    }

    reloadFromDb();
    Account back = byId.get(id);
    record(actorId, back == null ? new Account(id, name, username, STAFF, true, "",
        new byte[0], new byte[0], "", ITERATIONS) : back,
        "restored", "Account taken out of the archive; it can sign in again.");
    return Json.map("message", "Restored " + name + ". It can sign in again.", "id", id);
  }

  // Every account waiting in the archive, newest deletion first.
  public synchronized List<Object> archived() {
    List<Object> rows = new ArrayList<Object>();
    String sql = "SELECT a.id, a.name, a.username, a.role, a.created_on, a.deleted_at, "
        + "b.name AS barangay_name FROM accounts a "
        + "LEFT JOIN barangays b ON b.code = a.barangay_code "
        + "WHERE a.deleted_at IS NOT NULL ORDER BY a.deleted_at DESC, a.id";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql);
         ResultSet result = query.executeQuery()) {
      while (result.next()) {
        String role = ADMIN.equals(result.getString("role")) ? ADMIN : STAFF;
        Date created = result.getDate("created_on");
        Timestamp deleted = result.getTimestamp("deleted_at");
        String barangay = result.getString("barangay_name");
        rows.add(Json.map(
            "id", result.getString("id"),
            "name", result.getString("name"),
            "username", result.getString("username"),
            "role", role,
            "roleLabel", ADMIN.equals(role) ? "Main administrator" : "Barangay Staff",
            "barangay", barangay == null ? "" : barangay,
            "createdAt", created == null ? "" : created.toLocalDate().toString(),
            "deletedAt", deleted == null ? "" : deleted.toInstant().toString()));
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived accounts: "
          + failed.getMessage(), failed);
    }
    return rows;
  }

  // ------------------------------------------------------ the change log

  // Writes one audit row. A failure here is reported but must not turn a
  // successful account change into an error for the operator.
  private void record(String actorId, Account account, String action, String detail) {
    Account actor = byId.get(actorId);
    String actorName = actor == null ? "Unknown administrator" : actor.name;
    String actorUsername = actor == null ? "" : actor.username;
    String actorKey = actor == null ? "" : actor.id;

    String sql = "INSERT INTO account_audit (account_id, account_name, account_username, "
        + "action, detail, actor_id, actor_name, actor_username, recorded_at) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    try (Connection connection = db.open();
         PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setString(1, account.id);
      insert.setString(2, account.name);
      insert.setString(3, account.username);
      insert.setString(4, action);
      insert.setString(5, clip(detail));
      insert.setString(6, actorKey);
      insert.setString(7, actorName);
      insert.setString(8, actorUsername);
      insert.setTimestamp(9, Timestamp.from(Instant.now()));
      insert.executeUpdate();
    } catch (SQLException failed) {
      System.err.println("Could not write the account audit row: " + failed.getMessage());
    }
  }

  // Newest first, for the console and Workbench.
  public synchronized Map<String, Object> audit(int limit) {
    if (limit < 1) limit = 20;
    if (limit > 100) limit = 100;

    List<Object> entries = new ArrayList<Object>();
    String sql = "SELECT id, account_id, account_name, account_username, action, detail, "
        + "actor_id, actor_name, actor_username, recorded_at FROM account_audit "
        + "ORDER BY id DESC LIMIT ?";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      query.setInt(1, limit);
      try (ResultSet rows = query.executeQuery()) {
        while (rows.next()) {
          Timestamp at = rows.getTimestamp("recorded_at");
          String action = rows.getString("action");
          entries.add(Json.map(
              "id", rows.getLong("id"),
              "at", at == null ? "" : at.toInstant().toString(),
              "action", action,
              "actionLabel", actionLabel(action),
              "detail", rows.getString("detail"),
              "accountId", rows.getString("account_id"),
              "accountName", rows.getString("account_name"),
              "accountUsername", rows.getString("account_username"),
              "actorId", rows.getString("actor_id"),
              "actorName", rows.getString("actor_name"),
              "actorUsername", rows.getString("actor_username")));
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the account audit log: "
          + failed.getMessage(), failed);
    }

    return Json.map("size", entries.size(), "limit", limit, "entries", entries);
  }

  // A one-line description of what an edit changed.
  private static String describeChanges(Account before, Account after) {
    List<String> changes = new ArrayList<String>();
    if (!before.name.equals(after.name)) {
      changes.add("Name: " + before.name + " -> " + after.name);
    }
    if (!before.username.equals(after.username)) {
      changes.add("Username: " + before.username + " -> " + after.username);
    }
    if (!before.role.equals(after.role)) {
      changes.add("Role: " + before.roleLabel() + " -> " + after.roleLabel());
    }
    if (!before.barangay.equals(after.barangay)) {
      String from = before.barangay.isEmpty() ? "no station" : before.barangay;
      String to = after.barangay.isEmpty() ? "no station" : after.barangay;
      changes.add("Station: " + from + " -> " + to);
    }
    if (before.active != after.active) {
      changes.add(after.active ? "Switched on" : "Switched off");
    }
    if (changes.isEmpty()) return "Saved without changing a field.";

    StringBuilder detail = new StringBuilder();
    for (int i = 0; i < changes.size(); i++) {
      if (i > 0) detail.append("; ");
      detail.append(changes.get(i));
    }
    return detail.toString();
  }

  private static String actionLabel(String action) {
    if (action.equals("created")) return "Created";
    if (action.equals("updated")) return "Edited";
    if (action.equals("disabled")) return "Disabled";
    if (action.equals("enabled")) return "Enabled";
    if (action.equals("password")) return "Password reset";
    if (action.equals("removed")) return "Removed";
    if (action.equals("restored")) return "Restored";
    return action;
  }

  private static String clip(String detail) {
    if (detail.length() <= 400) return detail;
    return detail.substring(0, 397) + "...";
  }

  private Account findById(String id) {
    for (Account account : byId.values()) {
      if (account.id.equals(id)) return account;
    }
    String shown = id;
    if (shown.isEmpty()) shown = "(blank)";
    throw new Store.Refused(404, "No account with the id " + shown + ".");
  }

  private int activeAdmins() {
    int count = 0;
    for (Account account : byId.values()) {
      if (account.isAdmin() && account.active) count++;
    }
    return count;
  }

  private static String role(String raw) {
    String value = raw.trim().toLowerCase(Locale.ROOT);
    if (value.equals(ADMIN) || value.equals(STAFF)) return value;
    throw new Store.Refused(400, "A role is either admin or staff.");
  }

  // Turns a name from the form into one of the 25 names, or "" for none.
  private static String barangay(String raw) {
    if (raw.trim().isEmpty()) return "";
    Barangays.Barangay found = Barangays.find(raw);
    if (found == null) {
      throw new Store.Refused(400, "Choose one of the 25 barangays for that account.");
    }
    return found.name;
  }

  // Squeezes extra spaces out of a name: " Rhea   Dela  Cruz " -> "Rhea Dela Cruz"
  private static String clean(String value) {
    StringBuilder out = new StringBuilder();
    boolean space = false;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (Character.isWhitespace(c)) {
        if (out.length() > 0) space = true;
        continue;
      }
      if (space) {
        out.append(' ');
        space = false;
      }
      out.append(c);
    }
    return out.toString();
  }

  // ------------------------------------------------------ MySQL

  // Reads the account directory. Every request does this, so a change made in
  // MySQL Workbench is used by the next sign-in or console page.
  private void reloadFromDb() {
    Map<String, Account> loaded = new LinkedHashMap<String, Account>();
    int highestId = 0;

    String sql = "SELECT a.id, a.name, a.username, a.role, a.active, a.created_on, "
        + "b.name AS barangay_name, a.password_salt, a.password_hash, a.password_iterations "
        + "FROM accounts a LEFT JOIN barangays b ON b.code = a.barangay_code "
        + "WHERE a.deleted_at IS NULL ORDER BY a.id";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql);
         ResultSet rows = query.executeQuery()) {
      while (rows.next()) {
        String id = rows.getString("id");
        String role = ADMIN.equals(rows.getString("role")) ? ADMIN : STAFF;
        Date created = rows.getDate("created_on");

        byte[] salt = rows.getBytes("password_salt");
        byte[] hash = rows.getBytes("password_hash");
        if (salt == null) salt = new byte[0];
        if (hash == null) hash = new byte[0];

        String barangay = rows.getString("barangay_name");
        if (barangay == null) barangay = "";

        Account account = new Account(id, rows.getString("name"), rows.getString("username"),
            role, rows.getBoolean("active"),
            created == null ? "" : created.toLocalDate().toString(),
            salt, hash, barangay, rows.getInt("password_iterations"));
        loaded.put(id, account);

        if (numericId(id) + 1 > highestId) {
          highestId = numericId(id) + 1;
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the accounts from MySQL: "
          + failed.getMessage(), failed);
    }

    byId.clear();
    byId.putAll(loaded);

    // Archived rows still own their primary-key IDs, so scan every row when
    // picking the next ACC-#### to avoid duplicate-key collisions.
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement("SELECT id FROM accounts");
         ResultSet rows = query.executeQuery()) {
      while (rows.next()) {
        int candidate = numericId(rows.getString(1)) + 1;
        if (candidate > highestId) highestId = candidate;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not scan account ids in MySQL: "
          + failed.getMessage(), failed);
    }

    nextId = Math.max(1, highestId);
  }

  // Writes the current directory into an empty accounts table.
  private void saveAllToDb() {
    try (Connection connection = db.open()) {
      connection.setAutoCommit(false);
      try {
        for (Account account : byId.values()) {
          insertInto(connection, account);
        }
        connection.commit();
      } catch (SQLException failed) {
        connection.rollback();
        throw failed;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not write the accounts to MySQL: "
          + failed.getMessage(), failed);
    }
  }

  private void insertAccount(Account account) {
    try (Connection connection = db.open()) {
      insertInto(connection, account);
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not create the account in MySQL: "
          + failed.getMessage(), failed);
    }
  }

  private static void insertInto(Connection connection, Account account) throws SQLException {
    String sql = "INSERT INTO accounts (id, name, username, role, active, created_on, "
        + "barangay_code, password_salt, password_hash, password_iterations) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setString(1, account.id);
      insert.setString(2, account.name);
      insert.setString(3, account.username);
      insert.setString(4, account.role);
      insert.setBoolean(5, account.active);
      insert.setDate(6, createdOn(account.createdAt));

      String code = barangayCode(account.barangay);
      if (code == null) {
        insert.setNull(7, Types.CHAR);
      } else {
        insert.setString(7, code);
      }

      insert.setBytes(8, account.salt);
      insert.setBytes(9, account.hash);
      insert.setInt(10, account.iterations);
      insert.executeUpdate();
    }
  }

  private void updateAccount(Account account) {
    String sql = "UPDATE accounts SET name = ?, username = ?, role = ?, active = ?, "
        + "barangay_code = ?, password_salt = ?, password_hash = ?, password_iterations = ? "
        + "WHERE id = ?";
    try (Connection connection = db.open();
         PreparedStatement update = connection.prepareStatement(sql)) {
      update.setString(1, account.name);
      update.setString(2, account.username);
      update.setString(3, account.role);
      update.setBoolean(4, account.active);

      String code = barangayCode(account.barangay);
      if (code == null) {
        update.setNull(5, Types.CHAR);
      } else {
        update.setString(5, code);
      }

      update.setBytes(6, account.salt);
      update.setBytes(7, account.hash);
      update.setInt(8, account.iterations);
      update.setString(9, account.id);
      if (update.executeUpdate() == 0) {
        throw new Store.Refused(404, "No account with the id " + account.id + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not save the account to MySQL: "
          + failed.getMessage(), failed);
    }
  }

  private static String barangayCode(String name) {
    Barangays.Barangay found = Barangays.find(name);
    if (found == null) return null;
    return found.code;
  }

  private static Date createdOn(String createdAt) {
    try {
      return Date.valueOf(LocalDate.parse(createdAt));
    } catch (RuntimeException bad) {
      return Date.valueOf(LocalDate.now());
    }
  }

  // "ACC-0007" gives back 7.
  private static int numericId(String id) {
    int dash = id.lastIndexOf('-');
    if (dash < 0) return 0;
    try {
      return Integer.parseInt(id.substring(dash + 1));
    } catch (NumberFormatException notNumeric) {
      return 0;
    }
  }

}
