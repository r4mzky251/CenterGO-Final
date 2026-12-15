package centergo;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Center GO — Automated Unit, DSA, Benchmark & Live API Integration Test Suite.
 *
 * Usage:
 *   Unit tests only:        java -cp "out;test-out" centergo.CenterGoTestSuite
 *   Unit + Live API tests:  java -cp "out;test-out" centergo.CenterGoTestSuite http://127.0.0.1:8089
 */
public final class CenterGoTestSuite {

  private static int passed = 0;
  private static int failed = 0;
  private static final List<String> REPORT = new ArrayList<String>();

  private static void record(String id, String name, boolean ok, String actual) {
    if (ok) {
      passed++;
      String line = String.format("[PASS] %-6s | %-44s | %s", id, name, actual);
      System.out.println(line);
      REPORT.add(line);
    } else {
      failed++;
      String line = String.format("[FAIL] %-6s | %-44s | %s", id, name, actual);
      System.out.println(line);
      REPORT.add(line);
    }
  }

  private static Store.Medicine makeMed(String code, String name, String cat, String form,
                                        int reorder, Map<String, Integer> stockMap) {
    Map<String, Integer> full = new HashMap<String, Integer>();
    for (Barangays.Barangay b : Barangays.all()) {
      full.put(b.code, stockMap.getOrDefault(b.code, 0));
    }
    return new Store.Medicine(code, name, cat, form, "tablet", reorder, "2027-12-31",
        "2026-12-10T00:00:00Z", full);
  }

  // =========================================================================
  // PART 1: UNIT TESTS FOR DATA STRUCTURES & ALGORITHMS
  // =========================================================================

