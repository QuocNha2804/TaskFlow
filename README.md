# TaskFlow — Ứng dụng Quản lý Công việc Kanban Desktop

Ứng dụng JavaFX dành cho quản lý project, cộng tác theo thành viên, kéo thả công việc và theo dõi deadline. Dữ liệu lưu trong **MariaDB**, không tự khởi tạo hoặc ghi đè database khi mở ứng dụng.

## 1. Yêu cầu

- JDK **21 trở lên** (mã nguồn biên dịch với `release=21`).
- Maven **3.9+**, hoặc Maven tích hợp trong IntelliJ IDEA.
- MariaDB **10.6+** (SQL đã được kiểm tra trên MariaDB 10.11).
- Internet cho lần đầu Maven tải thư viện.

Stack: JavaFX 21, FXML, AtlantaFX Primer Light/Dark, ControlsFX, Ikonli, JDBC, HikariCP, jBCrypt, Gson, SLF4J + Logback. Test dùng JUnit 5 và H2 ở chế độ MariaDB; ứng dụng thực tế luôn dùng MariaDB.

## 2. Tạo database từ file SQL

Hai file cần chạy, **theo đúng thứ tự**:

1. [`src/main/resources/db/schema.sql`](src/main/resources/db/schema.sql): tạo database `taskflow`, bảng, chỉ mục và khóa ngoại.
2. [`src/main/resources/db/seed.sql`](src/main/resources/db/seed.sql): dữ liệu mẫu **3 tài khoản, 2 project, 15 task**, tags, checklist, bình luận và lịch sử.

Trong HeidiSQL / DBeaver / DataGrip: mở kết nối MariaDB, mở từng file SQL với encoding UTF-8 và chạy toàn bộ script. Hoặc mở MariaDB CLI:

```shell
mariadb -u root -p --default-character-set=utf8mb4
```

Sau đó nhập (thay đường dẫn theo máy):

```sql
SOURCE D:/Project_Java/Java_Fx/TaskFlow/src/main/resources/db/schema.sql;
SOURCE D:/Project_Java/Java_Fx/TaskFlow/src/main/resources/db/seed.sql;
```

`schema.sql` dùng `CREATE ... IF NOT EXISTS`, không xóa dữ liệu cũ và không phải công cụ migration cho schema khác phiên bản. **Chạy `seed.sql` một lần trên schema mới**; chạy lại sẽ trùng khóa. Có thể bỏ seed để tự đăng ký tài khoản và tạo project trống.

Nên dùng tài khoản DB riêng cho ứng dụng. Chạy bằng tài khoản quản trị MariaDB, thay mật khẩu ví dụ bằng mật khẩu của bạn:

```sql
CREATE USER IF NOT EXISTS 'taskflow'@'localhost' IDENTIFIED BY 'change_me';
GRANT SELECT, INSERT, UPDATE, DELETE ON taskflow.* TO 'taskflow'@'localhost';
```

## 3. Cấu hình kết nối

Sao chép [`src/main/resources/db.properties.example`](src/main/resources/db.properties.example) thành **`db.properties` ở thư mục gốc project**, ngang hàng `pom.xml`:

```powershell
Copy-Item src/main/resources/db.properties.example db.properties
```

Chỉnh nội dung theo tài khoản MariaDB của bạn:

```properties
db.url=jdbc:mariadb://localhost:3306/taskflow
db.username=taskflow
db.password=change_me
db.poolSize=5
```

File thật được bỏ qua trong `.gitignore`. Có thể dùng biến môi trường `TASKFLOW_DB_URL`, `TASKFLOW_DB_USER`, `TASKFLOW_DB_PASSWORD` để ghi đè cấu hình. Muốn đặt file ở nơi khác, truyền JVM property `-Dtaskflow.config=/duong/dan/db.properties`. Khi đóng gói, ứng dụng cũng tìm file cạnh executable.

## 4. Chạy ứng dụng

Tại thư mục chứa `pom.xml`:

```shell
mvn javafx:run
```

