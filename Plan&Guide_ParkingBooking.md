# KẾ HOẠCH & HƯỚNG DẪN TRIỂN KHAI ĐỒ ÁN: PARKING BOOKING SYSTEM

**Môn học:** Cấu trúc dữ liệu và Giải thuật (Data Structures & Algorithms – Track A: Real-World Applications)

**Công nghệ sử dụng:** Java (Core JDK 17+), Java Swing (GUI), MySQL (Database via JDBC)

**Công cụ quản lý:** VS Code / IntelliJ IDEA, MySQL Workbench, Git & GitHub Desktop

**Thành viên thực hiện:** Hoàng & Huy

---

## 1. ĐỊNH HƯỚNG CỐT LÕI & TIÊU CHÍ CHẤM ĐIỂM TỪ GIẢNG VIÊN

Để đạt điểm tối đa cho đồ án này, nhóm cần nắm vững 5 nguyên tắc cốt lõi sau (tránh biến đồ án thành một ứng dụng quản lý CRUD thông thường):

1. **Chiều sâu tư duy thuật toán (Algorithmic Reasoning):** Không chỉ tìm chỗ trống tuần tự hay dựa dẫm vào câu lệnh SQL (`WHERE`, `ORDER BY`). Nhóm cần xử lý bài toán ở quy mô lớn (hàng chục nghìn lượt đặt xe) với các ràng buộc thực tế: *bãi xe nhiều khu vực, kích thước xe khác nhau (`MOTORBIKE`, `CAR`, `SUV`, `VAN`), đặt trước theo khung giờ (Time-window), tối ưu khoảng cách đi bộ tới thang máy/cổng ra.*
2. **So sánh & Đối chứng (Benchmarking):** Bắt buộc phải cài đặt song song **2 cách tiếp cận** cho các nghiệp vụ chính: *Giải pháp Baseline (duyệt tuần tự/ngây thơ)* và *Giải pháp Tối ưu (DSA nâng cao)* để đo đạc thời gian chạy (ms) và bộ nhớ, chứng minh sự vượt trội qua biểu đồ thực nghiệm.
3. **Giao diện trực quan hóa (GUI Visualization):** Giao diện Java Swing không cần quá cầu kỳ về hiệu ứng, nhưng phải **mô phỏng trực quan (Visualize)** được cách thuật toán hoạt động (sơ đồ bãi xe đổi màu theo trạng thái, gợi ý ô đỗ tối ưu nhấp nháy/nổi bật, bảng điều khiển chạy Stress Test & Benchmark).
4. **Báo cáo kỹ thuật chuyên sâu (~20 trang):** Tập trung trọng tâm vào: *Định nghĩa bài toán dưới góc độ khoa học máy tính, Cơ sở lý thuyết, Thiết kế thuật toán (Pseudocode & Step-by-step trace), Phân tích độ phức tạp (Big-O), và Thực nghiệm đánh giá.*
5. **Hiểu biết đồng đều khi vấn đáp:** Cả **Hoàng** và **Huy** đều phải nắm vững toàn bộ thuật toán, cấu trúc dữ liệu và phân tích độ phức tạp của phần việc của nhau để sẵn sàng trả lời mọi câu hỏi từ giảng viên.

---

## 2. KIẾN TRÚC HỆ THỐNG & CẤU TRÚC THƯ MỤC DỰ ÁN

### 2.1. Cấu trúc hiện tại