  private static void runUnitTests() {
    System.out.println("=== PART 1: JAVA DATA STRUCTURES & ALGORITHMS UNIT TESTS ===");

    // TC-01: BinarySearchTree insert, search, missing key, and recursive inOrder
    try {
      BinarySearchTree bst = new BinarySearchTree();
      Map<String, Integer> s = new HashMap<String, Integer>();
      bst.insert(makeMed("MED-0005", "Metformin 500 mg", "Antidiabetic", "Tablet", 100, s));
      bst.insert(makeMed("MED-0002", "Amoxicillin 500 mg", "Antibiotic", "Capsule", 100, s));
      bst.insert(makeMed("MED-0008", "Losartan 50 mg", "Antihypertensive", "Tablet", 100, s));
      bst.insert(makeMed("MED-0001", "Paracetamol 500 mg", "Analgesic", "Tablet", 100, s));
      bst.insert(makeMed("MED-0003", "Cetirizine 10 mg", "Antihistamine", "Tablet", 100, s));

      Store.Medicine found = bst.search("MED-0008");
      Store.Medicine missing = bst.search("MED-9999");
      List<Store.Medicine> ordered = bst.inOrder();
      List<String> codes = new ArrayList<String>();
      for (Store.Medicine m : ordered) codes.add(m.code);

      boolean ok = found != null && "Losartan 50 mg".equals(found.name)
          && missing == null
          && codes.equals(Arrays.asList("MED-0001", "MED-0002", "MED-0003", "MED-0005", "MED-0008"));
      record("TC-01", "BST Insert, Search & Recursive In-Order", ok,
          "Found=" + (found == null ? "null" : found.code) + ", Missing=null, InOrder=" + codes);
    } catch (Exception e) {
      record("TC-01", "BST Insert, Search & Recursive In-Order", false, e.toString());
    }

    // TC-02: SimpleStack LIFO semantics & rolling cap at capacity=20
    try {
      SimpleStack<String> stack = new SimpleStack<String>(20);
      for (int i = 1; i <= 25; i++) {
        stack.push("SNAP-" + i);
      }
      int capSize = stack.size();
      String firstPop = stack.pop(); // Should be SNAP-25
      String lastPop = "";
      while (!stack.isEmpty()) {
        lastPop = stack.pop();
      }
      String emptyPop = stack.pop();
      boolean ok = capSize == 20 && "SNAP-25".equals(firstPop)
          && "SNAP-6".equals(lastPop) && emptyPop == null;
      record("TC-02", "SimpleStack LIFO & Rolling Cap (C=20)", ok,
          "Size=" + capSize + ", TopPop=" + firstPop + ", BottomPop=" + lastPop + ", EmptyPop=null");
    } catch (Exception e) {
      record("TC-02", "SimpleStack LIFO & Rolling Cap (C=20)", false, e.toString());
    }

    // TC-03: SimpleLinkedList addFirst, removeLast, recursive count(), cap=30
    try {
      SimpleLinkedList<String> list = new SimpleLinkedList<String>();
      for (int i = 1; i <= 35; i++) {
        list.addFirst("EVENT-" + i);
        while (list.count() > 30) {
          list.removeLast();
        }
      }
      int recursiveCount = list.count();
      List<String> items = list.toList();
      boolean ok = recursiveCount == 30 && "EVENT-35".equals(items.get(0))
          && "EVENT-6".equals(items.get(29));
      record("TC-03", "SimpleLinkedList Prepend & Recursive Count", ok,
          "RecursiveCount=" + recursiveCount + ", Head=" + items.get(0) + ", Tail=" + items.get(29));
    } catch (Exception e) {
      record("TC-03", "SimpleLinkedList Prepend & Recursive Count", false, e.toString());
    }

    // TC-04: Binary Max-Heap single-station restockOrder
    try {
      List<Store.Medicine> shelves = new ArrayList<Store.Medicine>();
      shelves.add(makeMed("MED-0001", "Well Stocked", "Analgesic", "Tablet", 100, Map.of("BRG-01", 250)));
      shelves.add(makeMed("MED-0002", "Mild Shortage", "Antibiotic", "Capsule", 100, Map.of("BRG-01", 80))); // shortage 20
      shelves.add(makeMed("MED-0003", "Severe Shortage", "Antihypertensive", "Tablet", 200, Map.of("BRG-01", 0))); // shortage 200
      shelves.add(makeMed("MED-0004", "Tie Shortage B", "Vitamins", "Tablet", 100, Map.of("BRG-01", 50))); // shortage 50
      shelves.add(makeMed("MED-0000", "Tie Shortage A", "Vitamins", "Tablet", 100, Map.of("BRG-01", 50))); // shortage 50, lower code

      List<Store.Medicine> ranked = Store.restockOrder(shelves, "BRG-01");
      List<String> order = new ArrayList<String>();
      for (Store.Medicine m : ranked) order.add(m.code);
      boolean ok = order.equals(Arrays.asList("MED-0003", "MED-0000", "MED-0004", "MED-0002"));
      record("TC-04", "Max-Heap Single-Station Restock Priority", ok,
          "RankedOrder=" + order + " (excluded MED-0001 with 250 > 100)");
    } catch (Exception e) {
      record("TC-04", "Max-Heap Single-Station Restock Priority", false, e.toString());
    }

    // TC-05: Binary Max-Heap network-wide (25-barangay) priority ranking
    try {
      Map<String, Integer> allGood = new HashMap<String, Integer>();
      Map<String, Integer> someOut = new HashMap<String, Integer>();
      Map<String, Integer> allOut = new HashMap<String, Integer>();
      for (Barangays.Barangay b : Barangays.all()) {
        allGood.put(b.code, 200);
        someOut.put(b.code, b.mainStation ? 200 : 0); // 17 out
        allOut.put(b.code, 0); // 25 out
      }
      List<Store.Medicine> shelves = new ArrayList<Store.Medicine>();
      shelves.add(makeMed("MED-0010", "All Good", "Analgesic", "Tablet", 100, allGood));
      shelves.add(makeMed("MED-0011", "17 Stations Out", "Antibiotic", "Capsule", 100, someOut));
      shelves.add(makeMed("MED-0012", "All 25 Out", "Rehydration", "Sachet", 100, allOut));

      List<Store.Medicine> ranked = Store.restockOrder(shelves, "");
      List<String> order = new ArrayList<String>();
      for (Store.Medicine m : ranked) order.add(m.code);
      boolean ok = order.equals(Arrays.asList("MED-0012", "MED-0011"));
      record("TC-05", "Max-Heap Network-Wide (25-Stn) Priority", ok,
          "NetworkRanked=" + order + " (25-out ranked above 17-out; 0-out excluded)");
    } catch (Exception e) {
      record("TC-05", "Max-Heap Network-Wide (25-Stn) Priority", false, e.toString());
    }

    // TC-06: Category Hierarchy Tree roll-up (Category -> Form -> Units)
    try {
      List<Store.Medicine> shelves = new ArrayList<Store.Medicine>();
      shelves.add(makeMed("MED-0001", "Vitamin C", "Vitamins", "Syrup", 50, Map.of("BRG-04", 30)));
      shelves.add(makeMed("MED-0002", "Paracetamol", "Analgesic", "Tablet", 50, Map.of("BRG-04", 120)));
      shelves.add(makeMed("MED-0003", "Ibuprofen", "Analgesic", "Tablet", 50, Map.of("BRG-04", 80)));
      shelves.add(makeMed("MED-0004", "Paracetamol Syrup", "Analgesic", "Syrup", 50, Map.of("BRG-04", 40)));

      List<Object> tree = Store.categoryTree(shelves, "BRG-04");
      @SuppressWarnings("unchecked")
      Map<String, Object> firstCat = (Map<String, Object>) tree.get(0);
      @SuppressWarnings("unchecked")
      Map<String, Object> secondCat = (Map<String, Object>) tree.get(1);
      @SuppressWarnings("unchecked")
      List<Object> forms = (List<Object>) firstCat.get("children");
      @SuppressWarnings("unchecked")
      Map<String, Object> form0 = (Map<String, Object>) forms.get(0);
      @SuppressWarnings("unchecked")
      Map<String, Object> form1 = (Map<String, Object>) forms.get(1);

      boolean ok = "Analgesic".equals(firstCat.get("name"))
          && "Vitamins".equals(secondCat.get("name"))
          && "Syrup".equals(form0.get("name")) && Integer.valueOf(40).equals(form0.get("units"))
          && "Tablet".equals(form1.get("name")) && Integer.valueOf(200).equals(form1.get("units"));
      record("TC-06", "Category Tree Roll-Up & Alphabetical Sort", ok,
          "Categories=[Analgesic(Syrup:40, Tablet:200), Vitamins(Syrup:30)]");
    } catch (Exception e) {
      record("TC-06", "Category Tree Roll-Up & Alphabetical Sort", false, e.toString());
    }

    // TC-07: Hand-Written Insertion Sort (sortByString)
    try {
      List<String> items = new ArrayList<String>(
          Arrays.asList("Vitamins", "Analgesic", "Rehydration", "Antibiotic", "Antihypertensive"));
      Store.sortByString(items);
      List<String> expected = Arrays.asList(
          "Analgesic", "Antibiotic", "Antihypertensive", "Rehydration", "Vitamins");
      record("TC-07", "Insertion Sort Alphabetical Ordering", items.equals(expected),
          "Sorted=" + items);
    } catch (Exception e) {
      record("TC-07", "Insertion Sort Alphabetical Ordering", false, e.toString());
    }

    // TC-08: Barangays Directory (25 Daet Barangays: 8 Poblacion + 17 Rural/Urban)
    try {
      List<Barangays.Barangay> all = Barangays.all();
      int mainCount = 0;
      for (Barangays.Barangay b : all) if (b.mainStation) mainCount++;
      Barangays.Barangay byName = Barangays.lookup("Alawihao");
      Barangays.Barangay byCode = Barangays.lookup("BRG-04");
      Barangays.Barangay bySlug = Barangays.lookup("san-isidro");
      boolean ok = all.size() == 25 && mainCount == 8
          && byName != null && "BRG-01".equals(byName.code)
          && byCode != null && "Barangay I".equals(byCode.name)
          && bySlug != null && "BRG-25".equals(bySlug.code);
      record("TC-08", "25 Daet Barangays Lookup (Name/Code/Slug)", ok,
          "Total=" + all.size() + ", MainStations=" + mainCount + ", Resolved BRG-01/BRG-04/BRG-25");
    } catch (Exception e) {
      record("TC-08", "25 Daet Barangays Lookup (Name/Code/Slug)", false, e.toString());
    }

    // TC-09: Hand-Written JSON Serializer & Parser Round-Trip
    try {
      Map<String, Object> sample = Json.map(
          "code", "MED-0001",
          "stock", 150,
          "pinned", true,
          "note", "Hon. Robert Espa\u00f1a Palencia \u2014 \"Alawihao\"",
          "tags", Arrays.asList("Analgesic", "Tablet"));
      String raw = Json.write(sample);
      @SuppressWarnings("unchecked")
      Map<String, Object> parsed = (Map<String, Object>) Json.parse(raw);
      boolean ok = "MED-0001".equals(parsed.get("code"))
          && ((Number) parsed.get("stock")).intValue() == 150
          && Boolean.TRUE.equals(parsed.get("pinned"))
          && sample.get("note").equals(parsed.get("note"));
      record("TC-09", "Custom JSON Parser/Writer Round-Trip", ok,
          "Serialized " + raw.length() + " chars; round-trip equality verified");
    } catch (Exception e) {
      record("TC-09", "Custom JSON Parser/Writer Round-Trip", false, e.toString());
    }

    // TC-10: Empirical DSA Complexity Benchmark (n=1,000 medicines)
    try {
      int n = 1000;
      List<Store.Medicine> bench = new ArrayList<Store.Medicine>(n);
      Map<String, Store.Medicine> map = new HashMap<String, Store.Medicine>();
      BinarySearchTree bstBalancedOrder = new BinarySearchTree();
      for (int i = 0; i < n; i++) {
        String code = String.format("MED-%04d", i + 1);
        Store.Medicine m = makeMed(code, "Medicine " + i, "Cat-" + (i % 8), "Tablet", 100,
            Map.of("BRG-01", i % 150));
        bench.add(m);
        map.put(code, m);
      }
      // Insert into BST in balanced midpoint order for average-case O(log n)
      insertBalanced(bstBalancedOrder, bench, 0, n - 1);

      long t0 = System.nanoTime();
      for (int i = 0; i < 1000; i++) map.get("MED-0750");
      double hashUs = (System.nanoTime() - t0) / 1000.0 / 1000.0;

      t0 = System.nanoTime();
      for (int i = 0; i < 1000; i++) bstBalancedOrder.search("MED-0750");
      double bstUs = (System.nanoTime() - t0) / 1000.0 / 1000.0;

      t0 = System.nanoTime();
      List<Store.Medicine> heapRes = Store.restockOrder(bench, "BRG-01");
      double heapMs = (System.nanoTime() - t0) / 1_000_000.0;

      List<String> strList = new ArrayList<String>(n);
      for (int i = 0; i < n; i++) strList.add(String.format("Item-%04d", (i * 37) % n));
      t0 = System.nanoTime();
      Store.sortByString(strList);
      double sortMs = (System.nanoTime() - t0) / 1_000_000.0;

      String metrics = String.format(
          "n=1000 | HashMap=%.3fus | BST=%.3fus | MaxHeap(k=%d)=%.2fms | InsertionSort=%.2fms",
          hashUs, bstUs, heapRes.size(), heapMs, sortMs);
      record("TC-10", "DSA Performance Benchmark (n=1,000)", heapRes.size() > 0, metrics);
    } catch (Exception e) {
      record("TC-10", "DSA Performance Benchmark (n=1,000)", false, e.toString());
    }
  }