Trên Windows nếu chưa có Maven trong PATH:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/run.ps1
```

Script tự tìm Maven trong PATH hoặc Maven đi kèm IntelliJ IDEA. Trong IntelliJ: mở `pom.xml` như Maven project, chọn Project SDK 21+, Reload Maven, chạy goal **`javafx:run`** trong Maven panel. Working directory cần là thư mục gốc project để đọc `db.properties`.

Tài khoản demo sau khi chạy seed:

| Username | Mật khẩu | Vai trò |
| --- | --- | --- |
| `demo` | `TaskFlow@123` | Owner của cả 2 project |
| `linh` | `TaskFlow@123` | Member của cả 2 project |
| `nam` | `TaskFlow@123` | Member của TaskFlow Desktop |

Mật khẩu seed được lưu bằng BCrypt. Các deadline mẫu được tính tương đối với thời điểm chạy SQL để có task hôm nay, sắp đến hạn, quá hạn và hoàn thành gần đây.

## 5. Chức năng và cách dùng

| Màn hình | Chức năng |
| --- | --- |
| Đăng nhập / Đăng ký | Validate khi nhập; BCrypt; ghi nhớ đăng nhập 30 ngày bằng token ngẫu nhiên; đăng xuất thu hồi token |
| Tổng quan | 4 KPI; trạng thái task; số task hoàn thành 7 ngày theo `completed_at`; task có deadline; hoạt động gần đây |
| Project | CRUD tên, mô tả, màu, icon/ký hiệu, ngày bắt đầu/kết thúc, lưu trữ; tiến độ trên sidebar; Owner thêm/xóa thành viên theo username |
| Kanban | Cột động; tạo/đổi tên/xóa cột trống; WIP limit; kéo thả giữa cột và sắp xếp trong cột; lọc từ khóa, priority, assignee, tag |
| Card | Priority, deadline đỏ/cam, tags, tiến độ checklist, số bình luận, người được giao; nhấp đúp mở chi tiết |
| Chi tiết task | Tiêu đề, mô tả, trạng thái, deadline ngày/giờ, priority, assignee, chọn nhiều tag hoặc nhập tag mới; checklist CRUD/tick; bình luận; lịch sử |
| Lịch | Grid 7 × 6; chuyển tháng/hôm nay; đánh dấu priority/quá hạn; click ngày xem task và thêm task với deadline ngày đó |
| Tất cả công việc | TableView sort theo cột; lọc project/trạng thái/priority/từ khóa; menu chuột phải đổi trạng thái/ưu tiên, mở/xóa; xuất **đúng danh sách đang lọc và thứ tự đang hiển thị** ra CSV |
| Thống kê | Hoàn thành theo 8 tuần / 6 tháng; biểu đồ tỉ lệ hoàn thành từng project; thời gian hoàn thành trung bình và tỉ lệ đúng hạn |
| Cài đặt & Hồ sơ | Theme Sáng/Tối; nhắc deadline trước 1/6/24h; đổi tên, màu/ảnh avatar, mật khẩu; xuất/nhập JSON |

Tạo project bằng nút **+** ở sidebar. Chọn project để mở board. Khi thêm thành viên, tài khoản đó phải đăng ký trước. Chỉ Owner quản lý project, cột và thành viên; Member được cộng tác trên task. Xóa thành viên sẽ bỏ giao việc cho người đó. Project lưu trữ vẫn xem được, nhưng cần Owner kích hoạt lại để sửa task.

Kéo card vào khoảng nửa trên/nửa dưới một card khác để đặt trước/sau card đó; thả vào vùng trống để chuyển cuối cột. Chuyển vào cột đánh dấu **Done** tự gán `completed_at`; chuyển ra sẽ xóa mốc hoàn thành. Thứ tự và trạng thái được lưu cùng giao dịch. WIP là cảnh báo, không chặn thao tác.

Trong chi tiết task, nút Lưu áp dụng các trường chính. **Checklist và bình luận được lưu ngay khi thao tác**. Task mới cần lưu một lần rồi mở lại để thêm checklist/bình luận. Xóa task, project, checklist, bình luận và thành viên đều có xác nhận. Owner hoặc tác giả được xóa bình luận.

Ảnh đại diện có thể chọn file PNG/JPEG trên máy; URI file được lưu trong DB nên cần giữ file gốc. Nếu không có ảnh thì hiển thị initials. Nhập ký hiệu Unicode vào trường icon project, ví dụ `◈`, `▦`, `★`.

### Phím tắt

| Phím | Tác dụng |
| --- | --- |
| `Ctrl+K` | Tìm nhanh task/project trong cửa sổ chính |
| `Ctrl+N` | Tạo task trong project đang chọn; nếu chưa chọn thì dùng project đang hoạt động đầu tiên |
| `Ctrl+S` | Lưu trong hộp thoại chi tiết task |
| `Esc` | Đóng hộp thoại |

### Nhắc việc

Kiểm tra lần đầu sau 15 giây, sau đó mỗi **5 phút** bằng `ScheduledExecutorService`; popup chạy qua `Platform.runLater()`. Chỉ nhắc task chưa hoàn thành, thuộc project đang hoạt động, sắp đến hạn trong khoảng đã chọn, được giao cho bạn hoặc do bạn tạo khi chưa giao ai. Cờ `notified` trong DB chống lặp; đổi deadline sẽ reset cờ. Ứng dụng phải đang mở để nhắc việc; quá hạn được tô đỏ trên board/lịch/bảng.

### Sao lưu và CSV

- JSON `taskflow-1` chứa các project bạn tham gia: cột, thành viên, task, tag và màu tag, checklist, comments, activity, các mốc thời gian. Không chứa mật khẩu và session token.
- Nhập JSON **tạo các project bản sao** do bạn sở hữu. Không ghi đè project cũ. Thành viên được liên kết theo username nếu tài khoản đã tồn tại; Owner ban đầu trở thành Member trong bản sao. Assignee không hợp lệ được bỏ giao. Bình luận của tài khoản chưa tồn tại được gán cho người khôi phục; lịch sử giữ nội dung nhưng có thể không còn người đăng. Không sao lưu tài khoản, mật khẩu, tùy chọn máy hoặc file ảnh đại diện.
- File JSON tối đa 20 MB; mọi thay đổi database trong một lần khôi phục nằm trong giao dịch. Dữ liệu lỗi sẽ rollback toàn bộ.
- CSV dùng UTF-8 BOM để Excel đọc tiếng Việt, escape dấu nháy và vô hiệu hóa các giá trị bắt đầu bằng ký hiệu công thức. Xuất từ màn hình Tất cả công việc.

## 6. Ảnh giao diện

Ảnh chụp từ JavaFX smoke test với dữ liệu minh họa, không phải mockup.

### Sáng

![Kanban Light](docs/images/board-light.png)

### Tối

![Kanban Dark](docs/images/board-dark.png)

## 7. Cấu trúc và kiến trúc

```text
src/main/java/com/taskflow/
  Launcher.java, MainApp.java
  config/       DatabaseConfig, AppSettings
  model/        User, Project, BoardColumn, Task, Subtask, Comment, Tag, ActivityLog
  model/enums/  Priority, MemberRole
  dao/          JdbcDao (PreparedStatement, transaction, connection scope)
  service/      Auth, Project, Task, Analytics, Notification, Export
  controller/   Login, MainLayout, Dashboard, Board, TaskCard, TaskDialog,
                ProjectDialog, Calendar, TaskTable, Analytics, Settings
  ui/           ViewManager, ThemeManager, Ui
  ui/component/ AvatarBadge, QuickSearchDialog
  util/         Validator, PasswordUtil, DateUtil, CsvUtil
  exception/    AppException, ValidationException
