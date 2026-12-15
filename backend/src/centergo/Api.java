package centergo;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// The Api class answers every request that starts with /api/.
// It reads the JSON body, calls the Store, and sends JSON back.
public final class Api {

  private static final int MAX_BODY = 256 * 1024;

  private final Db db;
  private volatile Store store;
  private volatile Accounts accounts;

  public Api(Db db) {
    this.db = db;
    if (db.prepare()) {
      try {
        openData();
      } catch (RuntimeException failed) {
        System.err.println("The database is connected but the data could not be read: "
            + failed.getMessage());
      }
    }
  }

  // Builds the parts that read and write data. It is called once, either at
  // start-up or on the first request after MySQL comes back.
  private synchronized void openData() {
    if (store != null) return;
    Store opened = new Store(db);
    Accounts openedAccounts = new Accounts(db);
    store = opened;
    accounts = openedAccounts;
  }

  // Every data route calls this first. If MySQL was down when the backend
  // started, it connects and loads the data here instead of failing forever.
  private synchronized void requireData() {
    if (store != null) return;
    if (!db.prepare()) {
      throw new Store.Refused(503,
          "The database is unreachable. Make sure the MySQL84 service is running and database\\app.ini has the right password; "
              + "the console reconnects automatically.");
    }
    try {
      openData();
    } catch (RuntimeException failed) {
      store = null;
      accounts = null;
      throw new Store.Refused(503,
          "The database is connected but the data could not be loaded: " + failed.getMessage());
    }
  }

  // Returns true when this request was for the API.
  public boolean handle(HttpExchange exchange) throws IOException {
    String path = exchange.getRequestURI().getPath();
    if (!path.equals("/api") && !path.startsWith("/api/")) {
      return false;
    }

    exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
    exchange.getResponseHeaders().set("Cache-Control", "no-store");

    if (method(exchange).equals("OPTIONS")) {
      exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
      exchange.getResponseHeaders()
          .set("Access-Control-Allow-Headers", "Content-Type, Authorization");
      exchange.sendResponseHeaders(204, -1);
      return true;
    }

    String authorization = exchange.getRequestHeaders().getFirst("Authorization");
    try {
      Accounts.Account actor = null;
      // /api/health must answer even when the database is down. Every other
      // route needs the data, so this is where a late connection is made.
      if (!path.equals("/api/health")) {
        requireData();
        actor = accounts.find(authorization);
        if (actor == null && needsSignIn(exchange, path)) {
          throw new Store.Refused(401, "Sign in to use the console.");
        }
      }
      send(exchange, 200, route(exchange, path, actor, authorization));
    } catch (Store.Refused refused) {
      send(exchange, refused.status, Json.map("error", refused.getMessage()));
    } catch (IllegalArgumentException bad) {
      send(exchange, 400, Json.map("error", "The request body is not JSON: " + bad.getMessage()));
    } catch (IllegalStateException unavailable) {
      String text = unavailable.getMessage() == null ? "" : unavailable.getMessage();
      String lower = text.toLowerCase(java.util.Locale.ROOT);
      if (lower.contains("mysql") || lower.contains("database") || lower.contains("driver")) {
        System.err.println("Database unavailable: " + text);
        send(exchange, 503, Json.map("error",
            "The database is unreachable. Make sure the MySQL84 service is running and database\\app.ini has the right password, then try again."));
      } else {
        unavailable.printStackTrace();
        send(exchange, 500, Json.map("error", "The backend failed: " + unavailable));
      }
    } catch (RuntimeException failure) {
      failure.printStackTrace();
      send(exchange, 500, Json.map("error", "The backend failed: " + failure));
    }
    return true;
  }

