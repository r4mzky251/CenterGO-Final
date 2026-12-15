package centergo;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

// This is the start of the program. It opens the port, sends /api/... requests
// to the Api class, and sends every other request to a file in the frontend folder.
public final class Server {

  // The file types we know. Anything else is sent as a plain download.
  private static final Map<String, String> TYPES = new HashMap<String, String>();

  static {
    TYPES.put("html", "text/html; charset=utf-8");
    TYPES.put("css", "text/css; charset=utf-8");
    TYPES.put("js", "text/javascript; charset=utf-8");
    TYPES.put("json", "application/json; charset=utf-8");
    TYPES.put("svg", "image/svg+xml");
    TYPES.put("webp", "image/webp");
    TYPES.put("png", "image/png");
    TYPES.put("jpg", "image/jpeg");
    TYPES.put("jpeg", "image/jpeg");
    TYPES.put("gif", "image/gif");
    TYPES.put("ico", "image/x-icon");
    TYPES.put("woff2", "font/woff2");
    TYPES.put("woff", "font/woff");
    TYPES.put("mp4", "video/mp4");
    TYPES.put("webm", "video/webm");
    TYPES.put("txt", "text/plain; charset=utf-8");
    TYPES.put("md", "text/plain; charset=utf-8");
  }

  private Server() {
  }

  public static void main(String[] args) throws IOException {
    int port = 8080;
    if (args.length > 0) {
      port = Integer.parseInt(args[0]);
    }

    String rootName = ".";
    if (args.length > 1) {
      rootName = args[1];
    }
    Path root = Path.of(rootName).toAbsolutePath().normalize();
    Path projectRoot = root.getParent() == null ? root : root.getParent();

    Db db;
    try {
      db = Db.connect(projectRoot);
    } catch (IllegalStateException unavailable) {
      System.err.println(unavailable.getMessage());
      System.exit(1);
      return;
    }

    // A database outage is not a reason to keep the console offline: it is
    // exactly when the operator needs to see the status. The console starts,
    // and the first request after MySQL returns connects automatically.
    if (!db.isReady()) {
      System.err.println("MySQL is not reachable yet: " + db.lastError());
      System.err.println("The console will show the database as unreachable and reconnect on its own.");
    }

    final Api api = new Api(db);
    HttpServer server;
    try {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
    } catch (java.net.BindException taken) {
      System.err.println("Port " + port + " is already in use. Stop that process, or run:");
      System.err.println("  java -cp backend/out centergo.Server " + (port + 1) + " .");
      System.exit(1);
      return;
    }

    server.createContext("/", new Handler(api, root));
    server.setExecutor(Executors.newFixedThreadPool(8));
    server.start();

    System.out.println("Center GO backend listening on http://127.0.0.1:" + port);
    System.out.println("  console  http://127.0.0.1:" + port + "/admin/");
    System.out.println("  api      http://127.0.0.1:" + port + "/api/medicines");
    System.out.println("  files    " + root);
    System.out.println("  database " + db.describe());
  }

  // Answers one request: first the API, then the static files.
  private static final class Handler implements HttpHandler {
    private final Api api;
    private final Path root;

    Handler(Api api, Path root) {
      this.api = api;
      this.root = root;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
      try {
        boolean answered = api.handle(exchange);
        if (!answered) {
          serve(exchange, root);
        }
      } catch (IOException error) {
        System.err.println("Failed " + exchange.getRequestMethod() + " "
            + exchange.getRequestURI() + ": " + error.getMessage());
      } finally {
        exchange.close();
      }
    }
  }

  // ------------------------------------------------------ sending a file

