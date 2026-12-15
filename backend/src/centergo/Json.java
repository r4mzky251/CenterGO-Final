package centergo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// This class turns our Java values into JSON text, and reads JSON text back
// into Java values. We wrote it ourselves so the project needs no libraries.
public final class Json {

  // Nobody needs to create a Json object, so the constructor is private.
  private Json() {
  }

  // ------------------------------------------------------ writing JSON

  // Turns any value (map, list, text, number...) into one JSON string.
  public static String write(Object value) {
    StringBuilder out = new StringBuilder();
    write(out, value);
    return out.toString();
  }

  private static void write(StringBuilder out, Object value) {
    if (value == null) {
      out.append("null");
    } else if (value instanceof String) {
      quote(out, (String) value);
    } else if (value instanceof Boolean) {
      Boolean flag = (Boolean) value;
      if (flag.booleanValue()) {
        out.append("true");
      } else {
        out.append("false");
      }
    } else if (value instanceof Number) {
      number(out, (Number) value);
    } else if (value instanceof Map) {
      Map<?, ?> object = (Map<?, ?>) value;
      out.append('{');
      boolean first = true;
      for (Map.Entry<?, ?> entry : object.entrySet()) {
        if (!first) out.append(',');
        first = false;
        quote(out, String.valueOf(entry.getKey()));
        out.append(':');
        write(out, entry.getValue());
      }
      out.append('}');
    } else if (value instanceof Iterable) {
      Iterable<?> items = (Iterable<?>) value;
      out.append('[');
      boolean first = true;
      for (Object item : items) {
        if (!first) out.append(',');
        first = false;
        write(out, item);
      }
      out.append(']');
    } else {
      // Anything else is written as plain text.
      quote(out, String.valueOf(value));
    }
  }

  private static void number(StringBuilder out, Number value) {
    // A whole double like 3.0 is written as 3.
    if (value instanceof Double) {
      double d = value.doubleValue();
      if (d == Math.rint(d) && Math.abs(d) < 1000000000000000.0) {
        out.append((long) d);
        return;
      }
    }
    out.append(value.toString());
  }