  // Chooses the right action for the path.
  private Object route(HttpExchange exchange, String path, Accounts.Account actor,
                        String authorization) throws IOException {
    if (path.equals("/api/auth/login")) {
      require(exchange, "POST");
      Map<String, Object> details = body(exchange);
      return accounts.login(Json.text(details, "username"), Json.rawText(details, "password"));
    }

    if (path.equals("/api/auth/me")) {
      require(exchange, "GET");
      if (actor == null) throw new Store.Refused(401, "Sign in to use the console.");
      return Json.map("account", actor.toJson());
    }

    if (path.equals("/api/auth/logout")) {
      require(exchange, "POST");
      return Json.map("message", accounts.logout(authorization));
    }

    if (path.equals("/api/accounts")) {
      require(exchange, "GET");
      admin(actor);
      return accounts.list();
    }

    if (path.equals("/api/accounts/create")) {
      require(exchange, "POST");
      return accounts.create(admin(actor).id, body(exchange));
    }

    if (path.equals("/api/accounts/update")) {
      require(exchange, "POST");
      return accounts.update(admin(actor).id, body(exchange));
    }

    if (path.equals("/api/accounts/password")) {
      require(exchange, "POST");
      Accounts.Account administrator = admin(actor);
      return accounts.setPassword(administrator.id, body(exchange));
    }

    if (path.equals("/api/accounts/audit")) {
      require(exchange, "GET");
      admin(actor);
      int limit = 20;
      String asked = query(exchange, "limit");
      if (!asked.isEmpty()) {
        try {
          limit = Integer.parseInt(asked.trim());
        } catch (NumberFormatException notANumber) {
          limit = 20;
        }
      }
      return accounts.audit(limit);
    }

    if (path.equals("/api/accounts/remove")) {
      require(exchange, "POST");
      return accounts.remove(admin(actor).id, body(exchange));
    }

    if (path.equals("/api/accounts/restore")) {
      require(exchange, "POST");
      return accounts.restore(admin(actor).id, body(exchange));
    }

    if (path.equals("/api/archive")) {
      require(exchange, "GET");
      if (actor == null) {
        throw new Store.Refused(401, "Sign in to use the console.");
      }
      // The main administrator reads the whole archive. A station account
      // reads its own shelf lines and its own bulletin posts, and never the
      // deleted accounts.
      Barangays.Barangay own = ownStation(actor);
      if (own == null) {
        return Json.map(
            "medicines", store.archivedMedicines(),
            "accounts", accounts.archived(),
            "announcements", store.archivedAnnouncements());
      }
      return Json.map(
          "medicines", store.archivedMedicines(own.code),
          "accounts", new ArrayList<Object>(),
          "announcements", store.archivedAnnouncements(own.code));
    }

    if (path.equals("/api/health")) {
      require(exchange, "GET");
      Map<String, Object> database = db.health();
      if (!Boolean.TRUE.equals(database.get("connected"))) {
        // Answer 200 even when the database is down: the console reads this
        // body to tell the operator what is wrong.
        return Json.map(
            "service", "center-go-backend",
            "ok", false,
            "database", database);
      }
      try {
        requireData();
      } catch (Store.Refused notReady) {
        return Json.map(
            "service", "center-go-backend",
            "ok", false,
            "database", Json.map(
                "connected", false,
                "target", database.get("target"),
                "error", notReady.getMessage()));
      }
      Map<String, Object> answer = store.health();
      answer.put("ok", true);
      answer.put("database", database);
      return answer;
    }

    if (path.equals("/api/barangays")) {
      require(exchange, "GET");
      return store.barangaysView();
    }

    if (path.equals("/api/medicines")) {
      if (method(exchange).equals("GET")) {
        return store.inventory(readStation(actor, query(exchange, "barangay")));
      }
      require(exchange, "POST");
      Map<String, Object> details = body(exchange);
      String station = stationFor(actor, Json.text(details, "barangay"), false);
      Barangays.Barangay place = station.isEmpty()
          ? Barangays.main()
          : Barangays.findByCode(station);
      Store.Medicine medicine = store.add(details, station);
      return Json.map("message", "Added " + medicine.name + " with "
          + medicine.stockAt(place.code) + " units at " + place.name + ".",
          "medicine", medicine.toJson(place.code));
    }

    if (path.equals("/api/medicines/update")) {
      require(exchange, "POST");
      Map<String, Object> details = body(exchange);
      Store.Medicine medicine = store.update(Json.text(details, "code"), details);
      return Json.map("medicine", medicine.toJson());
    }

    if (path.equals("/api/medicines/stock")) {
      require(exchange, "POST");
      Map<String, Object> details = body(exchange);
      String station = stationFor(actor, Json.text(details, "barangay"), true);
      Store.StockChange change = store.stock(Json.text(details, "code"), delta(details), station);
      return Json.map("message", change.message,
          "medicine", change.medicine.toJson(station), "barangay", change.barangay);
    }

    if (path.equals("/api/medicines/remove")) {
      require(exchange, "POST");
      return Json.map("message", store.remove(Json.text(body(exchange), "code")));
    }

    if (path.equals("/api/medicines/restore")) {
      require(exchange, "POST");
      String code = Json.text(body(exchange), "code");
      // A station account brings back only the lines its own shelf held.
      Barangays.Barangay own = ownStation(actor);
      if (own != null && !store.archivedMedicineAt(code, own.code)) {
        throw new Store.Refused(403,
            "This account can only restore " + own.name + "'s shelf lines.");
      }
      return Json.map("message", store.restore(code));
    }

    if (path.equals("/api/announcements")) {
      if (method(exchange).equals("GET")) {
        boolean pinnedFirst = "pinned".equalsIgnoreCase(query(exchange, "sort"));
        String requested = query(exchange, "barangay");
        String station = "";
        if (!requested.isEmpty()) {
          Barangays.Barangay found = Barangays.lookup(requested);
          if (found == null) {
            throw new Store.Refused(400, "Choose one of the 25 barangay stations.");
          }
          station = found.code;
        }
        List<Object> rows = new ArrayList<Object>();
        List<Store.Announcement> all = store.announcements(pinnedFirst, station);
        for (int i = 0; i < all.size(); i++) {
          rows.add(all.get(i).toJson());
        }
        return rows;
      }
      require(exchange, "POST");
      Store.Announcement created = store.addAnnouncement(body(exchange));
      return Json.map("message", "Added an announcement.", "announcement", created.toJson());
    }

    if (path.equals("/api/dsa")) {
      require(exchange, "GET");
      return store.dsaSummary();
    }

    if (path.equals("/api/history")) {
      require(exchange, "GET");
      return store.history();
    }

    if (path.equals("/api/movements")) {
      require(exchange, "GET");
      return store.movements(readStation(actor, query(exchange, "barangay")));
    }

    if (path.equals("/api/undo")) {
      require(exchange, "POST");
      admin(actor);
      Store.StockChange change = store.undo();
      return Json.map("message", change.message,
          "medicine", change.medicine.toJson(), "barangay", change.barangay);
    }

    if (path.equals("/api/waitlist")) {
      require(exchange, "GET");
      return store.waitlistView();
    }

    if (path.equals("/api/waitlist/add")) {
      require(exchange, "POST");
      Store.Patient joined = store.joinWaitlist(Json.text(body(exchange), "name"));
      return Json.map("message", joined.name + " joined the line as " + joined.ticket + ".",
          "patient", joined.toJson());
    }

    if (path.equals("/api/waitlist/next")) {
      require(exchange, "POST");
      Store.Patient served = store.serveNext();
      return Json.map("message", "Serving " + served.name + " (" + served.ticket + ").",
          "patient", served.toJson());
    }

    if (path.equals("/api/bst")) {
      require(exchange, "GET");
      return store.bstView(query(exchange, "code"));
    }

    if (path.equals("/api/rank")) {
      require(exchange, "GET");
      return store.rank(query(exchange, "by"));
    }

    if (path.equals("/api/search")) {
      require(exchange, "GET");
      return store.searchByName(query(exchange, "name"));
    }

    if (path.equals("/api/referrals")) {
      require(exchange, "GET");
      String from = query(exchange, "from");
      String to = query(exchange, "to");
      if (from.isEmpty() || to.isEmpty()) {
        return store.referralsView();
      }
      return store.referralRoute(from, to);
    }

    if (path.equals("/api/announcements/update")) {
      require(exchange, "POST");
      Store.Announcement updated = store.updateAnnouncement(body(exchange));
      return Json.map("announcement", updated.toJson());
    }

    if (path.equals("/api/announcements/remove")) {
      require(exchange, "POST");
      return Json.map("message", store.removeAnnouncement(Json.text(body(exchange), "id")));
    }

    if (path.equals("/api/announcements/restore")) {
      require(exchange, "POST");
      String id = Json.text(body(exchange), "id");
      // A station account brings back only the posts filed under its barangay;
      // a station-wide notice stays with the main administrator.
      Barangays.Barangay own = ownStation(actor);
      if (own != null) {
        String place = store.archivedAnnouncementStation(id);
        if (place == null) {
          throw new Store.Refused(404, "No archived announcement has id " + id + ".");
        }
        if (!place.equalsIgnoreCase(own.code)) {
          throw new Store.Refused(403,
              "This account can only restore " + own.name + "'s bulletin posts.");
        }
      }
      return Json.map("message", store.restoreAnnouncement(id));
    }

    if (path.equals("/api/announcements/pin")) {
      require(exchange, "POST");
      Store.Announcement pinned = store.pin(Json.text(body(exchange), "id"));
      String message;
      if (pinned.pinned) {
        message = "Featured \u201C" + pinned.title + "\u201D on the public bulletin.";
      } else {
        message = "Removed \u201C" + pinned.title + "\u201D from the featured list.";
      }
      return Json.map("message", message, "announcement", pinned.toJson());
    }

    throw new Store.Refused(404, "No API route for " + path + ".");
  }

