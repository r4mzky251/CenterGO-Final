package centergo;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The Store is the "memory" of the station. It keeps the medicines, the
// announcements, the waiting list and the activity log, and it does the small
// data structure exercises (heap, stack, queue, tree, graph...).
public final class Store {

  // ------------------------------------------------------ our data classes

  // One medicine on the shelf. Each barangay station has its own count.
  public static class Medicine {
    public String code;
    public String name;
    public String category;
    public String form;
    public String unit;
    public int reorderLevel;
    public String expiry;
    public String updatedAt;
    public Map<String, Integer> stock;

    public Medicine(String code, String name, String category, String form, String unit,
                    int reorderLevel, String expiry, String updatedAt,
                    Map<String, Integer> stock) {
      this.code = code;
      this.name = name;
      this.category = category;
      this.form = form;
      this.unit = unit;
      this.reorderLevel = reorderLevel;
      this.expiry = expiry;
      this.updatedAt = updatedAt;
      this.stock = stock;
    }

    // Units on the shelf at one barangay station.
    public int stockAt(String barangayCode) {
      if (barangayCode == null || barangayCode.isEmpty()) return 0;
      Integer value = stock.get(barangayCode);
      if (value == null) return 0;
      return value.intValue();
    }

    // Units across every station, used by the network-wide list.
    public int totalStock() {
      int total = 0;
      for (Integer value : stock.values()) {
        total = total + value.intValue();
      }
      return total;
    }

    // OUT_OF_STOCK, LOW_STOCK or IN_STOCK for the whole network.
    public String status() {
      int total = totalStock();
      if (total == 0) return "OUT_OF_STOCK";
      if (total <= reorderLevel) return "LOW_STOCK";
      return "IN_STOCK";
    }

    public String statusLabel() {
      if (status().equals("OUT_OF_STOCK")) return "Out of stock";
      if (status().equals("LOW_STOCK")) return "Low stock";
      return "In stock";
    }

    // The same three states for one station.
    public String statusAt(String barangayCode) {
      int units = stockAt(barangayCode);
      if (units == 0) return "OUT_OF_STOCK";
      if (units <= reorderLevel) return "LOW_STOCK";
      return "IN_STOCK";
    }

    public String statusLabelAt(String barangayCode) {
      if (statusAt(barangayCode).equals("OUT_OF_STOCK")) return "Out of stock";
      if (statusAt(barangayCode).equals("LOW_STOCK")) return "Low stock";
      return "In stock";
    }

    // How many units are missing before we reach the reorder level.
    public int shortage() {
      return reorderLevel - totalStock();
    }

    public int shortageAt(String barangayCode) {
      return reorderLevel - stockAt(barangayCode);
    }

    // A station view when a barangay code is given, the network view otherwise.
    public Map<String, Object> toJson(String barangayCode) {
      boolean oneStation = barangayCode != null && !barangayCode.isEmpty();
      int units = oneStation ? stockAt(barangayCode) : totalStock();
      String state = oneStation ? statusAt(barangayCode) : status();
      String label = oneStation ? statusLabelAt(barangayCode) : statusLabel();

      return Json.map(
          "code", code,
          "name", name,
          "category", category,
          "form", form,
          "unit", unit,
          "stock", units,
          "totalStock", totalStock(),
          "stations", stock,
          "reorderLevel", reorderLevel,
          "expiry", expiry,
          "status", state,
          "statusLabel", label,
          "updatedAt", updatedAt);
    }

    public Map<String, Object> toJson() {
      return toJson("");
    }

    public int stationsLowCount() {
      int count = 0;
      List<Barangays.Barangay> all = Barangays.all();
      for (int i = 0; i < all.size(); i++) {
        if (stockAt(all.get(i).code) <= reorderLevel) count++;
      }
      return count;
    }

    public int stationsOutCount() {
      int count = 0;
      List<Barangays.Barangay> all = Barangays.all();
      for (int i = 0; i < all.size(); i++) {
        if (stockAt(all.get(i).code) == 0) count++;
      }
      return count;
    }

    public Barangays.Barangay worstStation() {
      List<Barangays.Barangay> all = Barangays.all();
      Barangays.Barangay worst = all.get(0);
      int lowest = stockAt(worst.code);
      for (int i = 1; i < all.size(); i++) {
        Barangays.Barangay candidate = all.get(i);
        int units = stockAt(candidate.code);
        if (units < lowest) {
          lowest = units;
          worst = candidate;
        }
      }
      return worst;
    }

    // The restock list leaves out updatedAt and the full station map.
    public Map<String, Object> toRestockJson(String barangayCode) {
      boolean oneStation = barangayCode != null && !barangayCode.isEmpty();
      int units = oneStation ? stockAt(barangayCode) : totalStock();
      int stationsLow = stationsLowCount();
      int stationsOut = stationsOutCount();
      String state;
      String label;
      if (oneStation) {
        state = statusAt(barangayCode);
        label = statusLabelAt(barangayCode);
      } else if (units == 0) {
        state = "OUT_OF_STOCK";
        label = "Out of stock";
      } else if (units <= reorderLevel || stationsOut > 0 || stationsLow > 0) {
        state = "LOW_STOCK";
        label = stationsOut > 0 ? stationsOut + " stations out" : "Low stock";
      } else {
        state = "IN_STOCK";
        label = "In stock";
      }

      Barangays.Barangay worst = worstStation();
      return Json.map(
          "code", code,
          "name", name,
          "category", category,
          "form", form,
          "unit", unit,
          "stock", units,
          "reorderLevel", reorderLevel,
          "expiry", expiry,
          "status", state,
          "statusLabel", label,
          "stationsLow", stationsLow,
          "stationsOut", stationsOut,
          "worstStationCode", worst.code,
          "worstStationName", worst.name,
          "worstStationStock", stockAt(worst.code));
    }
  }

  // One announcement on the bulletin.
  public static class Announcement {
    public String id;
    public String category;
    public String barangayCode;
    public String title;
    public String date;
    public String image;
    public String excerpt;
    public String body;
    public String metricValue;
    public String metricLabel;
    public boolean pinned;
    public String updatedAt;

    public Announcement(String id, String category, String barangayCode, String title, String date,
                        String image, String excerpt, String body, String metricValue,
                        String metricLabel, boolean pinned, String updatedAt) {
      this.id = id;
      this.category = category;
      this.barangayCode = barangayCode;
      this.title = title;
      this.date = date;
      this.image = image;
      this.excerpt = excerpt;
      this.body = body;
      this.metricValue = metricValue;
      this.metricLabel = metricLabel;
      this.pinned = pinned;
      this.updatedAt = updatedAt;
    }

    public Map<String, Object> toJson() {
      String place = "";
      if (barangayCode != null && !barangayCode.isEmpty()) {
        Barangays.Barangay found = Barangays.findByCode(barangayCode);
        if (found != null) place = found.name;
      }
      return Json.map(
          "id", id,
          "category", category,
          "barangayCode", barangayCode == null ? "" : barangayCode,
          "barangay", place,
          "title", title,
          "date", date,
          "image", image,
          "excerpt", excerpt,
          "body", body,
          "metrics", Json.list(Json.map("value", metricValue, "label", metricLabel)),
          "pinned", pinned,
          "updatedAt", updatedAt);
    }
  }

  // One patient in the waiting list.
  public static class Patient {
    public String ticket;
    public String name;
    public String joinedAt;

    public Patient(String ticket, String name, String joinedAt) {
      this.ticket = ticket;
      this.name = name;
      this.joinedAt = joinedAt;
    }

    public Map<String, Object> toJson() {
      return Json.map(
          "ticket", ticket,
          "name", name,
          "joinedAt", joinedAt);
    }
  }

  // One restock or dispense action, shown on the Inventory desk.
  public static class Movement {
    public String code;
    public String name;
    public int delta;
    public int after;
    public String at;
    public String barangayCode;
    public String barangay;