  private static void quote(StringBuilder out, String text) {
    out.append('"');
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (c == '"') {
        out.append("\\\"");
      } else if (c == '\\') {
        out.append("\\\\");
      } else if (c == '\n') {
        out.append("\\n");
      } else if (c == '\r') {
        out.append("\\r");
      } else if (c == '\t') {
        out.append("\\t");
      } else if (c == '\b') {
        out.append("\\b");
      } else if (c == '\f') {
        out.append("\\f");
      } else if (c < 32) {
        // Control characters are written with a unicode escape.
        String hex = Integer.toHexString(c);
        while (hex.length() < 4) hex = "0" + hex;
        out.append("\\u").append(hex);
      } else {
        out.append(c);
      }
    }
    out.append('"');
  }

  // ------------------------------------------------------ reading JSON

  // Reads one JSON value from the text.
  public static Object parse(String text) {
    Reader reader = new Reader(text);
    reader.skipSpaces();
    Object value = reader.readValue();
    reader.skipSpaces();
    if (reader.at < text.length()) {
      throw new IllegalArgumentException("Trailing data at " + reader.at + ".");
    }
    return value;
  }

  // A small helper class that walks over the characters of the text.
  private static final class Reader {
    private final String text;
    private int at;

    Reader(String text) {
      this.text = text;
    }

    void skipSpaces() {
      while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
        at++;
      }
    }

    Object readValue() {
      if (at >= text.length()) {
        throw new IllegalArgumentException("The body ended early.");
      }
      char c = text.charAt(at);
      if (c == '{') return readObject();
      if (c == '[') return readArray();
      if (c == '"') return readString();
      if (c == 't' || c == 'f' || c == 'n') return readWord();
      return readNumber();
    }

    private Map<String, Object> readObject() {
      Map<String, Object> object = new LinkedHashMap<String, Object>();
      at++; // skip {
      skipSpaces();
      if (at < text.length() && text.charAt(at) == '}') {
        at++;
        return object;
      }
      while (true) {
        skipSpaces();
        if (at >= text.length() || text.charAt(at) != '"') {
          throw new IllegalArgumentException("An object key must be a string.");
        }
        String key = readString();
        skipSpaces();
        if (at >= text.length() || text.charAt(at) != ':') {
          throw new IllegalArgumentException("Expected ':' after " + key + ".");
        }
        at++;
        skipSpaces();
        object.put(key, readValue());
        skipSpaces();
        if (at >= text.length()) {
          throw new IllegalArgumentException("The object ended early.");
        }
        char c = text.charAt(at);
        at++;
        if (c == '}') return object;
        if (c != ',') {
          throw new IllegalArgumentException("Expected ',' or '}' at " + (at - 1) + ".");
        }
      }
    }

    private List<Object> readArray() {
      List<Object> items = new ArrayList<Object>();
      at++; // skip [
      skipSpaces();
      if (at < text.length() && text.charAt(at) == ']') {
        at++;
        return items;
      }
      while (true) {
        skipSpaces();
        items.add(readValue());
        skipSpaces();
        if (at >= text.length()) {
          throw new IllegalArgumentException("The array ended early.");
        }
        char c = text.charAt(at);
        at++;
        if (c == ']') return items;
        if (c != ',') {
          throw new IllegalArgumentException("Expected ',' or ']' at " + (at - 1) + ".");
        }
      }
    }

    private String readString() {
      StringBuilder out = new StringBuilder();
      at++; // skip the opening quote
      while (true) {
        if (at >= text.length()) {
          throw new IllegalArgumentException("The string ended early.");
        }
        char c = text.charAt(at);
        at++;
        if (c == '"') return out.toString();
        if (c != '\\') {
          out.append(c);
          continue;
        }
        if (at >= text.length()) {
          throw new IllegalArgumentException("The string ended early.");
        }
        char escape = text.charAt(at);
        at++;
        if (escape == '"') {
          out.append('"');
        } else if (escape == '\\') {
          out.append('\\');
        } else if (escape == '/') {
          out.append('/');
        } else if (escape == 'b') {
          out.append('\b');
        } else if (escape == 'f') {
          out.append('\f');
        } else if (escape == 'n') {
          out.append('\n');
        } else if (escape == 'r') {
          out.append('\r');
        } else if (escape == 't') {
          out.append('\t');
        } else if (escape == 'u') {
          if (at + 4 > text.length()) {
            throw new IllegalArgumentException("Truncated unicode escape.");
          }
          String hex = text.substring(at, at + 4);
          out.append((char) Integer.parseInt(hex, 16));
          at = at + 4;
        } else {
          throw new IllegalArgumentException("Unknown escape \\" + escape + ".");
        }
      }
    }

    private Object readWord() {
      if (text.startsWith("true", at)) {
        at = at + 4;
        return Boolean.TRUE;
      }
      if (text.startsWith("false", at)) {
        at = at + 5;
        return Boolean.FALSE;
      }
      if (text.startsWith("null", at)) {
        at = at + 4;
        return null;
      }
      throw new IllegalArgumentException("Unexpected word at " + at + ".");
    }

    private Object readNumber() {
      int start = at;
      if (at < text.length()) {
        char first = text.charAt(at);
        if (first == '-' || first == '+') at++;
      }
      boolean fractional = false;
      while (at < text.length()) {
        char c = text.charAt(at);
        if (c >= '0' && c <= '9') {
          at++;
        } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
          if (c == '.' || c == 'e' || c == 'E') fractional = true;
          at++;
        } else {
          break;
        }
      }
      String raw = text.substring(start, at);
      if (raw.isEmpty()) {
        throw new IllegalArgumentException("Expected a value at " + start + ".");
      }
      try {
        if (fractional) {
          return Double.valueOf(Double.parseDouble(raw));
        }
        return Long.valueOf(Long.parseLong(raw));
      } catch (NumberFormatException error) {
        throw new IllegalArgumentException("Bad number " + raw + ".");
      }
    }
  }

  // ------------------------------------------------------ building answers

  // Quick way to build a map: Json.map("name", "Paracetamol", "stock", 40)
  public static Map<String, Object> map(Object... pairs) {
    if (pairs.length % 2 != 0) {
      throw new IllegalArgumentException("map() needs key/value pairs.");
    }
    Map<String, Object> object = new LinkedHashMap<String, Object>();
    for (int i = 0; i < pairs.length; i = i + 2) {
      object.put(String.valueOf(pairs[i]), pairs[i + 1]);
    }
    return object;
  }

  public static List<Object> list(Object... values) {
    List<Object> items = new ArrayList<Object>();
    for (int i = 0; i < values.length; i++) {
      items.add(values[i]);
    }
    return items;
  }

  // ------------------------------------------------------ reading a request body

  // Reads a text field from a request body without trimming (e.g. passwords).
  public static String rawText(Map<String, Object> body, String key) {
    if (body == null) return "";
    Object value = body.get(key);
    if (value == null) return "";
    return String.valueOf(value);
  }

  // Reads a text field from a request body. A missing field gives "".
  public static String text(Map<String, Object> body, String key) {
    if (body == null) return "";
    Object value = body.get(key);
    if (value == null) return "";
    if (value instanceof Double) {
      double d = ((Double) value).doubleValue();
      if (d == Math.rint(d)) return String.valueOf((long) d);
    }
    return String.valueOf(value).trim();
  }

  // Reads a whole number from a request body. Anything odd becomes 0.
  public static int count(Map<String, Object> body, String key) {
    Object value = body.get(key);
    if (value instanceof Number) {
      int number = ((Number) value).intValue();
      if (number < 0) return 0;
      return number;
    }
    if (value instanceof String) {
      String text = ((String) value).trim();
      if (!text.isEmpty()) {
        try {
          long number = Math.round(Double.parseDouble(text));
          if (number < 0) return 0;
          return (int) number;
        } catch (NumberFormatException error) {
          return 0;
        }
      }
    }
    return 0;
  }

  // Reads a true/false field from a request body.
  public static boolean flag(Map<String, Object> body, String key, boolean fallback) {
    Object value = body.get(key);
    if (value instanceof Boolean) return ((Boolean) value).booleanValue();
    if (value instanceof String) {
      String text = ((String) value).trim();
      if (text.equalsIgnoreCase("true") || text.equalsIgnoreCase("on")
          || text.equals("1") || text.equalsIgnoreCase("yes")) {
        return true;
      }
      if (text.equalsIgnoreCase("false") || text.equalsIgnoreCase("off")
          || text.equals("0") || text.equalsIgnoreCase("no")) {
        return false;
      }
    }
    return fallback;
  }
}