  // Every POST needs a signed-in browser, except the login route.
  private static boolean needsSignIn(HttpExchange exchange, String path) {
    return method(exchange).equals("POST") && !path.equals("/api/auth/login");
  }

  // The station a write works on. A barangay staff account is always kept
  // inside its own barangay; the main administrator may choose any station.
  private static String stationFor(Accounts.Account actor, String requested, boolean required) {
    String wanted = requested == null ? "" : requested.trim();

    if (actor != null && !actor.isAdmin()) {
      Barangays.Barangay own = Barangays.find(actor.barangay);
      if (own != null) {
        if (!wanted.isEmpty() && !wanted.equalsIgnoreCase(own.code)
            && !wanted.equalsIgnoreCase(own.name)) {
          throw new Store.Refused(403,
              "This account can only work on " + own.name + "'s shelves.");
        }
        return own.code;
      }
      // A general staff account (the original rhea.nurse / marco.dizon seeds)
      // has no barangay of its own, so it may choose a station like the admin.
    }

    if (wanted.isEmpty()) {
      if (required) {
        throw new Store.Refused(400, "Choose a barangay station first.");
      }
      return "";
    }

    Barangays.Barangay found = Barangays.lookup(wanted);
    if (found == null) {
      throw new Store.Refused(400, "Choose one of the 25 barangay stations.");
    }
    return found.code;
  }

