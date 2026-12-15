package centergo;

import java.util.ArrayList;
import java.util.List;

// The 25 barangays of Daet, and the opening stock rule used when the server
// starts. Barangay I keeps the main station's old counts; the other central
// stations start with half of each line, and the rural stations start with the
// essential categories only. After that, every station's counts are its own.
public final class Barangays {

  // One barangay and the health station inside it.
  public static class Barangay {
    public String code;
    public String name;
    public String slug;
    public boolean mainStation;

    public Barangay(String code, String name, String slug, boolean mainStation) {
      this.code = code;
      this.name = name;
      this.slug = slug;
      this.mainStation = mainStation;
    }

    // True when this station starts with a medicine of that category. This is
    // only used to fill the opening counts; any station can be restocked later.
    public boolean carries(String category) {
      if (mainStation) return true;
      if (category.equals("Analgesic")) return true;
      if (category.equals("Antibiotic")) return true;
      if (category.equals("Antihypertensive")) return true;
      if (category.equals("Rehydration")) return true;
      return false;
    }
  }

  private static final List<Barangay> ALL = new ArrayList<Barangay>();

  static {
    add("BRG-01", "Alawihao", "alawihao", false);
    add("BRG-02", "Awitan", "awitan", false);
    add("BRG-03", "Bagasbas", "bagasbas", false);
    add("BRG-04", "Barangay I", "barangay-i", true);
    add("BRG-05", "Barangay II", "barangay-ii", true);
    add("BRG-06", "Barangay III", "barangay-iii", true);
    add("BRG-07", "Barangay IV", "barangay-iv", true);
    add("BRG-08", "Barangay V", "barangay-v", true);
    add("BRG-09", "Barangay VI", "barangay-vi", true);
    add("BRG-10", "Barangay VII", "barangay-vii", true);
    add("BRG-11", "Barangay VIII", "barangay-viii", true);
    add("BRG-12", "Bibirao", "bibirao", false);
    add("BRG-13", "Borabod", "borabod", false);
    add("BRG-14", "Calasgasan", "calasgasan", false);
    add("BRG-15", "Camambugan", "camambugan", false);
    add("BRG-16", "Cobangbang", "cobangbang", false);
    add("BRG-17", "Dogongan", "dogongan", false);
    add("BRG-18", "Gahonon", "gahonon", false);
    add("BRG-19", "Gubat", "gubat", false);
    add("BRG-20", "Lag-on", "lag-on", false);
    add("BRG-21", "Magang", "magang", false);
    add("BRG-22", "Mambalite", "mambalite", false);
    add("BRG-23", "Mancruz", "mancruz", false);
    add("BRG-24", "Pamorangon", "pamorangon", false);
    add("BRG-25", "San Isidro", "san-isidro", false);
  }

  private Barangays() {
  }

  // Keeps the list above short: one line per barangay.
  private static void add(String code, String name, String slug, boolean mainStation) {
    ALL.add(new Barangay(code, name, slug, mainStation));
  }

  // A copy of the list, so callers cannot change the real one.
  public static List<Barangay> all() {
    return new ArrayList<Barangay>(ALL);
  }

  // The first barangay that holds the main station, Barangay I.
  public static Barangay main() {
    for (int i = 0; i < ALL.size(); i++) {
      if (ALL.get(i).mainStation) return ALL.get(i);
    }
    return ALL.get(0);
  }

  // The barangay with that name, or null when the name is not one of the 25.
  public static Barangay find(String name) {
    if (name == null) return null;
    String wanted = name.trim();
    for (int i = 0; i < ALL.size(); i++) {
      Barangay barangay = ALL.get(i);
      if (barangay.name.equalsIgnoreCase(wanted)) return barangay;
    }
    return null;
  }

  // The barangay with that code, like BRG-01.
  public static Barangay findByCode(String code) {
    if (code == null) return null;
    String wanted = code.trim();
    for (int i = 0; i < ALL.size(); i++) {
      Barangay barangay = ALL.get(i);
      if (barangay.code.equalsIgnoreCase(wanted)) return barangay;
    }
    return null;
  }

  // The barangay with that slug, like "barangay-i" or "san-isidro".
  public static Barangay findBySlug(String slug) {
    if (slug == null) return null;
    String wanted = slug.trim();
    for (int i = 0; i < ALL.size(); i++) {
      Barangay barangay = ALL.get(i);
      if (barangay.slug.equalsIgnoreCase(wanted)) return barangay;
    }
    return null;
  }

  // Accepts a name ("Barangay I"), code ("BRG-04"), or slug ("barangay-i").
  public static Barangay lookup(String value) {
    if (value == null) return null;
    Barangay found = find(value);
    if (found != null) return found;
    found = findByCode(value);
    if (found != null) return found;
    return findBySlug(value);
  }
}