  private static void insertBalanced(BinarySearchTree bst, List<Store.Medicine> list, int lo, int hi) {
    if (lo > hi) return;
    int mid = (lo + hi) / 2;
    bst.insert(list.get(mid));
    insertBalanced(bst, list, lo, mid - 1);
    insertBalanced(bst, list, mid + 1, hi);
  }

  // =========================================================================
  // PART 2: LIVE HTTP API & LOCAL MYSQL INTEGRATION TESTS
  // =========================================================================

  private static HttpResponse<String> get(HttpClient client, String url, String token) throws Exception {
    HttpRequest.Builder b = HttpRequest.newBuilder().uri(URI.create(url))
        .timeout(Duration.ofSeconds(10)).GET();
    if (token != null) b.header("Authorization", "Bearer " + token);
    return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
  }

  private static HttpResponse<String> post(HttpClient client, String url, String json, String token)
      throws Exception {
    HttpRequest.Builder b = HttpRequest.newBuilder().uri(URI.create(url))
        .timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(json));
    if (token != null) b.header("Authorization", "Bearer " + token);
    return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(String json) {
    return (Map<String, Object>) Json.parse(json);
  }

  private static void runIntegrationTests(String base) throws Exception {
    System.out.println("\n=== PART 2: LIVE HTTP API & LOCAL MYSQL 8.4 INTEGRATION TESTS ===");
    HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    // TC-11: /api/health
    {
      HttpResponse<String> r = get(client, base + "/api/health", null);
      Map<String, Object> m = asMap(r.body());
      @SuppressWarnings("unchecked")
      Map<String, Object> db = (Map<String, Object>) m.get("database");
      boolean ok = r.statusCode() == 200 && Boolean.TRUE.equals(m.get("ok"))
          && Boolean.TRUE.equals(db.get("connected"));
      record("TC-11", "GET /api/health & MySQL Connectivity", ok,
          "HTTP " + r.statusCode() + ", connected=" + db.get("connected")
              + ", latency=" + db.get("latencyMs") + "ms, target=" + db.get("target"));
    }

    // TC-12: Static Web Pages & Bilingual i18n Scripts
    {
      HttpResponse<String> r1 = get(client, base + "/", null);
      HttpResponse<String> r2 = get(client, base + "/medicines/", null);
      HttpResponse<String> r3 = get(client, base + "/barangay/?b=alawihao", null);
      HttpResponse<String> r4 = get(client, base + "/admin/", null);
      HttpResponse<String> r5 = get(client, base + "/js/filipino.js", null);
      HttpResponse<String> r6 = get(client, base + "/admin/admin-i18n.js", null);
      boolean ok = r1.statusCode() == 200 && r2.statusCode() == 200 && r3.statusCode() == 200
          && r4.statusCode() == 200 && r5.statusCode() == 200 && r6.statusCode() == 200
          && r1.body().contains("language.js") && r4.body().contains("admin-i18n.js");
      record("TC-12", "4 Web UI Routes & EN/FIL i18n Assets", ok,
          "HTTP 200 on /, /medicines/, /barangay/, /admin/, filipino.js, admin-i18n.js");
    }

    // TC-13: GET /api/barangays returns 25 Daet barangays
    {
      HttpResponse<String> r = get(client, base + "/api/barangays", null);
      Map<String, Object> m = asMap(r.body());
      int size = ((Number) m.get("size")).intValue();
      record("TC-13", "GET /api/barangays (25 Daet Stations)", r.statusCode() == 200 && size == 25,
          "HTTP " + r.statusCode() + ", barangaysCount=" + size);
    }

    // TC-14: Search by name, code, category (Linear Search)
    {
      HttpResponse<String> rName = get(client, base + "/api/search?name=para", null);
      HttpResponse<String> rCode = get(client, base + "/api/search?name=MED-0002", null);
      HttpResponse<String> rCat = get(client, base + "/api/search?name=Analgesic", null);
      int c1 = ((Number) asMap(rName.body()).get("count")).intValue();
      int c2 = ((Number) asMap(rCode.body()).get("count")).intValue();
      int c3 = ((Number) asMap(rCat.body()).get("count")).intValue();
      boolean ok = rName.statusCode() == 200 && c1 >= 1 && c2 >= 1 && c3 >= 1;
      record("TC-14", "Linear Search by Name, Code & Category", ok,
          "Matches: name('para')=" + c1 + ", code('MED-0002')=" + c2 + ", cat('Analgesic')=" + c3);
    }

    // TC-15: Empty search input refused cleanly
    {
      HttpResponse<String> r = get(client, base + "/api/search?name=", null);
      Map<String, Object> m = asMap(r.body());
      boolean ok = r.statusCode() == 400 && m.get("error") != null;
      record("TC-15", "Empty Search Input Guard (Negative)", ok,
          "HTTP " + r.statusCode() + ", error=\"" + m.get("error") + "\"");
    }

    // TC-16: GET /api/bst?code=MED-0002
    {
      HttpResponse<String> r = get(client, base + "/api/bst?code=MED-0002", null);
      Map<String, Object> m = asMap(r.body());
      @SuppressWarnings("unchecked")
      List<Object> ordered = (List<Object>) m.get("inOrder");
      @SuppressWarnings("unchecked")
      Map<String, Object> search = (Map<String, Object>) m.get("search");
      boolean ok = r.statusCode() == 200 && ordered != null && ordered.size() >= 1
          && search != null && "MED-0002".equals(search.get("code"));
      record("TC-16", "GET /api/bst In-Order & Key Lookup", ok,
          "HTTP 200, inOrderCount=" + (ordered == null ? 0 : ordered.size())
              + ", found=" + (search == null ? "null" : search.get("code")));
    }

    // TC-17: GET /api/rank?by=name and ?by=stock (Insertion Sort)
    {
      HttpResponse<String> r1 = get(client, base + "/api/rank?by=name", null);
      HttpResponse<String> r2 = get(client, base + "/api/rank?by=stock", null);
      Map<String, Object> m1 = asMap(r1.body());
      Map<String, Object> m2 = asMap(r2.body());
      boolean ok = r1.statusCode() == 200 && r2.statusCode() == 200
          && "name".equals(m1.get("rankedBy")) && "stock".equals(m2.get("rankedBy"));
      record("TC-17", "GET /api/rank Insertion Sort (Name/Stock)", ok,
          "HTTP 200, count=" + m1.get("count") + " ranked by name & stock");
    }

    // TC-18: GET /api/announcements?sort=pinned (Stable Insertion Sort)
    {
      HttpResponse<String> r = get(client, base + "/api/announcements?sort=pinned", null);
      @SuppressWarnings("unchecked")
      List<Map<String, Object>> list = (List<Map<String, Object>>) Json.parse(r.body());
      boolean seenUnpinned = false;
      boolean pinnedOrderOk = true;
      boolean dateOrderOk = true;
      String prevPinnedDate = "9999-99-99";
      String prevRegularDate = "9999-99-99";
      for (Map<String, Object> post : list) {
        boolean pinned = Boolean.TRUE.equals(post.get("pinned"));
        String d = String.valueOf(post.get("date"));
        if (pinned) {
          if (seenUnpinned) pinnedOrderOk = false;
          if (d.compareTo(prevPinnedDate) > 0) dateOrderOk = false;
          prevPinnedDate = d;
        } else {
          seenUnpinned = true;
          if (d.compareTo(prevRegularDate) > 0) dateOrderOk = false;
          prevRegularDate = d;
        }
      }
      record("TC-18", "Pinned Announcements Stable Sort",
          r.statusCode() == 200 && list.size() > 0 && pinnedOrderOk && dateOrderOk,
          "HTTP 200, posts=" + list.size() + ", pinnedFirst=" + pinnedOrderOk + ", newestFirst=" + dateOrderOk);
    }

    // TC-19: Unauthenticated POST rejected with HTTP 401
    {
      HttpResponse<String> r = post(client, base + "/api/medicines/stock",
          "{\"code\":\"MED-0001\",\"delta\":5,\"barangay\":\"BRG-01\"}", null);
      record("TC-19", "Unauthenticated Write Blocked (401)", r.statusCode() == 401,
          "HTTP " + r.statusCode() + ", error=\"" + asMap(r.body()).get("error") + "\"");
    }

    // TC-20: Login PBKDF2 Auth (invalid rejected 401, valid admin succeeds 200)
    String adminToken = null;
    {
      HttpResponse<String> bad = post(client, base + "/api/auth/login",
          "{\"username\":\"admin\",\"password\":\"wrongpass\"}", null);
      HttpResponse<String> good = post(client, base + "/api/auth/login",
          "{\"username\":\"admin\",\"password\":\"centergo2026\"}", null);
      Map<String, Object> m = asMap(good.body());
      adminToken = (String) m.get("token");
      boolean ok = bad.statusCode() == 401 && good.statusCode() == 200 && adminToken != null;
      record("TC-20", "PBKDF2 Login (Reject Bad / Issue Token)", ok,
          "BadLogin=HTTP " + bad.statusCode() + ", AdminLogin=HTTP " + good.statusCode() + ", tokenIssued=true");
    }

    // TC-21: Barangay Staff Login & Cross-Station Scope Enforcement (403)
    String staffToken = null;
    {
      HttpResponse<String> login = post(client, base + "/api/auth/login",
          "{\"username\":\"capt.alawihao\",\"password\":\"PB-Alawihao@001RP\"}", null);
      Map<String, Object> lm = asMap(login.body());
      staffToken = (String) lm.get("token");
      HttpResponse<String> crossWrite = post(client, base + "/api/medicines/stock",
          "{\"code\":\"MED-0002\",\"delta\":1,\"barangay\":\"BRG-02\"}", staffToken);
      boolean ok = login.statusCode() == 200 && crossWrite.statusCode() == 403;
      record("TC-21", "Staff Cross-Barangay Write Blocked (403)", ok,
          "capt.alawihao(BRG-01) -> BRG-02 blocked with HTTP " + crossWrite.statusCode()
              + " (\"" + asMap(crossWrite.body()).get("error") + "\")");
    }

    // TC-22: Dispense More Than Stock Guard (stock stays >= 0; 0 stock refuses 409)
    {
      // Create a temporary medicine with 5 units at BRG-01, dispense 99 (clamps to 0), dispense again (409), then clean up
      HttpResponse<String> added = post(client, base + "/api/medicines",
          "{\"name\":\"QA Test Guard Med\",\"category\":\"Analgesic\",\"form\":\"Tablet\","
              + "\"unit\":\"tablet\",\"stock\":5,\"reorderLevel\":10,\"expiry\":\"2027-12-31\","
              + "\"barangay\":\"BRG-01\"}", adminToken);
      Map<String, Object> am = asMap(added.body());
      @SuppressWarnings("unchecked")
      Map<String, Object> medObj = (Map<String, Object>) am.get("medicine");
      String tempCode = (String) medObj.get("code");

      HttpResponse<String> disp1 = post(client, base + "/api/medicines/stock",
          "{\"code\":\"" + tempCode + "\",\"delta\":-99,\"barangay\":\"BRG-01\"}", adminToken);
      @SuppressWarnings("unchecked")
      Map<String, Object> mAfter = (Map<String, Object>) asMap(disp1.body()).get("medicine");
      int unitsAfter = ((Number) mAfter.get("stock")).intValue();

      HttpResponse<String> disp2 = post(client, base + "/api/medicines/stock",
          "{\"code\":\"" + tempCode + "\",\"delta\":-5,\"barangay\":\"BRG-01\"}", adminToken);

      boolean ok = added.statusCode() == 200 && disp1.statusCode() == 200 && unitsAfter == 0
          && disp2.statusCode() == 409;
      record("TC-22", "Dispense Overflow Guard & 409 Empty Shelf", ok,
          "5 units - 99 -> clamped to " + unitsAfter + "; second dispense -> HTTP " + disp2.statusCode());

      // TC-23: Restock then LIFO Undo (reverts stock & writes compensating movement)
      HttpResponse<String> restock = post(client, base + "/api/medicines/stock",
          "{\"code\":\"" + tempCode + "\",\"delta\":15,\"barangay\":\"BRG-01\"}", adminToken);
      @SuppressWarnings("unchecked")
      int afterRestock = ((Number) ((Map<String, Object>) asMap(restock.body()).get("medicine")).get("stock")).intValue();
      HttpResponse<String> undone = post(client, base + "/api/undo", "{}", adminToken);
      @SuppressWarnings("unchecked")
      Map<String, Object> afterUndoMed = (Map<String, Object>) asMap(undone.body()).get("medicine");
      @SuppressWarnings("unchecked")
      Map<String, Object> stationsMap = (Map<String, Object>) afterUndoMed.get("stations");
      int afterUndoUnits = ((Number) stationsMap.get("BRG-01")).intValue();

      boolean okUndo = restock.statusCode() == 200 && afterRestock == 15
          && undone.statusCode() == 200 && afterUndoUnits == 0;
      record("TC-23", "Restock (+15) then LIFO Undo Transaction", okUndo,
          "0 -> +15 -> Undo -> " + afterUndoUnits + " units; msg=\"" + asMap(undone.body()).get("message") + "\"");

      // TC-24: Soft-Delete Archive then Restore (all 25 station_stock rows preserved)
      // First give BRG-04 some stock too so we verify multi-station preservation
      post(client, base + "/api/medicines/stock",
          "{\"code\":\"" + tempCode + "\",\"delta\":22,\"barangay\":\"BRG-04\"}", adminToken);
      HttpResponse<String> rem = post(client, base + "/api/medicines/remove",
          "{\"code\":\"" + tempCode + "\"}", adminToken);
      HttpResponse<String> arch = get(client, base + "/api/archive", adminToken);
      boolean inArchive = arch.body().contains(tempCode);
      HttpResponse<String> res = post(client, base + "/api/medicines/restore",
          "{\"code\":\"" + tempCode + "\"}", adminToken);
      HttpResponse<String> check = get(client, base + "/api/medicines?barangay=BRG-04", adminToken);
      boolean restoredOk = rem.statusCode() == 200 && inArchive && res.statusCode() == 200
          && check.body().contains(tempCode) && check.body().contains("\"BRG-04\":22");
      record("TC-24", "Soft-Delete Archive & Restore (25 Rows)", restoredOk,
          "Archived=" + inArchive + ", Restored=HTTP " + res.statusCode() + ", BRG-04 stock=22 intact");
    }

    // TC-25: Admin-Only Accounts & Audit Access Control
    {
      HttpResponse<String> admAcc = get(client, base + "/api/accounts", adminToken);
      HttpResponse<String> admAud = get(client, base + "/api/accounts/audit?limit=5", adminToken);
      HttpResponse<String> stfAcc = get(client, base + "/api/accounts", staffToken);
      boolean ok = admAcc.statusCode() == 200 && admAud.statusCode() == 200 && stfAcc.statusCode() == 403;
      record("TC-25", "Admin Accounts & Audit RBAC Enforcement", ok,
          "Admin=/accounts(200), /audit(200); Staff=/accounts(" + stfAcc.statusCode() + ")");
    }

    // TC-26: Logout Revokes SHA-256 Session Token
    {
      HttpResponse<String> out1 = post(client, base + "/api/auth/logout", "{}", staffToken);
      HttpResponse<String> meAfter = get(client, base + "/api/auth/me", staffToken);
      post(client, base + "/api/auth/logout", "{}", adminToken);
      boolean ok = out1.statusCode() == 200 && meAfter.statusCode() == 401;
      record("TC-26", "Logout Revokes Session Token in MySQL", ok,
          "Logout=HTTP " + out1.statusCode() + ", Subsequent /api/auth/me=HTTP " + meAfter.statusCode());
    }
  }

  public static void main(String[] args) throws Exception {
    long started = System.currentTimeMillis();
    runUnitTests();
    if (args.length > 0 && !args[0].trim().isEmpty()) {
      runIntegrationTests(args[0].trim());
    }
    long elapsed = System.currentTimeMillis() - started;
    System.out.println("\n===========================================================================");
    System.out.printf("SUMMARY: %d PASSED, %d FAILED, %d TOTAL (%.2f s)%n",
        passed, failed, passed + failed, elapsed / 1000.0);
    System.out.println("===========================================================================");
    if (failed > 0) System.exit(1);
  }
}
