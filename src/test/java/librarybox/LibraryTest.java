package librarybox;

import java.time.LocalDate;
import java.util.List;

/** 不用另外安裝測試套件。直接執行這個類別就能檢查借還流程。 */
public class LibraryTest {
    static int count;
    static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
        count++;
    }

    public static void main(String[] args) {
        Library lib = new Library();
        String id = "B003";
        Library.Book book = lib.books.get(id);
        check(lib.search("b003").get(0) == book, "書號大小寫");
        check(lib.search("結構").size()==1, "書名");
        check(lib.search("朱自清").size()==1, "作者");
        check(lib.search("找不到").isEmpty(), "查無結果");
        check(lib.add("b001","甲","乙").contains("用過"), "重複書號");
        check(lib.add("B05","甲","乙").contains("三位"), "格式錯誤");
        check(lib.add("B005"," ","乙").contains("填寫"), "空白書名");
        check(lib.add("b005","新書","乙").contains("已新增"), "新增");
        check(lib.act("甲","borrow","B999").contains("查無"), "書號不存在");
        check(lib.act("甲","reserve",id).contains("直接借"), "在架");
        lib.act("甲","borrow",id);
        check(book.due.equals(LocalDate.now().plusDays(14)), "到期日");
        check(lib.act("乙","borrow",id).contains("已借出"), "重複借出");
        check(lib.act("乙","return",id).contains("只有"), "代還");
        check(lib.act("甲","reserve",id).contains("已經借"), "預約自己借的書");
        check(lib.act("乙","reserve",id).contains("第 1 位"), "第一位");
        check(lib.act("乙","reserve",id).contains("預約過"), "重複預約");
        check(lib.act("丙","reserve",id).contains("第 2 位"), "第二位");
        lib.act("甲","return",id);
        check(book.status("乙").contains("為你保留"), "保留");
        check(lib.act("丙","borrow",id).contains("順序"), "插隊");
        lib.act("乙","borrow",id);
        check(book.borrower.equals("乙") && book.line.peek().equals("丙"), "依序取書");
        lib.act("甲","reserve",id);
        lib.act("乙","return",id);
        lib.act("丙","cancel",id);
        check(book.status("甲").contains("為你保留"), "取消遞補");
        lib.act("甲","cancel",id);
        check(book.waiting.isEmpty() && book.line.isEmpty(), "清空候補");
        check(book.status("丙").equals("可借閱"), "恢復可借");
        check(lib.history.get("乙").size()==3, "不記失敗紀錄");
        check(lib.history.get("甲").size()==4, "分開保存");
        System.out.println("PASS: " + count);
    }
}