    public Movement(String code, String name, int delta, int after, String at,
                    String barangayCode, String barangay) {
      this.code = code;
      this.name = name;
      this.delta = delta;
      this.after = after;
      this.at = at;
      this.barangayCode = barangayCode;
      this.barangay = barangay;
    }

    public Map<String, Object> toJson() {
      return Json.map(
          "code", code,
          "name", name,
          "delta", delta,
          "after", after,
          "at", at,
          "barangayCode", barangayCode,
          "barangay", barangay);
    }
  }

  // The answer after a stock change: the updated medicine and a message.
  public static class StockChange {
    public Medicine medicine;
    public String message;
    public String barangay;

    public StockChange(Medicine medicine, String message, String barangay) {
      this.medicine = medicine;
      this.message = message;
      this.barangay = barangay;
    }
  }

  // One box on the undo stack: the station and its count before the change.
  private static class Before {
    String code;
    String barangay;
    int units;

    Before(String code, String barangay, int units) {
      this.code = code;
      this.barangay = barangay;
      this.units = units;
    }
  }

  // Thrown when a request cannot be done. The Api class turns it into a JSON error.
  public static class Refused extends RuntimeException {
    public int status;

    Refused(int status, String message) {
      super(message);
      this.status = status;
    }
  }

  // ------------------------------------------------------ fields

  private static final int WAITING_CAPACITY = 8;
  private static final int LOG_LIMIT = 30;
  private static final int MOVEMENT_LIMIT = 10;
  private static final int UNDO_LIMIT = 20;

  private final Db db;
  private final List<Medicine> shelves = new ArrayList<Medicine>();
  private final Map<String, Medicine> byCode = new HashMap<String, Medicine>();
  private final Set<String> categories = new HashSet<String>();

  private final SimpleLinkedList<String> activity = new SimpleLinkedList<String>();
  private final SimpleStack<Before> undoStack = new SimpleStack<Before>(UNDO_LIMIT);
  private final SimpleQueue<Patient> waiting = new SimpleQueue<Patient>(WAITING_CAPACITY);
  private final ReferralGraph referrals = new ReferralGraph();

  private final List<Announcement> bulletin = new ArrayList<Announcement>();
  private final String started = now();
  private int nextTicket = 1;

  public Store(Db db) {
    this.db = db;
    reload();
    log("Station opened: " + shelves.size() + " shelf lines and "
        + bulletin.size() + " announcements from MySQL.");
  }

  // Reads the shelves and every station's counts from MySQL. The console polls
  // and MySQL Workbench may be editing the same rows, so each read starts from
  // the database instead of trusting a copy left in memory.
  private void reload() {
    List<Medicine> loaded = new ArrayList<Medicine>();
    List<Announcement> loadedBulletin = new ArrayList<Announcement>();
    Map<String, Map<String, Integer>> counts = new HashMap<String, Map<String, Integer>>();

    try (Connection connection = db.open()) {
      connection.setAutoCommit(false);
      try {
        try (PreparedStatement query = connection.prepareStatement(
                 "SELECT medicine_code, barangay_code, units FROM station_stock");
             ResultSet rows = query.executeQuery()) {
          while (rows.next()) {
            String code = rows.getString("medicine_code");
            Map<String, Integer> shelf = counts.get(code);
            if (shelf == null) {
              shelf = emptyCounts();
              counts.put(code, shelf);
            }
            shelf.put(rows.getString("barangay_code"), rows.getInt("units"));
          }
        }

        try (PreparedStatement query = connection.prepareStatement(
                 "SELECT code, name, category, form, unit, reorder_level, expiry, updated_at "
                     + "FROM medicines WHERE deleted_at IS NULL ORDER BY code");
             ResultSet rows = query.executeQuery()) {
          while (rows.next()) {
            String code = rows.getString("code");
            Map<String, Integer> shelf = counts.get(code);
            if (shelf == null) shelf = emptyCounts();

            Date expiry = rows.getDate("expiry");
            Timestamp updated = rows.getTimestamp("updated_at");

            loaded.add(new Medicine(
                code,
                rows.getString("name"),
                rows.getString("category"),
                rows.getString("form"),
                rows.getString("unit"),
                rows.getInt("reorder_level"),
                expiry == null ? "" : expiry.toLocalDate().toString(),
                updated == null ? now() : updated.toInstant().toString(),
                shelf));
          }
        }

        String bulletinSql = "SELECT id, category, barangay_code, title, published_on, image, "
            + "excerpt, body, metric_value, metric_label, pinned, updated_at "
            + "FROM announcements WHERE deleted_at IS NULL ORDER BY id";
        try (PreparedStatement query = connection.prepareStatement(bulletinSql);
             ResultSet rows = query.executeQuery()) {
          while (rows.next()) {
            Date published = rows.getDate("published_on");
            Timestamp updated = rows.getTimestamp("updated_at");
            loadedBulletin.add(new Announcement(
                rows.getString("id"),
                rows.getString("category"),
                rows.getString("barangay_code"),
                rows.getString("title"),
                published == null ? "" : published.toLocalDate().toString(),
                rows.getString("image"),
                rows.getString("excerpt"),
                rows.getString("body"),
                rows.getString("metric_value"),
                rows.getString("metric_label"),
                rows.getBoolean("pinned"),
                updated == null ? now() : updated.toInstant().toString()));
          }
        }
        connection.commit();
      } catch (SQLException failed) {
        connection.rollback();
        throw failed;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the shelves from MySQL: "
          + failed.getMessage(), failed);
    }

    shelves.clear();
    shelves.addAll(loaded);
    refreshIndexes();

    bulletin.clear();
    bulletin.addAll(loadedBulletin);
  }

  // The 25 stations, each starting at zero, so every shelf reports a key for
  // every barangay even before a row is written for it.
  private static Map<String, Integer> emptyCounts() {
    Map<String, Integer> shelf = new HashMap<String, Integer>();
    List<Barangays.Barangay> all = Barangays.all();
    for (int i = 0; i < all.size(); i++) {
      shelf.put(all.get(i).code, 0);
    }
    return shelf;
  }

