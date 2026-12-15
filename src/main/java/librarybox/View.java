package librarybox;

import java.io.*;
import java.net.URLEncoder;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static librarybox.Main.*;

/** 一次請求只顯示一位讀者的畫面。借還書的判斷由 Library 負責。 */
class View {
    static final String CSS = resource("style.css");
    static final String[] TABS = {"全部書籍", "可借閱", "我借的書", "我的預約"};
    final String key, user, query;
    final boolean admin;
    final int tab;
    final StringBuilder h = new StringBuilder();

    View(Map<String,String> f) {
        key = reader(f);
        user = roles.get(Integer.parseInt(key));
        admin = user.equals("管理員");
        query = admin ? "" : f.getOrDefault("q","").strip();
        String t = f.getOrDefault("tab","0");
        tab = !admin && t.matches("[0-3]") ? Integer.parseInt(t) : 0;
    }

    private static String resource(String name) {
        try (InputStream file = View.class.getResourceAsStream("/" + name)) {
            if (file == null) throw new IllegalStateException("找不到 " + name);
            return new String(file.readAllBytes(), UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // 切分頁和送出表單時，都保留目前的查詢條件。
    String url(int index) {
        return "/?u=" + key + "&tab=" + index + "&q=" + URLEncoder.encode(query, UTF_8);
    }

    String render(boolean log, String message) {
        h.append("<!doctype html><html lang=zh-Hant><head><meta charset=utf-8>"
            + "<meta name=viewport content='width=device-width, initial-scale=1'>"
            + "<title>LibraryBox 班級書櫃</title><style>" + CSS + "</style></head><body>");
        header(log);
        if (log) history();
        else {
            if (admin) addForm(); else searchForm();
            h.append("<main>");
            if (message != null) h.append("<p role=status class=notice>" + esc(message) + "</p>");
            catalogue();
        }
        return h.append("</main><footer>關閉程式後，示範資料會重設。</footer></body></html>").toString();
    }

    void header(boolean log) {
        String home = "/?u=" + key;
        h.append("<header><nav><a class=brand href='" + home + "'>LibraryBox</a>");
        if (!admin) {
            h.append("<a class=history href='" + home + (log ? "" : "&amp;log=1") + "'>"
                + (log ? "回到書櫃" : "<span>我的</span>借閱紀錄") + "</a>");
        }
        h.append("<details class=roles><summary aria-label='切換身分，目前是" + user + "'>"
            + user + "</summary><div class=menu><small>切換身分</small>");
        for (int i=0; i<roles.size(); i++) {
            String role = roles.get(i);
            h.append("<a href='/?u=" + i + (i==3 ? "" : "&amp;q=" + URLEncoder.encode(query,UTF_8))
                + "'" + (role.equals(user) ? " aria-current=true" : "") + ">" + role + "</a>");
        }
        h.append("</div></details></nav></header>");
    }

    void searchForm() {
        h.append("<section class=heading><h1>班級書櫃</h1>"
            + "<form class=search role=search action='/'><input type=hidden name=u value=" + key + ">"
            + "<input type=hidden name=tab value=" + tab + ">"
            + "<label><svg width='22' height='22' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' aria-hidden='true'>"
            + "<circle cx='10' cy='10' r='7'/><path d='M15 15l6 6'/></svg>"
            + "<input type=search name=q aria-label='書籍查詢' placeholder='搜尋書名、作者或書號' maxlength=80 value='" + esc(query) + "'></label>"
            + "<button>查詢</button></form></section>");
    }

    void addForm() {
        h.append("<section class=add><h1>新增書籍</h1>" + form(key)
            + "<label>書號<input name=id placeholder='例如 B005' required maxlength=4 pattern='[Bb][0-9]{3}' title='B 加上三位數字'></label>"
            + "<label>書名<input name=title required maxlength=40></label>"
            + "<label>作者<input name=author required maxlength=30></label><button>新增</button></form></section>");
    }

    void history() {
        List<String> rows = shelf.history.getOrDefault(user, List.of());
        h.append("<section class=heading><h1>我的借閱紀錄</h1><p>" + user
            + "　共 " + rows.size() + " 筆</p></section><main><ol>");
        for (int i=rows.size()-1; i>=0; i--) {
            String[] parts = rows.get(i).split("　", 3);
            h.append("<li><time>" + parts[0] + "</time><a href='/?u=" + key + "&amp;q=" + parts[1]
                + "'>" + parts[1] + "</a><span>" + esc(parts[2]) + "</span></li>");
        }
        h.append("</ol>");
        if (rows.isEmpty()) empty("你還沒有借閱或預約紀錄。");
    }

    boolean matches(Library.Book b, int index) {
        return switch (index) {
            case 1 -> b.borrower == null && (b.line.isEmpty() || user.equals(b.line.peek()));
            case 2 -> user.equals(b.borrower);
            case 3 -> b.waiting.contains(user);
            default -> true;
        };
    }

    void empty(String text) {
        h.append("<div class=empty>" + text + "<br><a href='/?u=" + key + "'>查看全部書籍</a></div>");
    }

    void catalogue() {
        // 完整書號的查詢會回傳唯讀清單，篩選前先複製。
        List<Library.Book> result = new ArrayList<>(shelf.search(query));
        h.append("<div class=tabs>");
        if (admin) h.append("<h2>現有書籍（" + result.size() + "）</h2>");
        else {
            for (int i=0; i<TABS.length; i++) {
                h.append("<a href='" + esc(url(i)) + "'" + (tab==i ? " aria-current=page" : "") + ">"
                    + TABS[i] + "</a>");
            }
            h.append("<span class=policy>借期 14 天，還書後依預約順序保留。</span>");
        }
        h.append("</div>");
        if (!query.isEmpty()) h.append("<p class=term>搜尋「" + esc(query) + "」　<a href='/?u=" + key + "&amp;tab=" + tab + "'>清除搜尋</a></p>");
        result.removeIf(b -> !matches(b,tab));
        if (result.isEmpty()) {
            empty(!query.isEmpty() ? "這個分類裡找不到符合的書。" :
                switch(tab) { case 2 -> "你目前沒有借書。"; case 3 -> "你目前沒有預約。"; default -> "目前沒有可借閱的書。"; });
            return;
        }
        h.append("<table aria-label='班級書單'><thead><tr><th>書號</th><th>書名</th><th>作者</th><th>借閱狀態</th><th>預約人數</th>"
            + (admin ? "" : "<th>操作</th>") + "</tr></thead><tbody>");
        for (Library.Book b : result) row(b);
        h.append("</tbody></table>");
    }

    void row(Library.Book b) {
        boolean mine = user.equals(b.borrower);
        boolean waiting = b.waiting.contains(user);
        boolean available = matches(b,1);
        String state = mine ? "借閱中<small>" + b.due + " 到期</small>" : b.status(user);
        h.append("<tr><td class=code><small>" + b.id + "</small></td><td class=book>" + esc(b.title)
            + "</td><td class=author>" + esc(b.author)
            + "</td><td class='state " + (mine || waiting ? "mine" : "") + "'>" + state
            + "</td><td class=count><span>預約 </span>" + b.line.size() + " 人</td>");
        if (!admin) {
            h.append("<td class=actions>" + form(key) + "<input type=hidden name=id value=" + b.id
                + "><input type=hidden name=tab value=" + tab + "><input type=hidden name=q value='" + esc(query) + "'>");
            if (mine) h.append(button("return","還書"));
            else {
                if (available) h.append(button("borrow","借書"));
                if (waiting) h.append(button("cancel","取消預約"));
                else if (!available) h.append(button("reserve","預約"));
            }
            h.append("</form></td>");
        }
        h.append("</tr>");
    }
}