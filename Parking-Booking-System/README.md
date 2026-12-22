# Parking Booking System

**Course:** Data Structures and Algorithms (DSA)
**Tech Stack:** Java Swing (JDK 17+), JDBC (MySQL Connector/J 8.4.0), MySQL 8.4

---

## 1. Project Overview
The **Parking Booking System** manages parking bays, vehicles, bookings, payments, visits and penalties. The DSA upgrade adds bay location data, a directed parking map and explicit vehicle-to-bay compatibility.

[Kế hoạch và hướng dẫn triển khai](../Plan%26Guide_ParkingBooking.md)

### Repository Structure
```text
Parking-Booking-System/
├── database/
│   ├── schema/                 # 01 tạo database, 05 tạo chỉ mục
│   ├── seeds/                  # 02 dữ liệu mẫu, 07 dữ liệu demo DSA
│   ├── migrations/             # 06 nâng cấp DSA, 08 lưu lượt gửi xe quản trị
│   ├── checks/                 # 03 truy vấn báo cáo, 04 ví dụ transaction
│   ├── db.properties.example  # Mẫu cấu hình JDBC
│   └── README.md               # Thứ tự chạy các script
├── backend/
│   ├── src/
│   │   ├── database/           # Kết nối JDBC
│   │   ├── model/              # Mô hình dữ liệu Java
│   │   ├── dao/                # Truy xuất MySQL
│   │   ├── service/            # Đăng nhập, đặt chỗ và vận hành bãi
│   │   ├── dsa/                # Cấu trúc dữ liệu và tìm đường
│   │   ├── baselines/          # Thuật toán đối chứng
│   │   ├── benchmark/          # Đo hiệu năng Java
│   │   └── parkingbookingsystem/ # Swing và điểm vào ứng dụng
│   ├── tests/                  # Test DSA, luồng khách hàng và quản trị
│   └── benchmark/              # Sinh CSV và vẽ biểu đồ bằng Python
├── report/                     # Báo cáo, kịch bản demo và số liệu
├── lib/                        # MySQL Connector/J cục bộ
├── Screenshots/                # Minh chứng kiểm thử trước đây
├── Test_Cases.xlsx
├── Test_Results.xlsx
├── run.ps1                     # Build, test, demo và benchmark
└── README.md
```

---

## 2. Setup & Execution Guide

### Step 1: Initialize the MySQL Database
1. Open **MySQL Workbench** or **DBeaver** and connect to your MySQL 8.4 server.
2. For a fresh demo database, run `01`, `02`, `04`, `05`, `06`, `07`, `08`, then `03`. For an existing database, back it up and apply any pending migrations `06` and `08` in that order. See [the SQL guide](database/README.md).

### Step 2: Configure JDBC Connection
1. Open PowerShell in the `Parking-Booking-System` directory and copy the configuration template.
   ```powershell
   Copy-Item database/db.properties.example db.properties
   ```
2. Edit `db.properties` with your MySQL connection details.
   ```properties
   db.url=jdbc:mysql://localhost:3306/ParkingBookingSystem
   db.username=root
   db.password=your_password
   ```

### Step 3: Build & Run the Java Application
Put `mysql-connector-j-8.4.0.jar` in `lib/` or pass its path to `-ConnectorJar`. The script uses the JDK from `JAVA_HOME` when set, or the JDK on `PATH` otherwise.

```powershell
.\run.ps1 -BuildOnly
.\run.ps1 -Customer
# Use this form if the JDBC driver is stored elsewhere.
.\run.ps1 -Customer -ConnectorJar 'C:\path\to\mysql-connector-j-8.4.0.jar'
```

In an IDE, set `backend/src` as the source folder, add Connector/J to the runtime classpath and use the project directory as the working directory. Run `parkingbookingsystem.ParkingBookingSystem` with `--customer` to open the login screen. Run `.\run.ps1` to open the original **Bookings Management** interface.

### Git branches

- `main` holds stable code.
- `dev` integrates the team's changes.
- `feat/hoang-dsa-user` and `feat/huy-admin-ui` are the work branches for Hoàng and Huy. Merge feature changes into `dev` for testing before merging into `main`.

