package librarybox;

import com.sun.net.httpserver.*;
import java.awt.Desktop;
import java.io.*;
import java.net.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 只開放本機連線。每次啟動都有一份新的示範書櫃。 */
public class Main {
    static final Library shelf = new Library();
    static final List<String> roles = List.of("小安", "小晴", "阿哲", "管理員");
    static final String token = UUID.randomUUID().toString();
    static final Map<String,String> messages = new HashMap<>();

    public static void main(String[] args) throws Exception {
        // 讓系統選沒人使用的連接埠，避免跟其他專案衝突。
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", Main::handle);
        server.start();
        URI url = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        System.out.println("LibraryBox   " + url);
        if (args.length == 0 && Desktop.isDesktopSupported()) {
            try { Desktop.getDesktop().browse(url); }
            catch (Exception e) { System.out.println("請用瀏覽器開啟上方網址。"); }
        }
        // 讓 IDE 的「停止」按鈕可以結束整個示範。
        try { new java.util.concurrent.CountDownLatch(1).await(); }
        finally { server.stop(0); }
    }

    static Map<String,String> parse(String data) {
        Map<String,String> fields = new HashMap<>();
        if (data != null) for (String part : data.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) fields.put(pair[0], URLDecoder.decode(pair[1], UTF_8));
        }
        return fields;
    }

    // 同時開兩個分頁時，一次處理一筆借還，避免兩人借到同一本。
    static synchronized void handle(HttpExchange x) throws IOException {
        try (x) {
            if (!x.getRequestURI().getPath().equals("/")) { x.sendResponseHeaders(404,-1); return; }
            boolean post = x.getRequestMethod().equals("POST");
            if (!post && !x.getRequestMethod().equals("GET")) { x.sendResponseHeaders(405,-1); return; }
            Map<String,String> f = parse(post ? new String(x.getRequestBody().readNBytes(8192), UTF_8)
                                             : x.getRequestURI().getRawQuery());
            View view = new View(f);
            String key = view.key;
            String user = view.user;
            if (post) {
                if (!token.equals(f.get("token"))) { x.sendResponseHeaders(403,-1); return; }
                String id = f.getOrDefault("id","");
                String msg = user.equals("管理員")
                    ? shelf.add(id, f.getOrDefault("title",""), f.getOrDefault("author",""))
                    : shelf.act(user, f.getOrDefault("a",""), id);
                messages.put(key,msg);
                // 重新整理只會讀取結果，不會再送一次借書要求。
                x.getResponseHeaders().set("Location",view.url(view.tab));
                x.sendResponseHeaders(303,-1);
                return;
            }
            byte[] html = view.render(!view.admin && "1".equals(f.get("log")),messages.remove(key)).getBytes(UTF_8);
            x.getResponseHeaders().set("Content-Type","text/html; charset=utf-8");
            x.getResponseHeaders().set("Cache-Control","no-store");
            x.getResponseHeaders().set("Content-Security-Policy","default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'");
            x.sendResponseHeaders(200,html.length);
            x.getResponseBody().write(html);
        } catch (IllegalArgumentException ignored) { /* 不完整的網址不修改資料 */ }
    }

    // 書名和作者來自表單，要當成一般文字顯示。
    static String esc(String s) {
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("'","&#39;").replace("\"","&quot;");
    }
    static String form(String key) {
        return "<form method=post action='/'><input type=hidden name=u value="+key+
            "><input type=hidden name=token value='"+token+"'>";
    }
    static String button(String action, String label) {
        return "<button name=a value='"+action+"'>"+label+"</button>";
    }

    static String reader(Map<String,String> fields) {
        String key = fields.getOrDefault("u","0");
        return key.matches("[0-3]") ? key : "0";
    }
}