Thư mục `database/` chứa script và mẫu cấu hình JDBC. Xem mục 2.2 để biết thứ tự chạy. Mã Java nằm trong `backend/src/`, còn hai công cụ Python phục vụ benchmark nằm cùng nhau trong `backend/benchmark/`.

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
│   │   ├── service/            # Đăng nhập, đặt chỗ và tìm bãi
│   │   ├── dsa/                # Cấu trúc dữ liệu và tìm đường
│   │   ├── baselines/          # Thuật toán đối chứng
│   │   ├── benchmark/          # Đo hiệu năng Java
│   │   └── parkingbookingsystem/ # Swing và điểm vào ứng dụng
│   ├── tests/                  # Test DSA, luồng khách hàng và quản trị
│   └── benchmark/              # Sinh CSV và vẽ biểu đồ bằng Python
├── report/                     # Nội dung báo cáo và kịch bản demo
├── Screenshots/                # Minh chứng kiểm thử trước đây
├── Test_Cases.xlsx
├── Test_Results.xlsx
├── run.ps1                     # Build, test, demo và benchmark
└── README.md
```

### 2.2. Luồng chạy và dữ liệu sau nâng cấp

- Với MySQL 8.4, chạy `01 → 02 → 04 → 05 → 06 → 07 → 08 → 03` để tạo demo mới. Script `01` xóa database `ParkingBookingSystem` nếu đã tồn tại. Với database đang sử dụng, sao lưu rồi áp dụng các migration còn thiếu `06` và `08` theo thứ tự theo [hướng dẫn SQL](Parking-Booking-System/database/README.md).
- Từ `Parking-Booking-System`, sao chép `database/db.properties.example` thành `db.properties` và điền thông tin MySQL. Đặt Connector/J vào `lib/` rồi chạy `.\run.ps1 -Customer`. Đăng nhập bằng tài khoản đã cấp vai trò `ADMIN` để mở phân hệ quản trị. Dùng `.\run.ps1` để mở màn hình quản lý cũ.
- Luồng đặt chỗ đi từ `BookingsFrame` qua `BookingService`, `BookingDAO` và `DBConnection` tới MySQL. DAO khóa dòng ô đỗ, kiểm tra trùng và ghi booking trong cùng transaction JDBC. Khoảng đặt chỗ là `[StartTime, EndTime)`. Booking `PENDING` và `CONFIRMED` chiếm chỗ trong khoảng đó.
- `PARKINGBAY` dùng cặp khóa `(lot_id, bay_number)` và lưu thêm tầng, khu vực, khoảng cách tới lối ra và mã nút bản đồ. `VEHICLE_BAY_SIZE` quy định xe nào phù hợp với từng cỡ ô. `PARKING_MAP_NODE` và `PARKING_MAP_EDGE` biểu diễn sơ đồ có hướng.
- `USER.account_role` lưu vai trò tài khoản. `BookingPricing` tính giá theo biểu giá có hiệu lực. `PARKINGLOGS.BookingID` liên kết lượt gửi xe với booking khi có, phục vụ báo cáo và view `v_parking_overstay`.

### 2.3. Thứ tự bổ sung mã nguồn cho đồ án DSA

1. Bổ sung phần đọc nút/cạnh bản đồ và dữ liệu tương thích xe–ô đỗ từ schema nâng cấp.
2. Tạo `backend/src/dsa/` cho `CustomHashMap`, `BookingIntervalTree`, `SlotMinHeap`, `ParkingTrie` và `SortingAlgorithms`. Tạo `backend/src/baselines/NaiveOperations.java` để đối chứng.
3. Tích hợp với `BookingService`, bổ sung `AuthService` và `ParkingManagerService`, rồi mở rộng các màn hình Swing theo phân công ở Mục 4. Khi tích hợp chỉ mục trong bộ nhớ, cập nhật sau khi transaction MySQL commit thành công. Kiểm tra trùng trong transaction vẫn bảo vệ thao tác ghi đồng thời.
4. Bổ sung `backend/src/benchmark/PerformanceBenchmark.java`. Dùng cùng CSV từ `backend/benchmark/generate_benchmark_requests.py` cho baseline và DSA.

---

## 3. ĐẶC TẢ CÁC BÀI TOÁN CON & GIẢI PHÁP THUẬT TOÁN

Tất cả các cấu trúc dữ liệu trong package `dsa` đều được **tự cài đặt tường minh (from scratch)** bằng Java (không dùng `java.util.HashMap` hay `java.util.PriorityQueue` để thay thế hoàn toàn).

| Bài toán nghiệp vụ | Giải pháp Baseline (Đối chứng) | Giải pháp Tối ưu (DSA) | Độ phức tạp Thời gian (Tối ưu) |
| :--- | :--- | :--- | :--- |
| **1. Kiểm tra trùng lịch đặt chỗ** $[t_{start}, t_{end})$ | Duyệt tuyến tính danh sách vé đặt (`ArrayList`) – $O(K)$ | **BookingIntervalTree** (Cây tìm kiếm nhị phân khoảng) | $O(\log K + m)$ mỗi truy vấn |
| **2. Gợi ý chỗ đỗ tối ưu** (Gần lối ra & Đúng cỡ xe) | Duyệt toàn bộ $M$ ô đỗ để tìm khoảng cách nhỏ nhất – $O(M)$ | **SlotMinHeap** (Priority Queue) + **CustomHashMap** | Lấy ô tốt nhất $O(1)$, cập nhật $O(\log M)$ |
| **3. Tra cứu nhanh Biển số / Mã vé / Ô đỗ** | Duyệt vòng lặp `for` kiểm tra từng phần tử – $O(N)$ | **CustomHashMap** (Separate Chaining + Rehashing) | Trung bình $O(1)$, tệ nhất $O(N)$ |
| **4. Tìm kiếm bãi xe theo từ khóa gõ vào** | Duyệt chuỗi `contains()` trên toàn bộ danh sách – $O(N \cdot L)$ | **ParkingTrie** (Cây tiền tố Auto-complete) | $O(L)$ với $L$ là độ dài từ khóa |
| **5. Sắp xếp bãi xe & Lịch sử giao dịch** | `BubbleSort` / `SelectionSort` – $O(N^2)$ | **MergeSort** (Stable) & **QuickSort** (Median-of-3) | Trung bình $O(N \log N)$ |

*(Trong đó: $N$ = tổng số bản ghi/lượt đặt, $M$ = tổng số ô đỗ xe, $K$ = số lượt đặt của một ô đỗ, $m$ = số khoảng trùng lặp).*

### Chi tiết kỹ thuật các cấu trúc dữ liệu trọng tâm:
1. **`CustomHashMap<K, V>`:** Dùng mảng các danh sách liên kết (Separate Chaining) xử lý đụng độ, hàm băm đa thức cho chuỗi biển số/mã vé, tự động nhân đôi kích thước mảng (Rehashing) khi hệ số tải $\alpha > 0.75$.
2. **`SlotMinHeap`:** Mảng động biểu diễn cây nhị phân hoàn chỉnh, xếp hạng các ô trống tương thích theo ma trận `VEHICLE_BAY_SIZE` và khoảng cách tới lối ra (*Best-Fit & Nearest*). Cài đặt đầy đủ `insert()`, `extractMin()`, `heapifyUp()`, `heapifyDown()`.
3. **`BookingIntervalTree`:** Mỗi nút lưu khoảng thời gian `[low, high)` và giá trị `maxHigh` của cây con. Kiểm tra giao thoa khung giờ bằng điều kiện: `newStart < existing.high && existing.low < newEnd`.
4. **`ParkingTrie`:** Hỗ trợ tìm kiếm tiền tố (Prefix Search) theo tên bãi đỗ hoặc tên đường ngay khi người dùng gõ trên `JTextField` của Java Swing.
5. **`SortingAlgorithms`:** Cài đặt `MergeSort` (giữ tính ổn định cho lịch sử đặt vé) và `QuickSort` (tối ưu bộ nhớ tại chỗ cho danh sách bãi xe).

---

## 4. PHÂN CÔNG NHIỆM VỤ CHI TIẾT (HOÀNG & HUY)

Công việc được chia theo module độc lập để code song song trên GitHub mà không xung đột, đồng thời gắn kết chặt chẽ giữa phần **Lõi DSA**, **Giao diện Swing**, **Benchmark** và **Viết báo cáo**:

### 4.1. Nhiệm vụ của Hoàng (Lõi DSA Thời gian/Không gian, Database & Luồng User)
* **Database & Kết nối:**
  * Kiểm tra schema nâng cấp và dữ liệu demo theo thứ tự script ở Mục 2.2.
  * Dùng `DBConnection.java` và rà soát các lớp `model`, `UserDAO`, `ParkingLotDAO`, `ParkingBayDAO`, `BookingDAO` theo schema nâng cấp.
* **Lõi DSA & Baseline:**
  * Tự cài đặt `CustomHashMap.java`, `SlotMinHeap.java` và `BookingIntervalTree.java`.
  * Cài đặt các hàm đối chứng tuyến tính tương ứng trong `NaiveOperations.java`.
  * Xây dựng `BookingService.java` kết nối DAO với các cấu trúc DSA.
* **Giao diện Java Swing (Phân hệ Người dùng):**
  * Thiết kế màn hình Đăng nhập (`LoginFrame`) và Đăng ký (`RegisterFrame`).
  * Thiết kế `UserDashboardFrame`: Sơ đồ trực quan các ô đỗ (lưới nút bấm đổi màu: Xanh = Trống, Vàng = Đã đặt trước, Đỏ = Đang có xe, Viền sáng = Ô được Min-Heap gợi ý tối ưu), form đặt chỗ theo khung giờ và xem/hủy lịch sử đặt vé.
* **Thực nghiệm & Báo cáo:**
  * Viết phần benchmark cho `CustomHashMap`, `SlotMinHeap`, `BookingIntervalTree` trong `PerformanceBenchmark.java`.
  * Phụ trách viết **Chương 1, Chương 2 và phần thuật toán tương ứng ở Chương 3, Chương 4**.

### 4.2. Nhiệm vụ của Huy (Thuật toán Tìm kiếm/Sắp xếp, Luồng Admin & Stress Test)
* **Lõi DSA & Baseline:**
  * Tự cài đặt `ParkingTrie.java` (gợi ý tìm kiếm bãi đỗ theo từ khóa) và `SortingAlgorithms.java` (`MergeSort`, `QuickSort`).
  * Cài đặt thuật toán sắp xếp cơ bản ($O(N^2)$) trong `NaiveOperations.java` để đối chứng.
  * Xây dựng `ParkingManagerService.java` quản lý trạng thái bãi xe và tính phí tự động.
* **Giao diện Java Swing (Phân hệ Quản trị & Mô phỏng Benchmark):**
  * Thiết kế bộ giao diện chuẩn (`UITheme.java`: bảng màu, font chữ, custom `JTable` và `JButton`).
  * Xây dựng `AdminDashboardFrame` gồm các tab:
    * **Quản lý Bãi & Ô đỗ (`ManageSlotsPanel`):** Thêm/Sửa/Xóa/Bảo trì ô đỗ (CRUD đồng bộ MySQL và bộ nhớ DSA).
    * **Check-in / Check-out (`CheckInOutPanel`):** Nhập biển số xe/mã vé xác nhận xe vào/ra, tự động tính tiền theo thời gian thực tế.
    * **Thống kê & Benchmark (`StatisticsPanel`):** Bảng thống kê doanh thu (sắp xếp bằng `MergeSort`/`QuickSort`) và nút bấm chạy trực tiếp **Stress Test / Benchmark** ngay trên giao diện Swing.
* **Thực nghiệm & Báo cáo:**
  * Dùng `backend/benchmark/generate_benchmark_requests.py` để tạo dữ liệu giả lập ($1.000 \rightarrow 100.000$ bản ghi) và xuất biểu đồ so sánh hiệu năng.
  * Phụ trách viết **Chương 5, Chương 6, Chương 7**, viết `README.md` và tổng hợp định dạng cuốn báo cáo ~20 trang.

---

## 5. LỘ TRÌNH THỰC HIỆN CHI TIẾT (15 NGÀY)

### Giai đoạn 1: Khởi tạo dự án & Đồng bộ môi trường (Ngày 1 – Ngày 2)
* **Mục tiêu:** Cả 2 máy chạy thông kết nối Java – MySQL và làm việc mượt mà trên GitHub.
* **Công việc cụ thể:**
  * Tạo repository GitHub, cấu hình `.gitignore` (loại bỏ `bin/`, `.idea/`, `.vscode/`, file `.class`).
  * Quy ước nhánh Git: `main` (code ổn định), `dev` (tích hợp), `feat/hoang-dsa-user`, `feat/huy-admin-ui`.
  * Tạo database demo `ParkingBookingSystem` theo Mục 2.2. Script `07_dsa_demo.sql` bổ sung 3 bãi, 60 ô cùng dữ liệu bản đồ và biểu giá.
  * Cấu hình `db.properties` và chạy `parkingbookingsystem.ParkingBookingSystem` để kiểm tra kết nối JDBC.

### Giai đoạn 2: Cài đặt Thuật toán Lõi & Thuật toán Đối chứng (Ngày 3 – Ngày 6)
* **Mục tiêu:** Hoàn thiện 100% logic cấu trúc dữ liệu và unit-test độc lập trước khi gắn giao diện.
* **Công việc cụ thể:**
  * **Hoàng:** Hoàn thiện `CustomHashMap`, `SlotMinHeap`, `BookingIntervalTree` + hàm test trường hợp biên (đụng độ Hash, bãi đầy 100%, đặt trùng giờ sát nút).
  * **Huy:** Hoàn thiện `ParkingTrie`, `SortingAlgorithms`, `NaiveOperations` và dùng bộ sinh CSV hiện có để chuẩn bị dữ liệu benchmark.
  * Ghép nối tầng `DAO` với tầng `DSA` thông qua `BookingService` và `ParkingManagerService`.

### Giai đoạn 3: Lập trình Giao diện Java Swing & Tích hợp (Ngày 7 – Ngày 11)
* **Mục tiêu:** Giao diện trực quan hóa được hoạt động của thuật toán, không bị đơ màn hình (UI Freeze).
* **Công việc cụ thể:**
  * Dùng `SwingWorker` cho các tác vụ truy vấn MySQL và chạy Stress Test để giữ luồng Event Dispatch Thread (EDT) luôn mượt mà.
  * **Hoàng:** Hoàn thành luồng `Login` $\rightarrow$ `UserDashboard` (tìm bãi xe với Trie, gợi ý ô tốt nhất với Min-Heap, đặt chỗ kiểm tra trùng bằng Interval Tree).
  * **Huy:** Hoàn thành luồng `AdminDashboard` (CRUD ô đỗ, Check-in/Check-out tra cứu nhanh bằng HashMap, sắp xếp giao dịch và giao diện chạy Benchmark).
  * **Ngày 11:** Merge code vào nhánh `dev`, kiểm thử toàn bộ luồng nghiệp vụ khép kín.

### Giai đoạn 4: Thực nghiệm Đo lường Hiệu năng (Evaluation) (Ngày 12 – Ngày 13)
* **Mục tiêu:** Thu thập số liệu định lượng chính xác để chứng minh hiệu quả của DSA.
* **Kịch bản đo lường trong `PerformanceBenchmark.java`:**
  * Chạy thử nghiệm trên các mốc kích thước dữ liệu $N \in \{1.000, 5.000, 10.000, 50.000, 100.000\}$ bản ghi (chia thành 2 kịch bản: *Giờ thấp điểm* và *Giờ cao điểm*).
  * Dùng `System.nanoTime()` đo thời gian thực thi trung bình (sau 100 lần lặp) và `Runtime.getRuntime()` để ước lượng bộ nhớ cho 4 tác vụ:
    1. *Tra cứu biển số / mã vé:* `CustomHashMap` ($O(1)$) vs `ArrayList` duyệt tuyến tính ($O(N)$).
    2. *Tìm ô đỗ tối ưu (Best-Fit & Nearest):* `SlotMinHeap` ($O(\log M)$) vs duyệt tìm Min toàn mảng ($O(M)$).
    3. *Kiểm tra trùng lịch đặt chỗ:* `BookingIntervalTree` ($O(\log K)$) vs duyệt danh sách vé ($O(K)$).
    4. *Sắp xếp danh sách bãi xe/giao dịch:* `QuickSort` / `MergeSort` ($O(N \log N)$) vs `SelectionSort` ($O(N^2)$).
  * Xuất kết quả ra bảng số liệu (đơn vị `ms`) và vẽ biểu đồ đường/cột bằng Excel hoặc Python (`matplotlib`) để đưa vào báo cáo.

### Giai đoạn 5: Hoàn thiện Báo cáo Kỹ thuật (~20 trang) & Chéo hóa Vấn đáp (Ngày 14 – Ngày 15)
* **Mục tiêu:** Hoàn thiện tài liệu nộp bài chuẩn học thuật và đảm bảo cả 2 thành viên đều nắm vững toàn bộ đồ án.
* **Công việc cụ thể:**
  * Hoàn thiện cuốn báo cáo theo đúng đề cương 8 chương ở Mục 6 bên dưới.
  * Cập nhật file `README.md` sạch sẽ, chuyên nghiệp trên GitHub (hướng dẫn cài đặt JDK, thêm thư viện JDBC, chạy file `.sql`, tài khoản demo sau khi tích hợp luồng đăng nhập).
  * **Buổi chéo hóa kiến thức (bắt buộc):** Hoàng và Huy giải thích chéo code của nhau và tập trả lời các câu hỏi vấn đáp giả định.
  * Quay video demo chất lượng cao (3–5 phút) trình diễn toàn bộ luồng chạy và biểu đồ benchmark dự phòng cho buổi bảo vệ.

---

## 6. ĐỀ CƯƠNG CHI TIẾT BÁO CÁO KỸ THUẬT (~20 TRANG)

Cấu trúc báo cáo được thiết kế bám sát tiêu chuẩn học thuật của môn Cấu trúc dữ liệu & Giải thuật (không tính trang bìa, mục lục):

* **Chapter 1: Introduction and Problem Definition (~2 trang)**
  * 1.1. Bối cảnh thực tế và tính cấp thiết của hệ thống đặt chỗ đỗ xe thông minh.
  * 1.2. Phát biểu bài toán dưới góc độ khoa học máy tính (Inputs, Outputs, Constraints: kích thước xe, khung giờ, khoảng cách).
  * 1.3. Mục tiêu, phạm vi đồ án và bảng phân công nhiệm vụ chi tiết giữa **Hoàng** và **Huy**.
* **Chapter 2: Theoretical Background (~2.5 trang)**
  * 2.1. Cơ sở lý thuyết về Bảng băm (Hash Table, hàm băm, xử lý đụng độ Separate Chaining & Rehashing).
  * 2.2. Hàng đợi ưu tiên (Binary Min-Heap) và Cây tiền tố (Trie).
  * 2.3. Cây tìm kiếm nhị phân mở rộng – Interval Tree cho bài toán giao thoa khoảng thời gian.
  * 2.4. Lý thuyết các giải thuật sắp xếp chia để trị (`MergeSort`, `QuickSort`).
* **Chapter 3: System Architecture & Algorithm Design (~4.5 trang – Trọng tâm)**
  * 3.1. Kiến trúc tổng thể hệ thống (Sơ đồ tương tác giữa Java Swing – Tầng DSA In-Memory – MySQL Database & Mô hình dữ liệu quan hệ cốt lõi).
  * 3.2. Thiết kế phối hợp các cấu trúc dữ liệu cho các nghiệp vụ: *Kiểm tra trùng lịch, Gợi ý ô đỗ Best-Fit, Tra cứu Check-in/Check-out, Tìm kiếm bãi xe.*
  * 3.3. Trình bày **Mã giả (Pseudocode)** và **Ví dụ minh họa từng bước (Step-by-step trace)** cho các thao tác cốt lõi (`insertInterval`, `searchOverlap`, `extractMinSlot`, `rehash`).
* **Chapter 4: Complexity Analysis (~3 trang)**
  * 4.1. Phân tích độ phức tạp thời gian (Best-case, Average-case, Worst-case) cho từng cấu trúc dữ liệu.
  * 4.2. Phân tích độ phức tạp không gian (Space Complexity) theo số chỗ đỗ $M$ và số lượt đặt $N$.
  * 4.3. Bảng tổng hợp so sánh lý thuyết giữa giải pháp Baseline và giải pháp Đề xuất.
  * 4.4. Phân tích sự đánh đổi giữa bộ nhớ và tốc độ (Space-Time Trade-off của cơ chế In-Memory Caching).
* **Chapter 5: Implementation & GUI Visualization (~3 trang)**
  * 5.1. Môi trường phát triển (Java JDK 17+, Java Swing, MySQL JDBC) và cấu trúc tổ chức mã nguồn.
  * 5.2. Các kỹ thuật xử lý thực tế trong quá trình cài đặt (đồng bộ dữ liệu giữa MySQL và các cấu trúc DSA khi thêm/hủy lịch; dùng `SwingWorker` tránh treo giao diện).
  * 5.3. Giới thiệu các màn hình giao diện Java Swing trực quan hóa thuật toán (kèm ảnh chụp màn hình sắc nét, có chú thích).
* **Chapter 6: Experiments and Evaluation (~3.5 trang)**
  * 6.1. Cấu hình máy tính thử nghiệm và mô tả các bộ dữ liệu test ($N = 1.000 \rightarrow 100.000$ bản ghi, kịch bản giờ cao điểm/thấp điểm).
  * 6.2. Kiểm thử tính đúng đắn (Correctness Testing) và xử lý các trường hợp biên (Edge Cases).
  * 6.3. **Kết quả thực nghiệm (Benchmarking):** Bảng số liệu đo thời gian chạy (ms), mức tiêu thụ RAM và biểu đồ trực quan so sánh giữa Baseline và DSA.
  * 6.4. Phân tích, lý giải sự tương đồng/chênh lệch giữa kết quả thực nghiệm và lý thuyết Big-O.
* **Chapter 7: Discussion and Conclusion (~1.5 trang)**
  * 7.1. Tổng kết các kết quả đạt được.
  * 7.2. Hạn chế hiện tại (ví dụ: `BookingIntervalTree` chưa tự cân bằng hoàn hảo như Red-Black Tree trong trường hợp dữ liệu đầu vào đã sắp xếp sẵn; bài toán xử lý đồng thời đa người dùng).
  * 7.3. Hướng phát triển mở rộng trong tương lai.
* **Chapter 8: References**
  * Trích dẫn giáo trình chuẩn (CLRS – *Introduction to Algorithms*) và các tài liệu tham khảo liên quan.

---

## 7. CHECKLIST KIỂM TRA TRƯỚC KHI NỘP BÀI & VẤN ĐÁP

- [ ] Code Java biên dịch sạch sẽ, không lỗi, không còn cảnh báo nghiêm trọng, có comment giải thích rõ ràng ở từng hàm trong package `dsa`.
- [ ] Tất cả các cấu trúc dữ liệu (`CustomHashMap`, `SlotMinHeap`, `BookingIntervalTree`, `ParkingTrie`) đều được tự cài đặt từ đầu chứ không gọi thư viện `java.util` có sẵn.
- [ ] Giao diện Java Swing hiển thị đầy đủ, không lỗi font tiếng Việt UTF-8, trực quan hóa rõ ràng vị trí ô đỗ và bảng chạy Benchmark.
- [ ] Dữ liệu thao tác trên Swing được lưu đồng bộ xuống MySQL (tắt ứng dụng mở lại vẫn giữ nguyên lịch sử đặt chỗ).
- [ ] Cả **Hoàng** và **Huy** đều đã đọc hiểu code của nhau và chuẩn bị sẵn câu trả lời cho các câu hỏi vấn đáp trọng tâm:
  * *"Kiểm tra bằng `BookingIntervalTree` hỗ trợ thao tác nào, và vì sao DAO vẫn kiểm tra trùng trong transaction khi ghi booking?"*
  * *"Trong `BookingIntervalTree`, nếu dữ liệu đặt chỗ được chèn theo thứ tự thời gian tăng dần thì cây có bị suy biến thành danh sách liên kết $O(N)$ không? Hướng khắc phục là gì?"*
  * *"Hàm băm trong `CustomHashMap` xử lý đụng độ như thế nào và tại sao chọn ngưỡng hệ số tải $\alpha = 0.75$ để Rehash?"*
  * *"Khi người dùng hủy một vé đặt chỗ, nhóm cập nhật đồng bộ lại `BookingIntervalTree`, `SlotMinHeap` và MySQL theo thứ tự nào để đảm bảo toàn vẹn dữ liệu?"*