---

## 3. Giai đoạn 2 — Thuật toán và kiểm thử

Chạy `.\run.ps1 -Test` để biên dịch và kiểm thử bằng JDK. Bộ kiểm thử chạy độc lập với MySQL và Swing.

| Bài toán | Cài đặt | Đối chứng |
| --- | --- | --- |
| Tra cứu theo khóa | `CustomHashMap` dùng separate chaining và tăng gấp đôi số bucket khi vượt hệ số tải 0,75 | Duyệt tuyến tính |
| Kiểm tra trùng lịch | `BookingIntervalTree` là cây AVL, mỗi nút lưu mốc kết thúc lớn nhất của cây con | Duyệt các khoảng |
| Chọn ô đỗ | `SlotMinHeap` ưu tiên hạng tương thích, khoảng cách tới lối ra rồi đến mã ô | Duyệt tìm ứng viên tốt nhất |
| Gợi ý tên bãi hoặc địa chỉ | `ParkingTrie` tìm theo tiền tố, hỗ trợ Unicode và giới hạn số gợi ý | Duyệt các chuỗi có cùng tiền tố |
| Sắp xếp | MergeSort ổn định và QuickSort phân hoạch ba vùng với pivot median-of-three | SelectionSort |

Trong ví dụ `[09:00, 10:00)`, xe khác có thể đặt từ đúng 10:00. Khi duyệt cây, nếu mốc kết thúc lớn nhất của cây con nhỏ hơn hoặc bằng giờ bắt đầu cần tìm, toàn bộ cây con có thể bỏ qua. AVL giữ chiều cao theo logarit khi chèn theo thứ tự thời gian. Chi phí liệt kê các khoảng trùng phụ thuộc vào số nút phải thăm và số kết quả.

`BookingService.suggestBay` đọc dữ liệu của từng bãi, lập lịch bằng hash map và interval tree rồi tạo heap từ các ứng viên còn trống. Heap dựng từ toàn bộ danh sách trong `O(M)`, đọc ứng viên tốt nhất trong `O(1)` và lấy ứng viên ra trong `O(log M)`. Khi đo hiệu năng cần tính riêng chi phí dựng chỉ mục và chi phí truy vấn. Gợi ý được tính từ dữ liệu đọc cho từng yêu cầu. Transaction MySQL kiểm tra lần cuối khi ghi booking.

`ParkingManagerService` dùng Trie để gợi ý bãi và QuickSort để sắp danh sách. Hai service có thể được gọi từ tầng giao diện hoặc API web sau này.

Tạo bộ yêu cầu để đo sau bằng Python. Ví dụ sau dùng cùng một seed để tái tạo dữ liệu và lưu CSV vào thư mục build.

```powershell
New-Item -ItemType Directory -Force bin | Out-Null
python backend/benchmark/generate_benchmark_requests.py bin/requests.csv --count 100000 --seed 42
```

## 4. Giai đoạn 3 — Mô phỏng tìm đường

- Mở mô phỏng bằng `.\run.ps1 -Demo`. Chọn ô đỗ, chạy so sánh rồi đổi giữa A* và Dijkstra. Kéo thanh bước để xem thứ tự duyệt. Bản đồ mẫu có tường, cạnh có trọng số và làn một chiều. Chế độ này chạy trực tiếp bằng JDK.
- Dijkstra ưu tiên chi phí đã đi `g`. A* ưu tiên `g + h`, với `h` là khoảng cách Manhattan nhân với chi phí nguyên thấp nhất cho mỗi bước trên các cạnh đang mở. Nếu có lối tắt rất rẻ thì hệ số có thể bằng 0. Cận dưới này giúp A* giữ đúng chi phí tối ưu ngay cả khi có cạnh nối hai ô xa nhau.
- Cả hai thuật toán trả về đường đi, tổng chi phí và thứ tự duyệt. Hai lời giải có thể chọn các đường khác nhau với cùng chi phí. Số nút đã duyệt hiển thị theo bản đồ và ô đỗ được chọn.
- Chạy `.\run.ps1 -Test` để kiểm tra lại Giai đoạn 2 và đối chiếu A*, Dijkstra với Floyd–Warshall trên đồ thị có hướng được sinh từ một seed cố định.