  private static void insertAnnouncement(Connection connection, Announcement announcement)
      throws SQLException {
    String sql = "INSERT INTO announcements (id, category, barangay_code, title, published_on, "
        + "image, excerpt, body, metric_value, metric_label, pinned, updated_at) "
        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setString(1, announcement.id);
      insert.setString(2, announcement.category);
      if (announcement.barangayCode == null || announcement.barangayCode.isEmpty()) {
        insert.setNull(3, Types.VARCHAR);
      } else {
        insert.setString(3, announcement.barangayCode);
      }
      insert.setString(4, announcement.title);
      insert.setDate(5, announcementDate(announcement.date));
      insert.setString(6, announcement.image);
      insert.setString(7, announcement.excerpt);
      insert.setString(8, announcement.body);
      insert.setString(9, announcement.metricValue);
      insert.setString(10, announcement.metricLabel);
      insert.setBoolean(11, announcement.pinned);
      insert.setTimestamp(12, Timestamp.from(instant(announcement.updatedAt)));
      insert.executeUpdate();
    }
  }

  private static Date announcementDate(String date) {
    try {
      return Date.valueOf(LocalDate.parse(date));
    } catch (RuntimeException bad) {
      return Date.valueOf(LocalDate.now());
    }
  }

  private static void insertMedicine(Connection connection, Medicine medicine)
      throws SQLException {
    String sql = "INSERT INTO medicines (code, name, category, form, unit, reorder_level, "
        + "expiry, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      insert.setString(1, medicine.code);
      insert.setString(2, medicine.name);
      insert.setString(3, medicine.category);
      insert.setString(4, medicine.form);
      insert.setString(5, medicine.unit);
      insert.setInt(6, medicine.reorderLevel);
      bindExpiry(insert, 7, medicine.expiry);
      insert.setTimestamp(8, Timestamp.from(instant(medicine.updatedAt)));
      insert.executeUpdate();
    }
  }

  // One row for every barangay, including the stations holding zero units.
  private static void insertStock(Connection connection, Medicine medicine)
      throws SQLException {
    String sql = "INSERT INTO station_stock (medicine_code, barangay_code, units) "
        + "VALUES (?, ?, ?)";
    try (PreparedStatement insert = connection.prepareStatement(sql)) {
      List<Barangays.Barangay> all = Barangays.all();
      for (int i = 0; i < all.size(); i++) {
        insert.setString(1, medicine.code);
        insert.setString(2, all.get(i).code);
        insert.setInt(3, medicine.stockAt(all.get(i).code));
        insert.addBatch();
      }
      insert.executeBatch();
    }
  }

  private static void bindExpiry(PreparedStatement statement, int index, String expiry)
      throws SQLException {
    if (expiry == null || expiry.isEmpty()) {
      statement.setNull(index, Types.DATE);
    } else {
      statement.setDate(index, Date.valueOf(LocalDate.parse(expiry)));
    }
  }

  private static Instant instant(String value) {
    try {
      return Instant.parse(value);
    } catch (RuntimeException bad) {
      return Instant.now();
    }
  }

  // Rebuilds the code map and the category set after a change.
  private void refreshIndexes() {
    byCode.clear();
    categories.clear();
    for (int i = 0; i < shelves.size(); i++) {
      Medicine medicine = shelves.get(i);
      byCode.put(medicine.code.toUpperCase(), medicine);
      categories.add(medicine.category);
    }
  }

  // Adds a line to the activity log, newest first, and drops the oldest one.
  private void log(String text) {
    activity.addFirst(text);
    while (activity.count() > LOG_LIMIT) {
      activity.removeLast();
    }
  }

  private String ticket() {
    String value = "P-" + String.format("%03d", nextTicket);
    nextTicket++;
    return value;
  }

  private static String now() {
    return Instant.now().toString();
  }

  // ------------------------------------------------------ the inventory desk

  public synchronized Map<String, Object> inventory(String barangayCode) {
    reload();
    Barangays.Barangay station = null;
    if (barangayCode != null && !barangayCode.isEmpty()) {
      station = Barangays.findByCode(barangayCode);
      if (station == null) {
        throw new Refused(400, "Choose one of the 25 barangay stations.");
      }
    }

    List<Medicine> copy = new ArrayList<Medicine>(shelves);
    String code = station == null ? "" : station.code;

    List<Object> restock = new ArrayList<Object>();
    List<Medicine> ordered = restockOrder(copy, code);
    for (int i = 0; i < ordered.size(); i++) {
      restock.add(ordered.get(i).toRestockJson(code));
    }

    int below = 0;
    int out = 0;
    int stationsOut = 0;
    int units = 0;
    for (int i = 0; i < copy.size(); i++) {
      Medicine medicine = copy.get(i);
      int count = unitsAt(medicine, code);
      if (station == null) {
        if (needsNetworkRestock(medicine)) below++;
        if (count == 0) out++;
        if (medicine.stationsOutCount() > 0) stationsOut++;
      } else {
        if (count <= medicine.reorderLevel) below++;
        if (count == 0) out++;
      }
      units = units + count;
    }

    Map<String, Object> summary = Json.map(
        "tracked", copy.size(),
        "belowReorder", below,
        "outOfStock", out,
        "stationsOut", stationsOut,
        "unitsOnHand", units);

    List<Object> rows = new ArrayList<Object>();
    for (int i = 0; i < copy.size(); i++) {
      rows.add(copy.get(i).toJson(code));
    }

    Map<String, Object> place;
    if (station == null) {
      place = Json.map("code", "", "name", "All barangays", "mainStation", false);
    } else {
      place = Json.map("code", station.code, "name", station.name,
          "mainStation", station.mainStation);
    }

    return Json.map(
        "station", place,
        "summary", summary,
        "medicines", rows,
        "restockOrder", restock,
        "categories", Json.map("children", categoryTree(copy, code)));
  }

  // Units at one station, or across every station when the code is empty.
  static int unitsAt(Medicine medicine, String barangayCode) {
    if (barangayCode == null || barangayCode.isEmpty()) return medicine.totalStock();
    return medicine.stockAt(barangayCode);
  }

  // The 25 stations, with how many lines and units each one has on hand.
  public synchronized Map<String, Object> barangaysView() {
    reload();
    List<Object> rows = new ArrayList<Object>();
    List<Barangays.Barangay> all = Barangays.all();

    for (int i = 0; i < all.size(); i++) {
      Barangays.Barangay barangay = all.get(i);
      int inStock = 0;
      int units = 0;

      for (int j = 0; j < shelves.size(); j++) {
        int count = shelves.get(j).stockAt(barangay.code);
        if (count > 0) inStock++;
        units = units + count;
      }

      rows.add(Json.map(
          "code", barangay.code,
          "name", barangay.name,
          "slug", barangay.slug,
          "mainStation", barangay.mainStation,
          "available", inStock,
          "units", units));
    }

    return Json.map("size", rows.size(), "barangays", rows);
  }

  // In network view ("All barangays"), flag medicines that are low overall,
  // low across all 25 stations, or out of stock at any station.
  private static boolean needsNetworkRestock(Medicine medicine) {
    return medicine.shortage() >= 0
        || medicine.stationsOutCount() > 0
        || medicine.stationsLowCount() >= Barangays.all().size();
  }

  // A max-heap: the worst shortage at this station (or across stations) comes out first.
  static List<Medicine> restockOrder(List<Medicine> shelves, String barangayCode) {
    boolean network = barangayCode == null || barangayCode.isEmpty();
    List<Medicine> heap = new ArrayList<Medicine>();
    for (int i = 0; i < shelves.size(); i++) {
      Medicine medicine = shelves.get(i);
      if (network ? needsNetworkRestock(medicine) : shortageAt(medicine, barangayCode) >= 0) {
        heap.add(medicine);
      }
    }

    for (int i = heap.size() / 2 - 1; i >= 0; i--) {
      siftDown(heap, i, heap.size(), barangayCode);
    }

    List<Medicine> ordered = new ArrayList<Medicine>();
    int size = heap.size();
    while (size > 0) {
      ordered.add(heap.get(0));
      size--;
      heap.set(0, heap.get(size));
      siftDown(heap, 0, size, barangayCode);
    }
    return ordered;
  }

  // The shortage priority at one station, or across the network when the code is empty.
  private static int shortageAt(Medicine medicine, String barangayCode) {
    if (barangayCode == null || barangayCode.isEmpty()) {
      return medicine.stationsOutCount() * 10000
          + medicine.stationsLowCount() * 100
          + Math.max(0, medicine.shortage());
    }
    return medicine.shortageAt(barangayCode);
  }

  private static void siftDown(List<Medicine> heap, int start, int size,
                               String barangayCode) {
    int parent = start;
    while (true) {
      int left = parent * 2 + 1;
      if (left >= size) return;
      int right = left + 1;
      int larger = left;
      if (right < size && above(heap.get(right), heap.get(left), barangayCode)) {
        larger = right;
      }
      if (!above(heap.get(larger), heap.get(parent), barangayCode)) return;
      Medicine held = heap.get(parent);
      heap.set(parent, heap.get(larger));
      heap.set(larger, held);
      parent = larger;
    }
  }

  // True when "a" should come out of the heap before "b".
  private static boolean above(Medicine a, Medicine b, String barangayCode) {
    int aShortage = shortageAt(a, barangayCode);
    int bShortage = shortageAt(b, barangayCode);
    if (aShortage != bShortage) {
      return aShortage > bShortage;
    }
    return a.code.compareTo(b.code) < 0;
  }

  // Categories at the top, forms under each category, units in each form.
  static List<Object> categoryTree(List<Medicine> shelves, String barangayCode) {
    List<String> names = new ArrayList<String>();
    for (int i = 0; i < shelves.size(); i++) {
      String category = shelves.get(i).category;
      if (!names.contains(category)) names.add(category);
    }
    sortByString(names);

    List<Object> tree = new ArrayList<Object>();
    for (int i = 0; i < names.size(); i++) {
      String name = names.get(i);

      List<String> forms = new ArrayList<String>();
      for (int j = 0; j < shelves.size(); j++) {
        Medicine medicine = shelves.get(j);
        if (medicine.category.equals(name) && !forms.contains(medicine.form)) {
          forms.add(medicine.form);
        }
      }
      sortByString(forms);

      List<Object> rows = new ArrayList<Object>();
      for (int j = 0; j < forms.size(); j++) {
        String form = forms.get(j);
        int units = 0;
        for (int k = 0; k < shelves.size(); k++) {
          Medicine medicine = shelves.get(k);
          if (medicine.category.equals(name) && medicine.form.equals(form)) {
            units = units + unitsAt(medicine, barangayCode);
          }
        }
        rows.add(Json.map("name", form, "units", units));
      }
      tree.add(Json.map("name", name, "children", rows));
    }
    return tree;
  }

  // Insertion sort for a list of words.
  static void sortByString(List<String> items) {
    for (int i = 1; i < items.size(); i++) {
      String held = items.get(i);
      int j = i - 1;
      while (j >= 0 && items.get(j).compareTo(held) > 0) {
        items.set(j + 1, items.get(j));
        j--;
      }
      items.set(j + 1, held);
    }
  }

  // A new line starts at one station. The other 24 stations start at zero,
  // and the station can be restocked like any other shelf.
  public synchronized Medicine add(Map<String, Object> details, String barangayCode) {
    Barangays.Barangay station = station(barangayCode, true);
    reload();

    Map<String, Integer> counts = emptyCounts();
    int opening = Json.count(details, "stock");
    counts.put(station.code, opening);

    Medicine medicine = new Medicine(
        nextCode(),
        required(details, "name", "A shelf line needs a name."),
        required(details, "category", "A shelf line needs a category."),
        fallback(Json.text(details, "form"), "Tablet"),
        fallback(Json.text(details, "unit"), "unit"),
        Json.count(details, "reorderLevel"),
        expiry(details),
        now(),
        counts);

    boolean freshCategory = !categories.contains(medicine.category);

    try (Connection connection = db.open()) {
      connection.setAutoCommit(false);
      try {
        insertMedicine(connection, medicine);
        insertStock(connection, medicine);
        connection.commit();
      } catch (SQLException failed) {
        connection.rollback();
        throw failed;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not add the shelf line: "
          + failed.getMessage(), failed);
    }

    reload();
    Medicine saved = byCode.get(medicine.code.toUpperCase());
    if (saved == null) saved = medicine;

    if (freshCategory) {
      log("New category on file: " + saved.category + " (first line: " + saved.name + ").");
    }
    log("Added " + saved.name + " (" + saved.code + ") with " + opening
        + " units at " + station.name + ".");
    return saved;
  }

  // The station a change happens at. A new line falls back to the main station
  // when the console is looking at all barangays at once.
  private static Barangays.Barangay station(String barangayCode, boolean fallbackToMain) {
    if (barangayCode == null || barangayCode.trim().isEmpty()) {
      if (fallbackToMain) return Barangays.main();
      throw new Refused(400, "Choose a barangay station first.");
    }
    Barangays.Barangay found = Barangays.findByCode(barangayCode);
    if (found == null) found = Barangays.find(barangayCode);
    if (found == null) {
      throw new Refused(400, "Choose one of the 25 barangay stations.");
    }
    return found;
  }

  // The display name of a station code, like BRG-01 -> Alawihao.
  private static String stationName(String barangayCode) {
    Barangays.Barangay found = Barangays.findByCode(barangayCode);
    if (found == null) return "";
    return found.name;
  }

  public synchronized Medicine update(String code, Map<String, Object> details) {
    reload();
    int index = indexOf(code);
    Medicine current = shelves.get(index);

    Medicine updated = new Medicine(
        current.code,
        required(details, "name", "A shelf line needs a name."),
        required(details, "category", "A shelf line needs a category."),
        fallback(Json.text(details, "form"), current.form),
        fallback(Json.text(details, "unit"), current.unit),
        Json.count(details, "reorderLevel"),
        expiry(details),
        now(),
        current.stock);

    String sql = "UPDATE medicines SET name = ?, category = ?, form = ?, unit = ?, "
        + "reorder_level = ?, expiry = ?, updated_at = ? WHERE code = ?";
    try (Connection connection = db.open();
         PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, updated.name);
      statement.setString(2, updated.category);
      statement.setString(3, updated.form);
      statement.setString(4, updated.unit);
      statement.setInt(5, updated.reorderLevel);
      bindExpiry(statement, 6, updated.expiry);
      statement.setTimestamp(7, Timestamp.from(instant(updated.updatedAt)));
      statement.setString(8, updated.code);
      if (statement.executeUpdate() == 0) {
        throw new Refused(404, "No shelf line has code " + named(code) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not update the shelf line: "
          + failed.getMessage(), failed);
    }

    reload();
    Medicine saved = byCode.get(updated.code.toUpperCase());
    if (saved == null) saved = updated;
    log("Updated " + saved.name + " (" + saved.code + ").");
    return saved;
  }

  // The recent moves, read from MySQL. A station code keeps only that
  // station's rows, so Workbench and the console show the same history.
  public synchronized Map<String, Object> movements(String barangayCode) {
    List<Object> entries = new ArrayList<Object>();
    boolean oneStation = barangayCode != null && !barangayCode.isEmpty();

    String sql = "SELECT medicine_code, medicine_name, delta, units_after, recorded_at, "
        + "barangay_code, barangay_name FROM stock_movements";
    if (oneStation) {
      sql = sql + " WHERE barangay_code = ?";
    }
    sql = sql + " ORDER BY id DESC LIMIT ?";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      int next = 1;
      if (oneStation) query.setString(next++, barangayCode);
      query.setInt(next, MOVEMENT_LIMIT);

      try (ResultSet rows = query.executeQuery()) {
        while (rows.next()) {
          Timestamp at = rows.getTimestamp("recorded_at");
          entries.add(new Movement(
              rows.getString("medicine_code"),
              rows.getString("medicine_name"),
              rows.getInt("delta"),
              rows.getInt("units_after"),
              at == null ? "" : at.toInstant().toString(),
              rows.getString("barangay_code"),
              rows.getString("barangay_name")).toJson());
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the stock history from MySQL: "
          + failed.getMessage(), failed);
    }

    return Json.map(
        "size", entries.size(),
        "limit", MOVEMENT_LIMIT,
        "entries", entries);
  }

  // Adds units (delta > 0) or takes units away (delta < 0) at one station.
  // The count and the history row are written in one transaction, so
  // Workbench never sees half a change.
  public synchronized StockChange stock(String code, int delta, String barangayCode) {
    if (delta == 0) {
      throw new Refused(400, "A stock change needs a number of units.");
    }

    Barangays.Barangay station = station(barangayCode, false);
    String wanted = code.trim().toUpperCase();
    String medicineName;
    int before;
    int after;

    try (Connection connection = db.open()) {
      connection.setAutoCommit(false);
      try {
        medicineName = medicineName(connection, wanted);

        before = 0;
        try (PreparedStatement query = connection.prepareStatement(
                 "SELECT units FROM station_stock WHERE medicine_code = ? "
                     + "AND barangay_code = ? FOR UPDATE")) {
          query.setString(1, wanted);
          query.setString(2, station.code);
          try (ResultSet rows = query.executeQuery()) {
            if (rows.next()) before = rows.getInt(1);
          }
        }

        after = before + delta;
        if (after < 0) after = 0;
        if (after == before) {
          throw new Refused(409, medicineName + " is already out of stock at "
              + station.name + ".");
        }

        try (PreparedStatement update = connection.prepareStatement(
                 "INSERT INTO station_stock (medicine_code, barangay_code, units) "
                     + "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE units = VALUES(units)")) {
          update.setString(1, wanted);
          update.setString(2, station.code);
          update.setInt(3, after);
          update.executeUpdate();
        }

        int moved = Math.abs(after - before);
        int change = delta > 0 ? moved : -moved;

        try (PreparedStatement insert = connection.prepareStatement(
                 "INSERT INTO stock_movements (medicine_code, medicine_name, barangay_code, "
                     + "barangay_name, delta, units_after, recorded_at) "
                     + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
          insert.setString(1, wanted);
          insert.setString(2, medicineName);
          insert.setString(3, station.code);
          insert.setString(4, station.name);
          insert.setInt(5, change);
          insert.setInt(6, after);
          insert.setTimestamp(7, Timestamp.from(Instant.now()));
          insert.executeUpdate();
        }

        try (PreparedStatement touch = connection.prepareStatement(
                 "UPDATE medicines SET updated_at = ? WHERE code = ?")) {
          touch.setTimestamp(1, Timestamp.from(Instant.now()));
          touch.setString(2, wanted);
          touch.executeUpdate();
        }

        connection.commit();
      } catch (SQLException failed) {
        connection.rollback();
        throw failed;
      } catch (Refused refused) {
        connection.rollback();
        throw refused;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not change the stock in MySQL: "
          + failed.getMessage(), failed);
    }

    int moved = Math.abs(after - before);
    undoStack.push(new Before(wanted, station.code, before));

    String message;
    if (delta > 0) {
      message = "Restocked " + moved + " unit" + (moved == 1 ? "" : "s")
          + " at " + station.name + ".";
    } else {
      message = "Dispensed " + moved + " unit" + (moved == 1 ? "" : "s")
          + " at " + station.name + ".";
    }

    if (delta > 0) {
      log("Restocked " + moved + " units of " + medicineName + " (" + wanted
          + ") at " + station.name + ".");
    } else {
      log("Dispensed " + moved + " units of " + medicineName + " (" + wanted
          + ") at " + station.name + ".");
    }

    reload();
    Medicine updated = byCode.get(wanted);
    if (updated == null) {
      throw new Refused(404, "No shelf line has code " + named(code) + ".");
    }
    return new StockChange(updated, message, station.name);
  }

  // Reads the medicine's name and locks its row, failing like indexOf does.
  private static String medicineName(Connection connection, String code) throws SQLException {
    try (PreparedStatement query = connection.prepareStatement(
             "SELECT name FROM medicines WHERE code = ? AND deleted_at IS NULL FOR UPDATE")) {
      query.setString(1, code);
      try (ResultSet rows = query.executeQuery()) {
        if (!rows.next()) {
          throw new Refused(404, "No shelf line has code " + named(code) + ".");
        }
        return rows.getString(1);
      }
    }
  }

  public synchronized String remove(String code) {
    reload();
    int index = indexOf(code);
    Medicine removed = shelves.get(index);

    // Soft delete: the row and its station counts stay, so the Archive tab can
    // put the medicine back with every shelf where it left off.
    try (Connection connection = db.open();
         PreparedStatement archive = connection.prepareStatement(
             "UPDATE medicines SET deleted_at = ? WHERE code = ? AND deleted_at IS NULL")) {
      archive.setTimestamp(1, Timestamp.from(Instant.now()));
      archive.setString(2, removed.code);
      if (archive.executeUpdate() == 0) {
        throw new Refused(404, "No shelf line has code " + named(code) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not move the shelf line to the archive: "
          + failed.getMessage(), failed);
    }

    reload();
    log("Archived " + removed.name + " (" + removed.code + ") from the shelves.");
    return removed.code + " (" + removed.name + ") is in the archive. Restore it from the Archive tab.";
  }

  // Puts an archived shelf line back, with the station counts it had.
  public synchronized String restore(String code) {
    reload();
    String wanted = code == null ? "" : code.trim();
    String name = "";

    try (Connection connection = db.open();
         PreparedStatement restore = connection.prepareStatement(
             "UPDATE medicines SET deleted_at = NULL, updated_at = ? "
                 + "WHERE code = ? AND deleted_at IS NOT NULL")) {
      restore.setTimestamp(1, Timestamp.from(Instant.now()));
      restore.setString(2, wanted);
      if (restore.executeUpdate() == 0) {
        throw new Refused(404, "No archived medicine has code " + named(wanted) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not restore the shelf line: "
          + failed.getMessage(), failed);
    }

    reload();
    Medicine back = byCode.get(wanted.toUpperCase());
    name = back == null ? wanted : back.name + " (" + back.code + ")";
    log("Restored " + name + " from the archive.");
    return name + " is back on the shelves.";
  }

  // Every shelf line waiting in the archive, newest deletion first.
  public synchronized List<Object> archivedMedicines() {
    return archivedMedicines("");
  }

  // The same list, narrowed to the lines that held stock at one station. A
  // station account reads only its own archive; an empty code keeps every line.
  public synchronized List<Object> archivedMedicines(String station) {
    List<Object> rows = new ArrayList<Object>();
    boolean ownStation = station != null && !station.isEmpty();
    String sql = "SELECT m.code, m.name, m.category, m.form, m.unit, m.reorder_level, "
        + "m.deleted_at, "
        + (ownStation
            ? "COALESCE(SUM(CASE WHEN s.barangay_code = ? THEN s.units ELSE 0 END), 0) AS units "
            : "COALESCE(SUM(s.units), 0) AS units ")
        + "FROM medicines m LEFT JOIN station_stock s ON s.medicine_code = m.code "
        + "WHERE m.deleted_at IS NOT NULL "
        + "GROUP BY m.code, m.name, m.category, m.form, m.unit, m.reorder_level, m.deleted_at "
        + (ownStation ? "HAVING units > 0 " : "")
        + "ORDER BY m.deleted_at DESC, m.code";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      if (ownStation) query.setString(1, station);
      try (ResultSet result = query.executeQuery()) {
      while (result.next()) {
        Timestamp deleted = result.getTimestamp("deleted_at");
        rows.add(Json.map(
            "code", result.getString("code"),
            "name", result.getString("name"),
            "category", result.getString("category"),
            "form", result.getString("form"),
            "unit", result.getString("unit"),
            "reorderLevel", result.getInt("reorder_level"),
            "stock", result.getInt("units"),
            "deletedAt", deleted == null ? "" : deleted.toInstant().toString()));
      }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived shelves: "
          + failed.getMessage(), failed);
    }
    return rows;
  }

  // True when an archived shelf line held stock at that station.
  public synchronized boolean archivedMedicineAt(String code, String station) {
    if (code == null || code.isEmpty() || station == null || station.isEmpty()) return false;
    String sql = "SELECT COUNT(*) AS hits FROM medicines m "
        + "JOIN station_stock s ON s.medicine_code = m.code "
        + "WHERE m.deleted_at IS NOT NULL AND m.code = ? AND s.barangay_code = ? AND s.units > 0";
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      query.setString(1, code);
      query.setString(2, station);
      try (ResultSet result = query.executeQuery()) {
        return result.next() && result.getInt("hits") > 0;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not check the archived shelf: "
          + failed.getMessage(), failed);
    }
  }

  // Finds the position of a medicine in the list, using its code.
  private int indexOf(String code) {
    for (int i = 0; i < shelves.size(); i++) {
      if (shelves.get(i).code.equalsIgnoreCase(code)) return i;
    }
    throw new Refused(404, "No shelf line has code " + named(code) + ".");
  }

  // A friendlier way to write an empty code in an error message.
  private static String named(String code) {
    String trimmed = code.trim();
    if (trimmed.isEmpty()) return "(none given)";
    return trimmed;
  }

  private String nextCode() {
    int highest = 0;
    // Archived rows keep their code until restored, so they count too: a new
    // shelf line must never reuse a code that is waiting in the archive.
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement("SELECT code FROM medicines");
         ResultSet rows = query.executeQuery()) {
      while (rows.next()) {
        String code = rows.getString(1);
        if (code == null || !code.startsWith("MED-")) continue;
        try {
          int number = Integer.parseInt(code.substring(4));
          if (number > highest) highest = number;
        } catch (NumberFormatException notANumber) {
          // Ignore codes that are not numbers after "MED-".
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not pick the next shelf code: "
          + failed.getMessage(), failed);
    }
    return String.format("MED-%04d", highest + 1);
  }

  private static String required(Map<String, Object> details, String key, String message) {
    String value = Json.text(details, key);
    if (value.isEmpty()) {
      throw new Refused(400, message);
    }
    return value;
  }

  private static String fallback(String value, String whenEmpty) {
    if (value.isEmpty()) return whenEmpty;
    return value;
  }

  private static String expiry(Map<String, Object> details) {
    String value = Json.text(details, "expiry");
    if (value.isEmpty()) return "";
    try {
      return LocalDate.parse(value).toString();
    } catch (DateTimeParseException error) {
      throw new Refused(400, "Expiry must be a date written as yyyy-mm-dd.");
    }
  }

  // Takes the last stock change back out of the undo stack, at its station.
  public synchronized StockChange undo() {
    if (undoStack.isEmpty()) {
      throw new Refused(404, "There is nothing left to undo.");
    }
    Before last = undoStack.pop();
    String name = stationName(last.barangay);

    try (Connection connection = db.open()) {
      connection.setAutoCommit(false);
      try {
        String medName = medicineName(connection, last.code);

        int currentUnits = 0;
        try (PreparedStatement query = connection.prepareStatement(
                 "SELECT units FROM station_stock WHERE medicine_code = ? "
                     + "AND barangay_code = ? FOR UPDATE")) {
          query.setString(1, last.code);
          query.setString(2, last.barangay);
          try (ResultSet rows = query.executeQuery()) {
            if (rows.next()) currentUnits = rows.getInt(1);
          }
        }

        try (PreparedStatement update = connection.prepareStatement(
                 "INSERT INTO station_stock (medicine_code, barangay_code, units) "
                     + "VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE units = VALUES(units)")) {
          update.setString(1, last.code);
          update.setString(2, last.barangay);
          update.setInt(3, last.units);
          update.executeUpdate();
        }

        int delta = last.units - currentUnits;
        if (delta != 0) {
          try (PreparedStatement insert = connection.prepareStatement(
                   "INSERT INTO stock_movements (medicine_code, medicine_name, barangay_code, "
                       + "barangay_name, delta, units_after, recorded_at) "
                       + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            insert.setString(1, last.code);
            insert.setString(2, medName);
            insert.setString(3, last.barangay);
            insert.setString(4, name);
            insert.setInt(5, delta);
            insert.setInt(6, last.units);
            insert.setTimestamp(7, Timestamp.from(Instant.now()));
            insert.executeUpdate();
          }
        }

        try (PreparedStatement touch = connection.prepareStatement(
                 "UPDATE medicines SET updated_at = ? WHERE code = ?")) {
          touch.setTimestamp(1, Timestamp.from(Instant.now()));
          touch.setString(2, last.code);
          touch.executeUpdate();
        }

        connection.commit();
      } catch (SQLException failed) {
        connection.rollback();
        throw failed;
      } catch (Refused refused) {
        connection.rollback();
        throw refused;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not undo the stock change: "
          + failed.getMessage(), failed);
    }

    reload();
    Medicine restored = byCode.get(last.code);
    if (restored == null) {
      throw new Refused(404, "No shelf line has code " + last.code + ".");
    }

    log("Undo: " + restored.name + " (" + last.code + ") is back at " + last.units
        + " units at " + name + ".");
    return new StockChange(restored, "Undone: " + restored.name + " is back at "
        + last.units + " units at " + name + ".", name);
  }

  // ------------------------------------------------------ the waiting list

  public synchronized Map<String, Object> waitlistView() {
    List<Object> line = new ArrayList<Object>();
    List<Patient> queue = waiting.toList();
    for (int i = 0; i < queue.size(); i++) {
      line.add(queue.get(i).toJson());
    }
    return Json.map(
        "capacity", WAITING_CAPACITY,
        "size", waiting.size(),
        "queue", line);
  }

  public synchronized Patient joinWaitlist(String name) {
    String clean = name.trim();
    if (clean.isEmpty()) {
      throw new Refused(400, "A patient needs a name to join the line.");
    }
    if (waiting.isFull()) {
      throw new Refused(409, "The waiting list is full tonight. Try again later.");
    }
    Patient patient = new Patient(ticket(), clean, now());
    waiting.enqueue(patient);
    log("Waiting list: " + patient.name + " took ticket " + patient.ticket + ".");
    return patient;
  }

  public synchronized Patient serveNext() {
    if (waiting.isEmpty()) {
      throw new Refused(404, "The waiting list is empty.");
    }
    Patient served = waiting.dequeue();
    log("Window called " + served.ticket + ": " + served.name + " was served.");
    return served;
  }

  // ------------------------------------------------------ the activity log

  public synchronized Map<String, Object> history() {
    return Json.map(
        "size", activity.count(),
        "limit", LOG_LIMIT,
        "entries", activity.toList());
  }

  // ------------------------------------------------------ data structure demos

  public synchronized Map<String, Object> bstView(String code) {
    reload();
    BinarySearchTree tree = new BinarySearchTree();
    for (int i = 0; i < shelves.size(); i++) {
      tree.insert(shelves.get(i));
    }

    List<Object> ordered = new ArrayList<Object>();
    List<Medicine> sorted = tree.inOrder();
    for (int i = 0; i < sorted.size(); i++) {
      ordered.add(sorted.get(i).toJson());
    }

    String wanted = code.trim().toUpperCase();
    if (wanted.isEmpty()) {
      return Json.map("count", ordered.size(), "inOrder", ordered);
    }

    Medicine found = tree.search(wanted);
    if (found == null) {
      throw new Refused(404, "No shelf line has code " + wanted + " (searched down the tree).");
    }
    return Json.map("count", ordered.size(), "inOrder", ordered, "search", found.toJson());
  }

  public synchronized Map<String, Object> rank(String by) {
    reload();
    List<Medicine> rows = new ArrayList<Medicine>(shelves);

    if (by.equals("name")) {
      for (int i = 1; i < rows.size(); i++) {
        Medicine held = rows.get(i);
        int j = i - 1;
        while (j >= 0 && comesAfterByName(rows.get(j), held)) {
          rows.set(j + 1, rows.get(j));
          j--;
        }
        rows.set(j + 1, held);
      }
    } else if (by.equals("stock")) {
      for (int i = 1; i < rows.size(); i++) {
        Medicine held = rows.get(i);
        int j = i - 1;
        while (j >= 0 && comesAfterByStock(rows.get(j), held)) {
          rows.set(j + 1, rows.get(j));
          j--;
        }
        rows.set(j + 1, held);
      }
    } else {
      throw new Refused(400, "Rank by \"stock\" or \"name\".");
    }

    List<Object> ranked = new ArrayList<Object>();
    for (int i = 0; i < rows.size(); i++) {
      Medicine medicine = rows.get(i);
      ranked.add(Json.map("code", medicine.code, "name", medicine.name,
          "category", medicine.category, "stock", medicine.totalStock()));
    }
    return Json.map("rankedBy", by, "count", ranked.size(), "ranking", ranked);
  }

  private static boolean comesAfterByName(Medicine a, Medicine b) {
    int compared = a.name.compareToIgnoreCase(b.name);
    if (compared != 0) return compared > 0;
    return a.code.compareTo(b.code) > 0;
  }

  private static boolean comesAfterByStock(Medicine a, Medicine b) {
    if (a.totalStock() != b.totalStock()) return a.totalStock() < b.totalStock();
    return a.code.compareTo(b.code) > 0;
  }

  public synchronized Map<String, Object> searchByName(String fragment) {
    reload();
    String needle = fragment.trim().toLowerCase();
    if (needle.isEmpty()) {
      throw new Refused(400, "Type part of a medicine name to search.");
    }

    List<Object> found = new ArrayList<Object>();
    for (int i = 0; i < shelves.size(); i++) {
      Medicine medicine = shelves.get(i);
      if (medicine.name.toLowerCase().contains(needle)
          || medicine.code.equalsIgnoreCase(needle)
          || medicine.category.toLowerCase().contains(needle)) {
        found.add(medicine.toJson());
      }
    }
    return Json.map("searchedFor", fragment.trim(), "count", found.size(), "rows", found);
  }

  public synchronized Map<String, Object> referralsView() {
    List<Object> rooms = new ArrayList<Object>();
    Map<String, List<String>> overview = referrals.overview();
    for (Map.Entry<String, List<String>> room : overview.entrySet()) {
      rooms.add(Json.map("room", room.getKey(), "sendsTo", room.getValue()));
    }
    return Json.map("rooms", rooms);
  }

  public synchronized Map<String, Object> referralRoute(String from, String to) {
    if (!referrals.hasRoom(from) || !referrals.hasRoom(to)) {
      throw new Refused(404, "Room " + from + " or " + to + " is not on the station map.");
    }
    List<String> route = referrals.route(from, to);
    if (route == null) {
      throw new Refused(404, "No referral line from " + from + " reaches " + to + ".");
    }

    List<Object> steps = new ArrayList<Object>();
    for (int i = 0; i < route.size(); i++) {
      steps.add((i + 1) + ". " + route.get(i));
    }
    return Json.map("from", from, "to", to,
        "hops", route.size() - 1, "route", steps);
  }

  // ------------------------------------------------------ the bulletin

  // A station page asks for its own code: that station's posts plus the
  // station-wide posts (no code), never another barangay's. An empty code is
  // the whole bulletin, which is what the console and the homepage read.
  public synchronized List<Announcement> announcements(boolean pinnedFirst, String barangayCode) {
    reload();
    List<Announcement> ordered = new ArrayList<Announcement>();
    for (int i = 0; i < bulletin.size(); i++) {
      Announcement item = bulletin.get(i);
      boolean stationWide = item.barangayCode == null || item.barangayCode.isEmpty();
      if (barangayCode == null || barangayCode.isEmpty() || stationWide
          || item.barangayCode.equalsIgnoreCase(barangayCode)) {
        ordered.add(item);
      }
    }
    sortByDate(ordered);
    if (pinnedFirst) {
      sortByPinned(ordered);
    }
    return ordered;
  }

  // Insertion sort: newest date first.
  private static void sortByDate(List<Announcement> items) {
    for (int i = 1; i < items.size(); i++) {
      Announcement held = items.get(i);
      int j = i - 1;
      while (j >= 0 && items.get(j).date.compareTo(held.date) < 0) {
        items.set(j + 1, items.get(j));
        j--;
      }
      items.set(j + 1, held);
    }
  }

  // Insertion sort: featured announcements float to the top.
  private static void sortByPinned(List<Announcement> items) {
    for (int i = 1; i < items.size(); i++) {
      Announcement held = items.get(i);
      int j = i - 1;
      while (j >= 0 && !items.get(j).pinned && held.pinned) {
        items.set(j + 1, items.get(j));
        j--;
      }
      items.set(j + 1, held);
    }
  }

  public synchronized Announcement updateAnnouncement(Map<String, Object> body) {
    reload();
    String id = required(body, "id", "An announcement needs an id.");
    Announcement current = bulletin.get(announcementIndex(id));

    String title = required(body, "title", "An announcement needs a title.");
    String date = Json.text(body, "date");
    checkDate(date);

    String place = current.barangayCode;
    if (body.containsKey("barangay")) {
      place = stationCode(body);
    }

    String newDate = current.date;
    if (!date.isEmpty()) newDate = date;

    Announcement updated = new Announcement(
        current.id,
        current.category,
        place,
        title,
        newDate,
        Json.text(body, "image"),
        Json.text(body, "excerpt"),
        Json.text(body, "body"),
        Json.text(body, "metricValue"),
        Json.text(body, "metricLabel"),
        Json.flag(body, "pinned", current.pinned),
        now());

    String sql = "UPDATE announcements SET barangay_code = ?, title = ?, published_on = ?, "
        + "image = ?, excerpt = ?, body = ?, metric_value = ?, metric_label = ?, pinned = ?, "
        + "updated_at = ? WHERE id = ?";
    try (Connection connection = db.open();
         PreparedStatement update = connection.prepareStatement(sql)) {
      if (updated.barangayCode == null || updated.barangayCode.isEmpty()) {
        update.setNull(1, Types.VARCHAR);
      } else {
        update.setString(1, updated.barangayCode);
      }
      update.setString(2, updated.title);
      update.setDate(3, announcementDate(updated.date));
      update.setString(4, updated.image);
      update.setString(5, updated.excerpt);
      update.setString(6, updated.body);
      update.setString(7, updated.metricValue);
      update.setString(8, updated.metricLabel);
      update.setBoolean(9, updated.pinned);
      update.setTimestamp(10, Timestamp.from(instant(updated.updatedAt)));
      update.setString(11, updated.id);
      if (update.executeUpdate() == 0) {
        throw new Refused(404, "No announcement has id " + named(id) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not update the announcement: "
          + failed.getMessage(), failed);
    }

    reload();
    log("Bulletin: rewrote \"" + title + "\" (" + current.id + ").");
    return bulletin.get(announcementIndex(updated.id));
  }

  public synchronized Announcement addAnnouncement(Map<String, Object> body) {
    reload();
    String title = required(body, "title", "An announcement needs a title.");
    String date = Json.text(body, "date");
    checkDate(date);

    String image = Json.text(body, "image");
    if (image.isEmpty()) image = "card-1.jpg";

    String newDate = LocalDate.now().toString();
    if (!date.isEmpty()) newDate = date;

    Announcement created = new Announcement(
        nextAnnouncementId(),
        "Health",
        stationCode(body),
        title,
        newDate,
        image,
        Json.text(body, "excerpt"),
        Json.text(body, "body"),
        Json.text(body, "metricValue"),
        Json.text(body, "metricLabel"),
        Json.flag(body, "pinned", false),
        now());

    try (Connection connection = db.open()) {
      insertAnnouncement(connection, created);
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not publish the announcement: "
          + failed.getMessage(), failed);
    }

    reload();
    log("Bulletin: published \"" + title + "\" (" + created.id + ").");
    return bulletin.get(announcementIndex(created.id));
  }

  // The console sends a barangay code, name or slug. Empty means the post is
  // station-wide, which is how every pre-existing announcement is treated.
  private static String stationCode(Map<String, Object> body) {
    String value = Json.text(body, "barangay");
    if (value.isEmpty()) return null;
    Barangays.Barangay found = Barangays.lookup(value);
    if (found == null) {
      throw new Refused(400, "Choose one of the 25 barangay stations, or All barangays.");
    }
    return found.code;
  }

  private static void checkDate(String date) {
    if (date.isEmpty()) return;
    try {
      LocalDate.parse(date);
    } catch (DateTimeParseException error) {
      throw new Refused(400, "The date must be written as yyyy-mm-dd.");
    }
  }

  private String nextAnnouncementId() {
    int highest = 0;
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement("SELECT id FROM announcements");
         ResultSet rows = query.executeQuery()) {
      while (rows.next()) {
        String id = rows.getString(1);
        if (id == null) continue;
        String digits = id.replaceAll("\\D+", "");
        if (!digits.isEmpty()) {
          int number = Integer.parseInt(digits);
          if (number > highest) highest = number;
        }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not pick the next announcement id: "
          + failed.getMessage(), failed);
    }
    return String.format("ANN-%04d", highest + 1);
  }

  public synchronized Announcement pin(String id) {
    reload();
    Announcement current = bulletin.get(announcementIndex(id));

    try (Connection connection = db.open();
         PreparedStatement update = connection.prepareStatement(
             "UPDATE announcements SET pinned = ?, updated_at = ? WHERE id = ?")) {
      update.setBoolean(1, !current.pinned);
      update.setTimestamp(2, Timestamp.from(Instant.now()));
      update.setString(3, current.id);
      if (update.executeUpdate() == 0) {
        throw new Refused(404, "No announcement has id " + named(id) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not feature the announcement: "
          + failed.getMessage(), failed);
    }

    reload();
    Announcement updated = bulletin.get(announcementIndex(current.id));
    if (updated.pinned) {
      log("Bulletin: featured \"" + current.title + "\".");
    } else {
      log("Bulletin: unfeatured \"" + current.title + "\".");
    }
    return updated;
  }

  public synchronized String removeAnnouncement(String id) {
    reload();
    Announcement removed = bulletin.get(announcementIndex(id));

    // Soft delete: the post keeps its text and station, so the Archive tab can
    // put it back on the bulletin.
    try (Connection connection = db.open();
         PreparedStatement archive = connection.prepareStatement(
             "UPDATE announcements SET deleted_at = ? WHERE id = ? AND deleted_at IS NULL")) {
      archive.setTimestamp(1, Timestamp.from(Instant.now()));
      archive.setString(2, removed.id);
      if (archive.executeUpdate() == 0) {
        throw new Refused(404, "No announcement has id " + named(id) + ".");
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not move the announcement to the archive: "
          + failed.getMessage(), failed);
    }

    reload();
    log("Bulletin: archived \"" + removed.title + "\" (" + removed.id + ").");
    return "\u201C" + removed.title + "\u201D is in the archive. Restore it from the Archive tab.";
  }

  // Puts an archived bulletin post back, on the station it came from.
  public synchronized String restoreAnnouncement(String id) {
    reload();
    String wanted = id == null ? "" : id.trim();
    String title = "";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(
             "SELECT title FROM announcements WHERE id = ? AND deleted_at IS NOT NULL")) {
      query.setString(1, wanted);
      try (ResultSet rows = query.executeQuery()) {
        if (rows.next()) title = rows.getString(1);
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived announcement: "
          + failed.getMessage(), failed);
    }

    if (title.isEmpty()) {
      throw new Refused(404, "No archived announcement has id " + named(wanted) + ".");
    }

    try (Connection connection = db.open();
         PreparedStatement restore = connection.prepareStatement(
             "UPDATE announcements SET deleted_at = NULL, updated_at = ? "
                 + "WHERE id = ? AND deleted_at IS NOT NULL")) {
      restore.setTimestamp(1, Timestamp.from(Instant.now()));
      restore.setString(2, wanted);
      restore.executeUpdate();
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not restore the announcement: "
          + failed.getMessage(), failed);
    }

    reload();
    log("Bulletin: restored \"" + title + "\" (" + wanted + ").");
    return "\u201C" + title + "\u201D is back on the bulletin.";
  }

  // Every bulletin post waiting in the archive, newest deletion first.
  public synchronized List<Object> archivedAnnouncements() {
    return archivedAnnouncements("");
  }

  // The same list, narrowed to one station's own posts. An empty code keeps
  // every post, including the station-wide ones.
  public synchronized List<Object> archivedAnnouncements(String station) {
    List<Object> rows = new ArrayList<Object>();
    boolean ownStation = station != null && !station.isEmpty();
    String sql = "SELECT a.id, a.category, a.title, a.published_on, a.pinned, "
        + "a.barangay_code, b.name AS barangay_name, a.deleted_at "
        + "FROM announcements a LEFT JOIN barangays b ON b.code = a.barangay_code "
        + "WHERE a.deleted_at IS NOT NULL "
        + (ownStation ? "AND a.barangay_code = ? " : "")
        + "ORDER BY a.deleted_at DESC, a.id";

    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      if (ownStation) query.setString(1, station);
      try (ResultSet result = query.executeQuery()) {
      while (result.next()) {
        Date published = result.getDate("published_on");
        Timestamp deleted = result.getTimestamp("deleted_at");
        String barangay = result.getString("barangay_name");
        rows.add(Json.map(
            "id", result.getString("id"),
            "category", result.getString("category"),
            "title", result.getString("title"),
            "date", published == null ? "" : published.toLocalDate().toString(),
            "pinned", result.getBoolean("pinned"),
            "barangayCode", result.getString("barangay_code") == null
                ? "" : result.getString("barangay_code"),
            "barangay", barangay == null ? "" : barangay,
            "deletedAt", deleted == null ? "" : deleted.toInstant().toString()));
      }
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived announcements: "
          + failed.getMessage(), failed);
    }
    return rows;
  }

  // The station an active announcement belongs to ("" for station-wide, null if missing).
  public synchronized String announcementStation(String id) {
    if (id == null || id.trim().isEmpty()) return null;
    reload();
    for (int i = 0; i < bulletin.size(); i++) {
      Announcement item = bulletin.get(i);
      if (item.id.equalsIgnoreCase(id.trim())) {
        return item.barangayCode == null ? "" : item.barangayCode;
      }
    }
    return null;
  }

  // The station an archived post belonged to: "" for a station-wide notice,
  // the barangay code for one station, and null when no archived post has it.
  public synchronized String archivedAnnouncementStation(String id) {
    if (id == null || id.isEmpty()) return null;
    String sql = "SELECT barangay_code FROM announcements "
        + "WHERE deleted_at IS NOT NULL AND id = ?";
    try (Connection connection = db.open();
         PreparedStatement query = connection.prepareStatement(sql)) {
      query.setString(1, id);
      try (ResultSet result = query.executeQuery()) {
        if (!result.next()) return null;
        String code = result.getString("barangay_code");
        return code == null ? "" : code;
      }
    } catch (SQLException failed) {
      throw new IllegalStateException("Could not read the archived post: "
          + failed.getMessage(), failed);
    }
  }

  private int announcementIndex(String id) {
    for (int i = 0; i < bulletin.size(); i++) {
      if (bulletin.get(i).id.equalsIgnoreCase(id)) return i;
    }
    throw new Refused(404, "No announcement has id " + named(id) + ".");
  }

  // ------------------------------------------------------ small answers

  public synchronized Map<String, Object> health() {
    reload();
    return Json.map(
        "service", "center-go-backend",
        "shelves", shelves.size(),
        "announcements", bulletin.size(),
        "waiting", waiting.size(),
        "canUndo", !undoStack.isEmpty(),
        "started", started);
  }

  public synchronized Map<String, Object> summary() {
    reload();
    return Json.map("shelves", shelves.size(), "announcements", bulletin.size());
  }

  // A short report for the DSA page: which structure holds what.
  public synchronized Map<String, Object> dsaSummary() {
    reload();
    int shortageCount = 0;
    for (int i = 0; i < shelves.size(); i++) {
      if (shelves.get(i).shortage() >= 0) shortageCount++;
    }

    int edges = 0;
    Map<String, List<String>> rooms = referrals.overview();
    for (Map.Entry<String, List<String>> room : rooms.entrySet()) {
      edges = edges + room.getValue().size();
    }

    return Json.map(
        "arrayList", Json.map(
            "what", "Shelf lines and bulletin entries, in order.",
            "howMany", shelves.size() + bulletin.size()),
        "linkedList", Json.map(
            "what", "The activity log, newest entry first.",
            "howMany", activity.count()),
        "stack", Json.map(
            "what", "Undo boxes for the last stock changes, last in first out.",
            "howMany", undoStack.size()),
        "queue", Json.map(
            "what", "The waiting list at the dispensing window.",
            "howMany", waiting.size()),
        "tree", Json.map(
            "what", "Categories rolled up into forms, in name order.",
            "categories", categories.size()),
        "bst", Json.map(
            "what", "The catalog: codes reachable down one path from the root.",
            "howMany", shelves.size()),
        "heap", Json.map(
            "what", "The restock priority, worst shortage first.",
            "howMany", shortageCount),
        "graph", Json.map(
            "what", "The rooms of the station and the referral lines between them.",
            "rooms", rooms.size(),
            "lines", edges),
        "set", Json.map(
            "what", "Every category on file, for membership checks.",
            "howMany", categories.size()),
        "map", Json.map(
            "what", "Code to medicine, one lookup hop at the counter.",
            "howMany", byCode.size()),
        "searching", "Linear scan by name, map hop by code, tree walk by code.",
        "sorting", "Hand-written insertion sort for the ranked lists and the tree roll-up.",
        "recursion", "The link-list count, the tree builds, the in-order walk.");
  }
}
