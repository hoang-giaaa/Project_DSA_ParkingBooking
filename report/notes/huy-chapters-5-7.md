# Báo cáo DSA — Chương 5–7

## Chương 5 — Cài đặt hệ thống

### 5.1. Môi trường và cấu trúc mã nguồn

Ứng dụng dùng Java 17 trở lên, Swing, JDBC Connector/J 8.4.0 và MySQL. Mã Java nằm trong `backend/src`. `parkingbookingsystem` chứa điểm vào ứng dụng và các màn hình. `service` xử lý yêu cầu nghiệp vụ. `dao` chịu trách nhiệm truy vấn MySQL và giao dịch. `dsa` và `baselines` chứa thuật toán dùng chung. Hai công cụ Python tạo dữ liệu và vẽ biểu đồ nằm trong `backend/benchmark`.

### 5.2. Giao dịch và đồng bộ

Thêm và sửa lịch đặt khóa ô trước khi kiểm tra trùng. Check-in kiểm tra trạng thái ô, cỡ xe, biển số và lịch đặt trong giao dịch. Xe không có booking không được vào ô còn lịch đặt hiện tại hoặc sắp tới. Giao dịch lưu mã vé và mã ô cùng lúc với cập nhật trạng thái. Check-out dựng chỉ mục biển số và vé từ các lượt mở, sau đó khóa và kiểm tra lại ô lẫn vé trước khi tính phí theo biểu giá và ghi kết quả. Việc lập chỉ mục theo yêu cầu cho phép các phiên ứng dụng cùng đọc trạng thái MySQL mới nhất. Bảng quản trị tải lại dữ liệu sau mỗi thao tác. Các truy vấn, sắp xếp doanh thu và benchmark chạy qua `SwingWorker`. Việc cập nhật Swing trở về luồng sự kiện.

### 5.3. Các màn hình

Màn hình đăng nhập phân luồng dựa trên vai trò của tài khoản. Khách chọn bãi và xe, nhập thời gian, xem bản đồ và lịch sử. Quản trị xem trạng thái ô, chỉnh kích cỡ và loại, chuyển bảo trì, nhận xe, trả xe và thống kê phí. Tab doanh thu cho phép chọn MergeSort hoặc QuickSort và chạy benchmark. Luồng từng màn hình và cách cấp quyền demo được mô tả trong [README ứng dụng](../../docs/setup.md).

![Màn hình quản lý ô đỗ](../screenshots/01-o-do.png)
*Hình 5.1. Ô đỗ có mã ghép bãi và ô. Các thao tác sửa và bảo trì áp dụng cho dòng đang chọn.*

![Màn hình xe vào và xe ra](../screenshots/02-xe-vao-ra.png)
*Hình 5.2. Nhân viên có thể dùng booking đang hiệu lực khi nhận xe và mã vé hoặc biển số khi trả xe.*

![Thống kê phí và nút Benchmark](../screenshots/03-doanh-thu.png)
*Hình 5.3. Bảng hiển thị các lượt đã tính phí và phương pháp sắp xếp hiện tại. Nút benchmark khởi chạy hai tải tổng hợp.*

## Chương 6 — Thực nghiệm và đánh giá

### 6.1. Thiết lập

Môi trường đo là Windows trên Intel Core i7-10750H, JDK 25 biên dịch đích Java 17 và Python 3.14. Dữ liệu dùng hai CSV tổng hợp, cùng seed 42, với N bằng 1.000, 5.000, 10.000, 50.000 và 100.000. Kịch bản thấp điểm phân tán yêu cầu trên 60 ô trong 30 ngày. Kịch bản cao điểm dồn khoảng 80% yêu cầu vào 5 ô trong 3 giờ. Mã Java đối chiếu kết quả giữa hai phương án trước khi đo, lưu thời gian tính theo ms mỗi thao tác và ghi chênh lệch bộ nhớ JVM. Báo cáo tách chi phí dựng chỉ mục khỏi thời gian truy vấn.

### 6.2. Kiểm thử tính đúng

Các bộ `PhaseTwoTests` và `PhaseThreeTests` đối chiếu thuật toán và kiểm tra tìm đường. `AdminFlowTests` kiểm tra đăng nhập quản trị, CRUD, bảo trì, xe có booking hiện hành, khóa hủy khi đã vào, check-out qua một service mới, cập nhật phí và tính nhất quán giữa hai thuật toán sắp xếp. `CustomerFlowTests` kiểm tra đăng ký, đặt trùng, hủy theo đúng tài khoản và tương tác Swing. Hai bộ kiểm thử nghiệp vụ chạy trên MySQL demo 26.10 với Connector/J 8.4.0. Cả hai bộ cùng các bài DSA và tìm đường đều qua. Các tệp SQL chạy theo thứ tự từ schema đến báo cáo, gồm migration 08.

| Nhóm | Ca kiểm tra | Kết quả |
| --- | --- | --- |
| Quản trị | Đăng ký, cấp vai trò, đăng nhập Swing và tải tab | Đúng vai trò và có dữ liệu bảng |
| Ô đỗ | Thêm, sửa, xóa ô chưa dùng, chặn nhận xe vào ô bảo trì, chặn xóa ô có xe | MySQL giữ trạng thái hợp lệ |
| Xe vào | Chặn lượt đi thẳng khi ô đã được giữ, nhận theo booking và chặn hủy khi xe đã vào | Mã vé và liên kết booking được lưu |
| Xe ra | Trả theo mã vé từ service mới, chặn trả lặp, nhận và trả xe đi thẳng theo biển số | Bản ghi lưu phí và ô được giải phóng |
| Bảng doanh thu | MergeSort và QuickSort sắp theo phí giảm dần rồi mã vé | Cùng thứ tự và có khoản phí đã lưu |
| Khách hàng | Tranh chấp đặt cùng ô, bảo vệ lịch sử theo tài khoản và thao tác Swing | Một yêu cầu thắng khi trùng lịch, hủy đúng tài khoản |