## 5. Giai đoạn 4 — Benchmak

Chạy `.\run.ps1 -Benchmark` trong PowerShell với JDK và Python 3. Mỗi lần chạy tạo một thư mục riêng trong `bin/` chứa hai CSV đầu vào và `results.csv`. Để vẽ biểu đồ từ CSV kết quả, cài Matplotlib vào môi trường Python rồi chạy lệnh sau với đường dẫn được in ở cuối lần đo.

```powershell
python backend/benchmark/plot_results.py 'bin/benchmark-<id>/results.csv'
```

- Hai kịch bản dùng cùng seed 42. Thấp điểm phân bố yêu cầu trên 60 ô trong 30 ngày. Cao điểm dồn khoảng 80% yêu cầu vào 5 ô trong 3 giờ. Tại mỗi mốc 1.000, 5.000, 10.000, 50.000 và 100.000, các thuật toán dùng cùng tiền tố của CSV tương ứng.
- Ba tác vụ truy vấn dùng 100 vòng đo, mỗi vòng 16 thao tác. Hai phương án chạy luân phiên thứ tự và kết quả được kiểm tra trước khi bấm giờ. Sắp xếp dùng 3 lần đo. Mỗi lần nhận một bản sao nguyên vẹn và được kiểm tra với kết quả sắp xếp của JDK. Mặc định bỏ qua SelectionSort tại 50.000 và 100.000 do chi phí bậc hai. CSV để trống số đo và ghi `rounds=0` tại các mốc này. Dùng `.\run.ps1 -Benchmark -FullSort` để đo đủ.
- Tra cứu chạy cả mã tồn tại lẫn mã vắng. Kiểm tra trùng lịch so sánh trên cùng ô đỗ, với cả truy vấn trùng và truy vấn lùi một ngày. Các khoảng đã sinh có thể giao nhau vì đây là tải tổng hợp. Bài chọn ô mở rộng đến `N` ứng viên tương thích tổng hợp. Min-heap lấy ô tốt nhất rồi đưa nó trở lại. Duyệt tuyến tính trả cùng ô và giữ nguyên danh sách cho lượt sau.
- CSV ghi trung bình và trung vị theo ms mỗi thao tác. Thời gian dựng chỉ mục tách khỏi thời gian truy vấn. Các cột heap ghi chênh lệch bộ nhớ JVM dùng trước và sau vòng đo hoặc dựng chỉ mục. Giá trị 0 hoặc âm có thể do cách JVM cấp phát bộ nhớ và lịch garbage collection. Đây là số đo gần đúng ở cấp JVM.

## 6. Quality Assurance & Testing Summary

### Luồng khách hàng của Hoàng

Chạy `.\run.ps1 -Customer` sau khi cấu hình MySQL và JDBC. Có thể kết hợp với `-ConnectorJar` nếu lưu driver ngoài thư mục `lib/`. Tạo tài khoản khách hàng mới, đăng nhập, thêm xe rồi tìm bãi theo tên hoặc địa chỉ. Các tài khoản seed có giá trị mật khẩu minh họa, nên tạo tài khoản qua màn hình đăng ký để thử luồng này.

Chọn bãi, xe và khung giờ rồi bấm **Xem sơ đồ**. Bạn có thể chọn ô khác hoặc đặt ô được gợi ý. Tab **Lịch sử của tôi** cho phép xem giá, trạng thái và hủy lượt đặt của tài khoản hiện tại. Màu đỏ chỉ xe đang đỗ tại thời điểm xem. Việc có thể đặt ô phụ thuộc khung giờ, loại xe và lịch đặt trong MySQL.

