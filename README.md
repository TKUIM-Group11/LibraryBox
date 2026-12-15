# LibraryBox 圖書借閱管理系統

班級共用書櫃的 Java 網頁示範。使用 JDK 17 以上，不用另裝資料庫或網頁伺服器。

## 開啟專案

解壓縮後，在 Apache NetBeans 選 File → Open Project，選取含 pom.xml 的 LibraryBox 資料夾，按 F6 執行。第一次使用 Maven 可能需要連網下載外掛。若瀏覽器沒有自動開啟，請複製 Output 中以 http://127.0.0.1 開頭的完整網址。結束示範時按停止。

Windows 也可以直接按兩下 run.bat。使用命令列時，在專案根目錄執行以下兩行，結束時按 Ctrl+C。

```
javac -encoding UTF-8 --release 17 -d build src/main/java/librarybox/*.java
java -cp "build;src/main/resources" librarybox.Main
```

macOS 和 Linux 請將上方 classpath 中的分號換成冒號。

## 試借一本書

點右上角的名字即可切換身分。「我借的書」可以查到期日，「我的預約」會顯示排隊順位。查詢只會搜尋目前選取的分類，想看完整書單時請選「全部書籍」並清除搜尋。

1. 用小安查詢 B003，按「借書」，確認到期日為借閱日加 14 天。
2. 依序切換成小晴、阿哲，分別預約 B003。阿哲排第 2 位。
3. 切回小安還書。這時阿哲只能取消預約，小晴可以借書或取消預約。若小晴取消，書會留給阿哲。
4. 小晴借走書後，打開「我的借閱紀錄」，可看到她預約和借書的日期。
5. 切換成管理員，輸入 B005、書名、作者，新增後切回讀者查詢。重複書號不會蓋掉原本的書。

## 程式怎麼分工

Library.java 用 LinkedHashMap 按書號查書，並保留新增順序。每本書各有一個 Queue 和 HashSet，前者排順序，後者檢查重複預約。HashMap 依讀者分開存放 ArrayList 紀錄。Main.java 接收表單並呼叫借還書功能。View.java 產生網頁，版面設定放在 src/main/resources/style.css。範例書目為測試資料。

此版本只在本機執行，示範身分可自由切換，沒有帳密驗證。重新整理網頁會保留資料，停止 Java 程式後資料會重設。請勿輸入真實個資。

## 檢查借閱規則

在專案目錄執行以下指令。成功時會顯示 PASS: 25。

```
javac -encoding UTF-8 --release 17 -d build src/main/java/librarybox/Library.java src/test/java/librarybox/LibraryTest.java
java -cp build librarybox.LibraryTest
```
