package librarybox;

import java.time.LocalDate;
import java.util.*;

/** 班級書櫃。一本實體書有一個書號，同名的書可以各自出借。 */
class Library {
    static class Book {
        final String id, title, author;
        String borrower;
        LocalDate due;
        // 佇列負責先後順序，集合用來擋掉重複預約。
        final Queue<String> line = new ArrayDeque<>();
        final Set<String> waiting = new HashSet<>();

        Book(String id, String title, String author) {
            this.id = id;
            this.title = title;
            this.author = author;
        }

        String status(String user) {
            if (user.equals(borrower)) return "借閱中，" + due + " 到期";
            if (borrower == null && line.isEmpty()) return "可借閱";
            if (borrower == null && user.equals(line.peek())) return "已為你保留";
            if (waiting.contains(user)) {
                int place = 1;
                for (String reader : line) {
                    if (reader.equals(user)) return "預約第 " + place + " 位";
                    place++;
                }
            }
            return borrower == null ? "已保留" : "已借出";
        }
    }

    // 用書號直接查書，畫面則依照加入書櫃的順序排列。
    final Map<String, Book> books = new LinkedHashMap<>();
    final Map<String, List<String>> history = new HashMap<>();

    Library() {
        add("B001", "小王子", "聖修伯里");
        add("B002", "背影", "朱自清");
        add("B003", "資料結構與演算法", "王小明");
        add("B004", "紅樓夢", "曹雪芹");
    }

    String add(String id, String title, String author) {
        id = id.strip().toUpperCase(Locale.ROOT);
        title = title.strip();
        author = author.strip();
        if (!id.matches("B[0-9]{3}")) return "書號請填 B 加三位數字，例如 B005。";
        if (books.containsKey(id)) return "這個書號已經用過了，請換一個。";
        if (title.isEmpty() || author.isEmpty() || title.length() > 40 || author.length() > 30)
            return "請填寫書名（40 字以內）和作者（30 字以內）。";
        books.put(id, new Book(id, title, author));
        return "已新增《" + title + "》。";
    }

    List<Book> search(String word) {
        String key = word.strip().toLowerCase(Locale.ROOT);
        Book exact = books.get(key.toUpperCase(Locale.ROOT));
        if (exact != null) return List.of(exact);
        List<Book> result = new ArrayList<>();
        for (Book b : books.values()) {
            if ((b.id + " " + b.title + " " + b.author).toLowerCase(Locale.ROOT).contains(key))
                result.add(b);
        }
        return result;
    }

    String act(String user, String action, String id) {
        Book b = books.get(id);
        if (b == null) return "查無書號，請重新查詢。";
        String name = "《" + b.title + "》";
        LocalDate today = LocalDate.now();
        String message;
        switch (action) {
            case "borrow":
                if (b.borrower != null) return "這本書已借出。";
                // 還書時先留給第一位，等他真的來借才把他移出佇列。
                if (!b.line.isEmpty()) {
                    if (!user.equals(b.line.peek())) return "請依預約順序借書。";
                    b.waiting.remove(b.line.remove());
                }
                b.borrower = user;
                b.due = today.plusDays(14);
                message = "已借出" + name + "，請在 " + b.due + " 前歸還。";
                break;
            case "return":
                if (!user.equals(b.borrower)) return "只有借書的人可以歸還。";
                b.borrower = null;
                b.due = null;
                message = "已歸還" + name + "。" + (b.line.isEmpty() ? "現在可以借閱。" : "已留給 " + b.line.peek() + "。");
                break;
            case "reserve":
                if (user.equals(b.borrower)) return "你已經借了這本書。";
                if (b.borrower == null && b.line.isEmpty()) return "書在架上，可以直接借。";
                if (!b.waiting.add(user)) return "你已經預約過了。";
                b.line.offer(user);
                message = "已預約" + name + "，目前排第 " + b.line.size() + " 位。";
                break;
            case "cancel":
                if (!b.waiting.remove(user)) return "你沒有預約這本書。";
                b.line.remove(user);
                message = "已取消" + name + "的預約。";
                break;
            default: return "請重新選擇操作。";
        }
        // 只記成功的操作。就算之後還書，也能查到原本的借書日期。
        history.computeIfAbsent(user, k -> new ArrayList<>()).add(today + "　" + id + "　" + message);
        return message;
    }
}