`CustomerFlowTests` là kiểm thử tích hợp có ghi dữ liệu, dành cho một MySQL demo riêng đã chạy đủ script. Sau khi chạy `.\run.ps1 -Test` để biên dịch lớp kiểm thử, chạy `java '-Dparking.customerTest=true' -cp 'bin;lib/mysql-connector-j-8.4.0.jar' CustomerFlowTests` từ thư mục cấu hình dành riêng cho demo, dùng đường dẫn tuyệt đối tới `bin` và driver nếu chúng nằm ở thư mục khác.

[Báo cáo phần Hoàng — Chương 1–4, kịch bản demo và câu hỏi vấn đáp](report/Hoang-Chuong-1-4.md)

### Previous database and booking management tests
* **Tester:** Le Hai Dang (`ITITWE24037`)
* **Previous baseline report:** **33 / 33 PASSED (100%)** before the DSA schema upgrade.
  * **Phase 2 (Database Integrity, ACID Transactions, Indexes & Queries):** 27/27 Passed (`TC-01` – `TC-15b`, `TC-Q01` – `TC-Q12`).
  * **Phase 3 (Java Swing UI & MySQL End-to-End Integration):** 6/6 Passed (`TC-16` – `TC-21c`).
* **Defects & Observations Tracked:** All 3 integration defects/observations (`OBS-03` bay status sync in `BookingService.java`, `OBS-04` main entry point, and `OBS-05` script naming consistency) have been resolved and verified.
* Full test specifications, execution logs, and screenshot evidence are documented in `Test_Cases.xlsx`, `Test_Results.xlsx`, and `Screenshots/Testing_Screenshots_Evidence.docx`.

### Luồng quản trị của Huy

1. Khởi tạo database demo theo hướng dẫn SQL, gồm migration `08`. Chạy `.\run.ps1 -Customer` và tạo một tài khoản thử qua màn hình đăng ký.
2. Trong MySQL demo, dùng tài khoản có quyền quản trị database để cấp vai trò cho đúng email vừa tạo. Thay địa chỉ trong ví dụ bằng email đã đăng ký.

   ```sql
   UPDATE USER SET account_role = 'ADMIN' WHERE Email = 'admin-demo@example.invalid';
   ```

3. Đăng nhập bằng tài khoản vừa cấp quyền để mở **Quản trị**. Tab **Ô đỗ** thêm, sửa kích cỡ và loại, bật hoặc tắt bảo trì và xóa ô chưa có lịch sử. Mã bãi và mã ô xác định ô trong MySQL.
4. Trong **Xe vào / ra**, nhập riêng mã đặt chỗ trong khung giờ hiệu lực, hoặc nhập mã bãi, mã ô và biển số đã đăng ký. Xe không có booking chỉ được nhận vào ô không còn lịch đặt hiện tại hay sắp tới. Lưu mã vé được trả về. Khi xe ra, dùng mã vé hoặc biển số. Phí được tính theo thời gian vào/ra và biểu giá của bãi, rồi lưu cùng lượt gửi.
5. Mở **Doanh thu và Benchmark** để xem phí đã ghi nhận, đổi MergeSort hoặc QuickSort và chạy thử hai kịch bản tải. Chế độ đo dùng Python 3 qua PATH. Checkbox **Đo đủ SelectionSort** bật phép đo ở hai mốc lớn nhất. Dùng công cụ vẽ biểu đồ ở Mục 5 với đường dẫn CSV hiện trên màn hình.

`AdminFlowTests` ghi dữ liệu kiểm thử vào database demo đã chạy đủ script. Biên dịch bằng `.\run.ps1 -Test`, rồi chạy lệnh sau từ thư mục có `db.properties` của database demo. Dùng đường dẫn tuyệt đối tới `bin` và driver nếu chúng ở thư mục khác.

```powershell
java '-Dparking.adminTest=true' -cp 'bin;lib/mysql-connector-j-8.4.0.jar' AdminFlowTests
```

[Báo cáo phần Huy — Chương 5–7](report/Huy-Chuong-5-7.md)

[Báo cáo tổng hợp 8 chương, kèm kịch bản demo](report/Bao-cao-DSA.docx)