### 6.3. Dữ liêu đo

[Kết quả gốc của Huy](../benchmark/huy-original) gồm dữ liệu sắp xếp, Trie và stress test của ứng dụng độc lập. Sáu [CSV đầu vào của stress test](../benchmark/huy-original/datasets) lưu các bộ từ 1.000 đến 100.000 ô dùng trong lần đo gốc. Benchmark tích hợp theo hai kịch bản được chạy từ README để so sánh trên cùng dữ liệu đầu vào. Bộ số đo báo cáo theo trung bình và trung vị, với bộ nhớ tính theo chênh lệch heap JVM tại thời điểm đo.

[CSV của bản tích hợp](../benchmark/results.csv) ghi 90 dòng cho hai kịch bản. Bảng dưới trình bày các phép đo ở N = 100.000. Dấu gạch ngang chỉ trường không áp dụng. Các cột thời gian và mức chênh lệch heap cho mọi mốc nằm trong CSV. Chế độ mặc định bỏ qua SelectionSort tại 50.000 và 100.000. Chế độ đầy đủ có thể chạy bằng tham số `-FullSort`.

| Kịch bản | Thuật toán | Trung vị (ms) | Dựng chỉ mục (ms) | Δ heap khi dựng (byte) |
| --- | --- | --- | --- | --- |
| Thấp điểm | Duyệt biển số | 1.46982 | — | — |
| Thấp điểm | CustomHashMap | 0.0002625 | 18.7896 | 6.09144e+06 |
| Thấp điểm | Duyệt lịch theo ô | 0.0195531 | 9.4235 | 1.04858e+06 |
| Thấp điểm | BookingIntervalTree | 0.00130313 | 138.495 | 3.14573e+06 |
| Thấp điểm | Duyệt tìm min | 1.40485 | — | — |
| Thấp điểm | SlotMinHeap | 0.00101875 | 14.7692 | 400016 |
| Thấp điểm | MergeSort | 96.6397 | — | — |
| Thấp điểm | QuickSort | 113.138 | — | — |
| Cao điểm | Duyệt biển số | 2.36181 | — | — |
| Cao điểm | CustomHashMap | 0.00028125 | 21.9754 | 5.53989e+06 |
| Cao điểm | Duyệt lịch theo ô | 0.2016 | 13.3437 | 2.09715e+06 |
| Cao điểm | BookingIntervalTree | 0.00099375 | 130.39 | 3.14573e+06 |
| Cao điểm | Duyệt tìm min | 1.8342 | — | — |
| Cao điểm | SlotMinHeap | 0.00131562 | 13.269 | 0 |
| Cao điểm | MergeSort | 190.337 | — | — |
| Cao điểm | QuickSort | 283.255 | — | — |

![Biểu đồ benchmark giờ thấp điểm](../benchmark/benchmark-off-peak.png)
*Hình 6.1. Thời gian trung vị theo số yêu cầu ở kịch bản thấp điểm. Trục thời gian dùng thang logarit.*

![Biểu đồ benchmark giờ cao điểm](../benchmark/benchmark-peak.png)
*Hình 6.2. Thời gian trung vị theo số yêu cầu ở kịch bản cao điểm. Các mốc SelectionSort chưa đo được để trống.*

### 6.4. Diễn giải

Hash map có thời gian tra cứu trung bình hằng số sau khi dựng chỉ mục. Với luồng check-out thực tế, tổng chi phí còn bao gồm đọc lượt mở từ MySQL và dựng chỉ mục tuyến tính. Heap có chi phí dựng tuyến tính và chi phí lấy rồi đưa phần tử ưu tiên trở lại theo logarit. Lợi thế của interval tree phụ thuộc lượng lịch giao nhau và mức độ tập trung vào một ô. SelectionSort thực hiện bậc hai số lượt so sánh. MergeSort dùng mảng đệm, còn QuickSort xử lý tại chỗ với ngăn xếp đệ quy. Bộ nhớ đo ở cấp JVM dao động theo cấp phát và garbage collection.

## Chương 7 — Kết luận và hướng phát triển

Hệ thống tích hợp tìm bãi theo tiền tố, gợi ý ô theo lịch và kích thước, tìm đường trong bãi, quản lý ô, lập vé và thống kê phí. Mã vé lưu tại MySQL cho phép trả xe qua phiên ứng dụng khác. Hai luồng dùng chung cơ sở dữ liệu, mô hình và bộ thuật toán.

Lượt cũ thiếu mã ô cần đối chiếu với hồ sơ trước khi bổ sung. Giá cần bao phủ thời gian gửi. Thống kê cộng các khoản phí đã chốt khi xe rời bãi. Hướng phát triển gồm đối soát thanh toán, dự báo thời gian sử dụng cho xe đến trực tiếp, đo độ trễ toàn luồng dưới tải đồng thời và kiểm tra biến động số liệu qua nhiều lần chạy benchmark độc lập.