  private static void serve(HttpExchange exchange, Path root) throws IOException {
    String method = exchange.getRequestMethod().toUpperCase();
    boolean head = method.equals("HEAD");
    if (!head && !method.equals("GET")) {
      exchange.sendResponseHeaders(405, -1);
      return;
    }

    String requested = URLDecoder.decode(exchange.getRequestURI().getPath(),
        StandardCharsets.UTF_8);
    if (requested.endsWith("/")) {
      requested = requested + "index.html";
    }

    Path file = root.resolve(requested.substring(1)).normalize();
    if (!file.startsWith(root)) {
      exchange.sendResponseHeaders(403, -1);
      return;
    }

    if (Files.isDirectory(file)) {
      exchange.getResponseHeaders().set("Location", exchange.getRequestURI().getPath() + "/");
      exchange.sendResponseHeaders(301, -1);
      return;
    }

    if (!Files.isRegularFile(file)) {
      byte[] message = "Not found".getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
      if (head) {
        exchange.getResponseHeaders().set("Content-Length", String.valueOf(message.length));
        exchange.sendResponseHeaders(404, -1);
      } else {
        exchange.sendResponseHeaders(404, message.length);
        OutputStream out = exchange.getResponseBody();
        try {
          out.write(message);
        } finally {
          out.close();
        }
      }
      return;
    }

    long size = Files.size(file);
    String type = TYPES.get(extension(file));
    if (type == null) {
      type = "application/octet-stream";
    }

    Headers headers = exchange.getResponseHeaders();
    headers.set("Content-Type", type);
    headers.set("Accept-Ranges", "bytes");
    headers.set("Cache-Control", "no-store, no-cache, must-revalidate");

    String range = exchange.getRequestHeaders().getFirst("Range");
    if (range != null && range.startsWith("bytes=")) {
      long[] span = span(range.substring(6).trim(), size);
      if (span == null) {
        headers.set("Content-Range", "bytes */" + size);
        exchange.sendResponseHeaders(416, -1);
        return;
      }
      long start = span[0];
      long end = span[1];
      headers.set("Content-Range", "bytes " + start + "-" + end + "/" + size);
      if (head) {
        headers.set("Content-Length", String.valueOf(end - start + 1));
        exchange.sendResponseHeaders(206, -1);
        return;
      }
      exchange.sendResponseHeaders(206, end - start + 1);

      InputStream in = Files.newInputStream(file);
      OutputStream out = exchange.getResponseBody();
      try {
        if (start > 0) in.skipNBytes(start);
        copyPart(in, out, end - start + 1);
      } finally {
        in.close();
        out.close();
      }
      return;
    }

    if (head) {
      headers.set("Content-Length", String.valueOf(size));
      exchange.sendResponseHeaders(200, -1);
      return;
    }
    exchange.sendResponseHeaders(200, size);
    OutputStream out = exchange.getResponseBody();
    try {
      Files.copy(file, out);
    } finally {
      out.close();
    }
  }

  // Reads the "from-to" part of a Range header. Returns null when it is invalid.
  private static long[] span(String value, long size) {
    int dash = value.indexOf('-');
    if (dash < 0) return null;

    String from = value.substring(0, dash).trim();
    String to = value.substring(dash + 1).trim();
    long start;
    long end;
    try {
      if (from.isEmpty()) {
        long wanted = Long.parseLong(to);
        start = Math.max(0, size - wanted);
        end = size - 1;
      } else {
        start = Long.parseLong(from);
        if (to.isEmpty()) {
          end = size - 1;
        } else {
          end = Math.min(size - 1, Long.parseLong(to));
        }
      }
    } catch (NumberFormatException error) {
      return null;
    }

    if (start > end || start >= size) return null;
    return new long[] { start, end };
  }

  // Copies exactly "wanted" bytes from the file to the response.
  private static void copyPart(InputStream in, OutputStream out, long wanted) throws IOException {
    byte[] buffer = new byte[8192];
    long left = wanted;
    while (left > 0) {
      int ask = (int) Math.min(buffer.length, left);
      int read = in.read(buffer, 0, ask);
      if (read < 0) break;
      out.write(buffer, 0, read);
      left = left - read;
    }
  }

  private static String extension(Path file) {
    String name = file.getFileName().toString();
    int dot = name.lastIndexOf('.');
    if (dot < 0) return "";
    return name.substring(dot + 1).toLowerCase();
  }
}