src/main/resources/
  fxml/         auth/, layout/, view/, component/
  css/          common.css, light.css, dark.css
  db/           schema.sql, seed.sql
  db.properties.example, logback.xml
src/test/java/com/taskflow/
scripts/        run.ps1, package.ps1
```

FXML định nghĩa các container màn hình; controller dựng các phần động bằng JavaFX API (cột, card, lịch, biểu đồ, form, thành viên). Có thể mở FXML bằng Scene Builder để sửa container; muốn đổi bố cục của phần động cần chỉnh controller tương ứng. `common.css` luôn giữ nguyên khi đổi theme, chỉ thay `light.css`/`dark.css` và AtlantaFX user-agent stylesheet.

```mermaid
flowchart LR
    FXML[FXML + CSS] --> Controller[JavaFX Controllers]
    Controller --> Service[Auth / Project / Task / Export Services]
    Service --> DAO[JdbcDao: PreparedStatement + Transaction]
    DAO --> Pool[HikariCP]
    Pool --> DB[(MariaDB)]
    Scheduler[Notification Scheduler] --> DAO
    Scheduler --> FX[Platform.runLater: Popup]
    Settings[Preferences: theme, reminders, token] --> Controller
```

### Sơ đồ ERD

```mermaid
erDiagram
    users ||--o{ projects : owns
    users ||--o{ project_members : joins
    projects ||--o{ project_members : contains
    projects ||--o{ board_columns : contains
    projects ||--o{ tasks : contains
    board_columns ||--o{ tasks : places
    users o|--o{ tasks : assigned_to
    tasks ||--o{ subtasks : contains
    tasks ||--o{ comments : contains
    users ||--o{ comments : writes
    projects ||--o{ tags : defines
    tasks ||--o{ task_tags : has
    tags ||--o{ task_tags : labels
    tasks ||--o{ activity_logs : records
    users o|--o{ activity_logs : performs
    users ||--o{ user_sessions : authenticates
```

Ngoài 10 bảng nghiệp vụ của đề bài, có `user_sessions` để lưu **SHA-256 digest** của token ngẫu nhiên 256 bit, hết hạn sau 30 ngày. Preferences chỉ lưu token và tùy chọn máy, không lưu mật khẩu thô. Đổi mật khẩu thu hồi toàn bộ phiên ghi nhớ. Mọi truy cập project/task được kiểm tra tư cách thành viên trong service; chỉ có bind parameters cho các giá trị SQL. Project/task/checklist/comments/tags/activity bị xóa dây chuyền; assignee/creator và tác giả activity có thể về NULL khi tài khoản bị xóa.

## 8. Kiểm thử

```shell
mvn test
mvn package
```

- `ServiceIntegrationTest`: 10 test kiểm tra BCrypt/session, phân quyền, assignee, reorder/completed_at, rollback, cascade, project lưu trữ, import/export JSON, CSV và reset reminder.
- `JavaFxViewTest`: smoke test trên Windows có desktop, tải các màn hình Light/Dark và mở chi tiết task; chụp ảnh vào `target/screenshots/`. Tự bỏ qua trên hệ điều hành khác.
- `MariaDbIntegrationTest`: tùy chọn, chạy service trên **database thử nghiệm riêng** đã nạp schema + seed. Giao dịch thử nghiệm rollback cuối test. Mặc định không chạy để không đòi hỏi MariaDB khi build.

Ví dụ PowerShell cho MariaDB test (chỉ dùng database thử nghiệm):

```powershell
mvn '-Dtest=MariaDbIntegrationTest' `
    '-Dtaskflow.test.mariadb.url=jdbc:mariadb://localhost:33317/taskflow' `
    '-Dtaskflow.test.mariadb.user=root' `
    '-Dtaskflow.test.mariadb.password=YOUR_TEST_PASSWORD' test
```

Bản triển khai đã được kiểm tra bằng JDK 22 với target Java 21, H2 và MariaDB 10.11. Test tự động xác minh dữ liệu và tải giao diện; không thay thế việc tự thử kéo thả/phím tắt trên máy triển khai.

## 9. Đóng gói Windows

`mvn package` tạo `target/TaskFlow-1.0-SNAPSHOT.jar` và thư viện runtime trong `target/lib/`. JAR thường không chứa toàn bộ dependencies; chạy phát triển bằng Maven như trên.

Để tạo thư mục ứng dụng có runtime Java đi kèm:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/package.ps1
```

Kết quả: `target/dist/TaskFlow/TaskFlow.exe`. Sao chép `db.properties.example` cạnh executable thành `db.properties` và điền thông tin MariaDB. Phân phối **toàn bộ thư mục TaskFlow**, không chỉ riêng `.exe`. Nếu thư mục output cũ tồn tại, hãy đổi tên hoặc dọn bản build cũ trước khi đóng gói lại. App-image không phải bộ cài MSI/EXE; muốn tạo installer có thể dùng `jpackage --type exe` với WiX phù hợp trên máy build.

## 10. Xử lý lỗi và phạm vi

- **Không kết nối database**: kiểm tra dịch vụ MariaDB, port, username/password, quyền trên `taskflow`, chạy SQL và vị trí `db.properties`. Màn hình khởi động hiển thị hướng dẫn khi thiếu cấu hình.
- **Tên bảng không tồn tại**: đang kết nối nhầm database hoặc chưa chạy `schema.sql`.
- **Trùng tài khoản/dữ liệu seed**: seed đã chạy trước đó; không chạy lại trên dữ liệu đang dùng.
- **Maven tải thư viện thất bại**: kiểm tra mạng/proxy và Reload Maven. Script chạy có thể tìm Maven kèm IntelliJ nếu PATH chưa cấu hình.
- **JavaFX runtime missing khi chạy IDE**: dùng Maven goal `javafx:run`, không chạy trực tiếp `MainApp`; entry point của ứng dụng là `Launcher`.
- **Preferences bị chặn**: ứng dụng cần quyền ghi Preferences của tài khoản Windows để lưu theme/session; không cần chạy bằng Administrator trong môi trường desktop thông thường.

Giao diện hiện dùng tiếng Việt; đa ngôn ngữ ResourceBundle và GIF thao tác kéo thả chưa được bổ sung. Dữ liệu được tải lại sau thao tác hoặc đổi màn hình; chưa có đồng bộ realtime giữa nhiều máy. Truy vấn tương tác chạy trực tiếp từ controller nên dữ liệu lớn hoặc database qua mạng chậm có thể ảnh hưởng phản hồi UI. Bản này phù hợp đồ án desktop và dữ liệu quy mô nhỏ; scheduler nhắc việc chạy ở background riêng.