  // A read is public, but a signed-in staff account only reads its own shelf.
  private static String readStation(Accounts.Account actor, String requested) {
    if (actor != null && !actor.isAdmin()) {
      Barangays.Barangay own = Barangays.find(actor.barangay);
      if (own != null) return own.code;
    }
    return stationFor(actor, requested, false);
  }

  // The barangay a signed-in staff account is tied to, or null for the main
  // administrator and for the older station-less staff accounts.
  private static Barangays.Barangay ownStation(Accounts.Account actor) {
    if (actor == null || actor.isAdmin()) return null;
    return Barangays.find(actor.barangay);
  }

  private static Accounts.Account admin(Accounts.Account actor) {
    if (actor == null) {
      throw new Store.Refused(401, "Sign in to use the console.");
    }
    if (!actor.isAdmin()) {
      throw new Store.Refused(403, "Only the main administrator manages accounts.");
    }
    return actor;
  }

  private static void require(HttpExchange exchange, String wanted) {
    if (!method(exchange).equals(wanted)) {
      throw new Store.Refused(405, "This route answers " + wanted + " only.");
    }
  }

  private static String method(HttpExchange exchange) {
    return exchange.getRequestMethod().toUpperCase();
  }

  // Reads the request body and turns it into a map.
  private static Map<String, Object> body(HttpExchange exchange) throws IOException {
    byte[] raw;
    InputStream in = exchange.getRequestBody();
    try {
      raw = in.readNBytes(MAX_BODY + 1);
    } finally {
      in.close();
    }

    if (raw.length > MAX_BODY) {
      throw new Store.Refused(413, "That body is too large.");
    }

    String text = new String(raw, StandardCharsets.UTF_8).trim();
    if (text.isEmpty()) {
      return Json.map();
    }

    Object parsed = Json.parse(text);
    if (!(parsed instanceof Map)) {
      throw new Store.Refused(400, "The body must be a JSON object.");
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> answer = (Map<String, Object>) parsed;
    return answer;
  }

  // Reads the "delta" field of a stock change. It may be negative.
  private static int delta(Map<String, Object> body) {
    Object value = body.get("delta");
    if (value instanceof Number) {
      return ((Number) value).intValue();
    }
    if (value instanceof String) {
      String text = ((String) value).trim();
      try {
        return Integer.parseInt(text);
      } catch (NumberFormatException notANumber) {
        // Fall through to the error below.
      }
    }
    throw new Store.Refused(400, "A stock change needs a number of units.");
  }

  // Reads one value from the query string, like ?code=MED-0001
  private static String query(HttpExchange exchange, String key) {
    String raw = exchange.getRequestURI().getRawQuery();
    if (raw == null) return "";

    String[] pairs = raw.split("&");
    for (int i = 0; i < pairs.length; i++) {
      String pair = pairs[i];
      int equals = pair.indexOf('=');
      String name = pair;
      String value = "";
      if (equals >= 0) {
        name = pair.substring(0, equals);
        value = pair.substring(equals + 1);
      }
      if (name.equals(key)) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
      }
    }
    return "";
  }

  // Writes the JSON answer to the browser.
  private static void send(HttpExchange exchange, int status, Object payload) throws IOException {
    byte[] bytes = Json.write(payload).getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
    exchange.sendResponseHeaders(status, bytes.length);
    OutputStream out = exchange.getResponseBody();
    try {
      out.write(bytes);
    } finally {
      out.close();
    }
  }
}
