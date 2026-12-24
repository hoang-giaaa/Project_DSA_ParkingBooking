# Hệ thống đặt chỗ đỗ xe — Phần Hoàng

Phần này trình bày bài toán đặt chỗ theo khung giờ, ba cấu trúc dữ liệu do Hoàng phụ trách và cách đưa chúng vào luồng khách hàng. Thiết kế dùng bảng băm để tìm lịch của từng ô, cây khoảng để phát hiện giao nhau và min-heap để chọn ứng viên tốt nhất. Kiểm thử và benchmark tập trung vào tính đúng của kết quả trước khi đánh giá tốc độ.

## Chương 1 — Bối cảnh và phát biểu bài toán

### 1.1 Đặt ô đỗ trước theo khung giờ

Một ô đỗ có thể tiếp nhận nhiều lượt trong ngày, miễn là các khoảng đặt chỗ đang hiệu lực không giao nhau. Ví dụ, khách đã đặt ô A từ 09:00 đến 10:00 thì khách tiếp theo có thể đặt chính ô này từ 10:00 đến 11:00. Việc chỉ lưu một trạng thái trống hoặc bận sẽ bỏ qua thông tin này. Trạng thái vận hành của ô và lịch đặt chỗ theo giờ phục vụ hai câu hỏi khác nhau.

Mỗi bãi có nhiều ô với kích thước và khoảng cách tới lối ra khác nhau. Nếu hai ô đều còn trống, hệ thống ưu tiên cỡ ô phù hợp hơn với xe. Khi cùng hạng tương thích, ô gần lối ra hơn được chọn trước. Khi khoảng cách chưa có, ô có khoảng cách đã biết đứng trước ô chưa có dữ liệu trong cùng hạng. Mã ô giúp quyết định nhất quán khi các tiêu chí trước bằng nhau.

### 1.2 Đầu vào, đầu ra và ràng buộc

| Thành phần | Nội dung |
| --- | --- |
| Yêu cầu | Khách hàng, xe thuộc tài khoản, bãi, giờ bắt đầu và giờ kết thúc |
| Ô đỗ | Bãi, mã ô, cỡ ô, trạng thái vận hành và khoảng cách tới lối ra |
| Lịch | Vé ở trạng thái `PENDING` hoặc `CONFIRMED` được dùng để chặn khoảng giờ |
| Kết quả gợi ý | Một ô đứng đầu theo hạng tương thích, khoảng cách và mã ô, hoặc kết quả rỗng |
| Kết quả đặt chỗ | Mã booking và giá sau khi kiểm tra quyền sở hữu xe, lịch trùng và biểu giá trong transaction |

Với yêu cầu `[s, e)` và lịch đã có `[a, b)`, hai khoảng giao nhau khi `s < b` và `a < e`. Điều kiện `s < e` loại bỏ khoảng rỗng và khoảng đảo ngược. Biên kết thúc mở giúp các lượt liên tiếp dùng chung mốc thời gian. Ô bảo trì được loại khỏi danh sách có thể đặt. Một ô đang có xe ở thời điểm xem vẫn có thể xuất hiện trong gợi ý cho khung giờ khác nếu lịch đặt và điều kiện vận hành cho phép.

### 1.3 Phạm vi thực hiện

Phần Hoàng gồm kiểm tra schema và dữ liệu demo, xây dựng ba cấu trúc dữ liệu, thuật toán đối chứng, luồng khách hàng và benchmark tương ứng. Luồng khách hàng gồm đăng ký, đăng nhập, thêm xe, tìm bãi, xem sơ đồ theo khung giờ, đặt ô, xem và hủy lịch cá nhân. Các nội dung quản trị, sắp xếp và tìm kiếm tiền tố được phối hợp với phần Huy theo kế hoạch nhóm.

## Chương 2 — Cơ sở lý thuyết

### 2.1 Bảng băm với separate chaining

Bảng băm dùng giá trị hash của khóa để chọn một bucket. Hai khóa có thể rơi vào cùng bucket, nên mỗi bucket giữ một danh sách liên kết. Khi tra cứu, hàm băm giúp thu hẹp vùng tìm kiếm và phép so sánh khóa xác định đúng phần tử. Rehash cấp mảng lớn hơn và đưa từng phần tử vào lại bucket tương ứng với sức chứa mới.

Hệ số tải là số phần tử chia cho số bucket. Khi một khóa mới có thể làm hệ số tải vượt 0,75, `CustomHashMap` tăng gấp đôi số bucket. Thao tác thêm một khóa đã có chỉ cập nhật giá trị. Giới hạn hệ số tải giúp kiểm soát độ dài chuỗi trong trường hợp hàm băm phân bố tốt. Nhiều khóa cùng hash vẫn có thể tạo chuỗi dài.

### 2.2 Min-heap và thứ tự ưu tiên

Min-heap biểu diễn cây nhị phân hoàn chỉnh bằng mảng. Với chỉ số `i`, hai con nằm ở `2i + 1` và `2i + 2`, nếu các vị trí đó thuộc mảng. Mỗi nút có độ ưu tiên ít nhất bằng hai nút con theo bộ so sánh. Vì vậy, phương án tốt nhất nằm ở gốc.

Khi thêm phần tử vào cuối mảng, chỉ có đường từ vị trí mới lên gốc có thể vi phạm tính chất heap. Khi lấy gốc, đưa phần tử cuối lên đầu và đẩy xuống theo nhánh con có ưu tiên cao hơn. Khi tất cả ứng viên đã có sẵn, có thể xây heap từ nút cha cuối cùng trở về gốc. Đa số nút nằm gần lá nên tổng chi phí xây từ dưới lên là tuyến tính.

### 2.3 Cây khoảng và cân bằng AVL

Cây khoảng xếp nút theo giờ bắt đầu, rồi theo mã lượt đặt và giờ kết thúc để xử lý nhiều khoảng cùng điểm đầu. Một trường bổ sung `maxEnd` lưu giờ kết thúc lớn nhất trong cả cây con tại nút đó. Nếu `maxEnd <= s` thì mọi khoảng trong cây con kết thúc trước hoặc đúng lúc yêu cầu mới bắt đầu. Do đó có thể bỏ qua toàn bộ cây con.

AVL giới hạn chênh lệch chiều cao của hai cây con. Sau khi chèn, các phép quay sửa cấu trúc khi độ chênh vượt một. Mỗi lần quay phải tính lại chiều cao và `maxEnd` ở các nút đổi con. Với lịch được chèn theo thứ tự thời gian, cân bằng AVL giữ chiều cao theo logarit.

### 2.4 Thuật toán đối chứng

Ba phương án đối chứng lần lượt duyệt danh sách để tra khóa, duyệt lịch đang giữ chỗ của đúng ô để trả lời giao nhau và duyệt danh sách ứng viên để tìm phần tử nhỏ nhất. Chúng dùng cùng tiêu chí, chia bãi và ô giống thử nghiệm tối ưu. Chương 4 tách chi phí chuẩn bị dữ liệu khỏi chi phí truy vấn để không gộp hai công việc vào cùng một số đo.

## Chương 3 — Thiết kế thuật toán và luồng đặt chỗ

### 3.1 Phân lớp và trách nhiệm

Màn hình khách hàng gửi bãi, xe và hai mốc thời gian qua `BookingService`. Các DAO đọc tình trạng ô, hạng tương thích và lịch từ MySQL. Service tạo chỉ mục lịch trong bộ nhớ cho yêu cầu hiện tại, tính gợi ý rồi trả kết quả để giao diện tô màu. Các lớp thuật toán cũng có thể được gọi trong kiểm thử độc lập và từ một lớp API sau này.

Khi khách xác nhận đặt, JDBC khóa dòng ô rồi đọc lại lịch trùng, kiểm tra xe, tính giá và ghi booking trong một transaction. Nếu hai khách cùng thấy một ô trống, kiểm tra lần cuối giúp chỉ một yêu cầu giao nhau được ghi. Khi hủy, transaction chỉ cập nhật lượt thuộc tài khoản và đang ở trạng thái cho phép. Lý do hủy được lưu trong cùng transaction. Lần xem tiếp theo đọc lịch mới, vì chỉ mục gợi ý có vòng đời theo yêu cầu.

### 3.2 Xây chỉ mục và chọn ô

```text
gợi_ý(bãi, xe, bắt_đầu, kết_thúc)
    đọc hạng tương thích của xe theo từng ô trong bãi
    đọc các lịch đang giữ chỗ của bãi
    với mỗi lịch
        tra cây khoảng bằng mã ô
        tạo cây nếu ô chưa có lịch trong chỉ mục
        chèn lịch vào cây
    với mỗi ô trong bãi
        tính giao nhau bằng cây của ô, nếu cây tồn tại
        nếu ô phù hợp, không bảo trì và không trùng giờ
            thêm ô vào danh sách ứng viên
    dựng min-heap từ danh sách
    trả sơ đồ trạng thái và phần tử gốc của heap nếu có
```

Ví dụ, xe có thể dùng ô A hạng 1 cách lối ra 24 m, ô B hạng 1 cách 12 m và ô C hạng 2 cách 4 m. A đang giữ chỗ trong `[09:00, 10:00)`. Yêu cầu `[09:30, 10:30)` loại A. B được ưu tiên hơn C vì hạng tương thích được so trước khoảng cách. Yêu cầu bắt đầu đúng 10:00 sẽ không bị lịch cũ của A chặn.

### 3.3 Kiểm tra giao nhau và cắt nhánh

```text
có_trùng(nút, s, e, vé_bỏ_qua)
    nếu nút rỗng hoặc nút.maxEnd <= s
        trả sai
    nếu nút giữ vé khác vé_bỏ_qua và nút.start < e và s < nút.end
        trả đúng
    nếu cây trái có trùng
        trả đúng
    nếu nút.start >= e
        trả sai
    trả kết quả kiểm tra cây phải
```

Trong nhánh phải, các giờ bắt đầu lớn hơn hoặc bằng giờ bắt đầu của nút hiện tại. Khi `nút.start >= e`, tất cả các khoảng trong nhánh đó bắt đầu quá muộn. Ví dụ, với yêu cầu `[10:00, 11:00)`, một cây con trái có `maxEnd = 10:00` được bỏ qua ngay. Quy tắc này dựa trực tiếp vào biên phải mở.

### 3.4 Rehash và lấy ứng viên đầu tiên

Giả sử hai chuỗi `Aa` và `BB` có cùng hash. Chúng cùng nằm trong một chuỗi nhưng vẫn được tìm đúng nhờ so sánh khóa. Khi số bucket tăng từ 16 lên 32, mỗi phần tử được đưa vào vị trí tính theo kích thước mới. Hai khóa trên vẫn có thể va chạm, nhưng kết quả tra cứu không đổi.

Giả sử heap có gốc là B và các ứng viên còn lại có ưu tiên thấp hơn. `extractMin` trả B, đưa ứng viên cuối lên gốc và so với con có ưu tiên cao hơn. Sau mỗi lần đổi chỗ, chỉ cần xét tiếp ở vị trí mới của phần tử vừa được đẩy xuống. Trên màn hình, service chỉ cần xem gốc vì việc nhận ô chính thức diễn ra trong transaction.

## Chương 4 — Độ phức tạp và đánh đổi

Dùng `N` cho số khóa, `B` cho số ô đọc ở một bãi, `K` cho số lịch của một ô, `R` cho số lịch của cả bãi và `M` cho số ứng viên còn trống. Bảng sau tính thao tác trong bộ nhớ.

| Thao tác | Đối chứng | Phương án dùng cấu trúc dữ liệu |
| --- | --- | --- |
| Tra khóa | Tốt nhất `O(1)`, xấu nhất `O(N)` | Kỳ vọng `O(1)` khi hash phân bố tốt, xấu nhất `O(N)` |
| Thêm khóa | `O(1)` khấu hao khi chỉ nối vào danh sách | `O(1)` khấu hao kỳ vọng, một lần rehash có thể tốn `O(N)` |
| Kiểm tra giao nhau | Tốt nhất `O(1)`, xấu nhất `O(K)` | Có thể dừng tại nút đầu hoặc cắt nhánh bằng hai biên. Cận trên bảo thủ là `O(K)` theo số nút thăm |
| Chèn khoảng | `O(1)` khấu hao khi nối cuối | `O(log K)` với AVL |
| Chọn ô tốt nhất | `O(M)` | Xây heap `O(M)`, xem gốc `O(1)`, lấy gốc `O(log M)` |

Đối với một bảng băm thông thường, thời gian kỳ vọng tính theo số phần tử duyệt trong bucket. Nếu tính cả chi phí hash và so sánh một chuỗi dài, cần tính thêm độ dài khóa. Bảng băm và danh sách dùng bộ nhớ tuyến tính theo số khóa. Cây khoảng lưu thêm chiều cao và `maxEnd` ở mỗi nút, nên tốn `O(K)` bộ nhớ cho một ô. Heap chiếm `O(M)` cho mảng ứng viên.

Một lần tương tác trong ứng dụng gồm đọc MySQL, dựng các cây cho `R` lịch, duyệt `B` ô và xây heap. Nếu `Kmax` là số lịch lớn nhất của một ô, việc chèn toàn bộ lịch có cận trên `O(R log(Kmax + 1))`. Số nút duyệt trong các truy vấn cây phụ thuộc lượng lịch từng ô. Việc sắp thứ tự hiển thị sơ đồ còn tốn `O(B log B)`. Mốc `O(1)` khi xem gốc heap chỉ áp dụng sau khi đã có tập ứng viên và đã xây heap. Nếu cần đúng một lần chọn ô trên tập vừa tạo, tìm min tuyến tính và xây heap đều có chi phí tuyến tính. Heap có thêm lợi thế khi lấy nhiều ứng viên hoặc cập nhật danh sách trong bộ nhớ.

### 4.1 Minh họa từ kết quả đo

Ở bộ dữ liệu cao điểm 100.000 yêu cầu, số đo trung vị trong lần chạy trên máy phát triển là 0,190 ms cho duyệt lịch cùng ô và 0,00109 ms cho truy vấn cây khoảng. Hash map và heap cũng có thời gian mỗi thao tác thấp hơn duyệt tuyến tính trên bộ dữ liệu này. Đây là phép đo thuật toán trong bộ nhớ. CSV có cột riêng cho thời gian dựng chỉ mục, còn chênh lệch heap của JVM chỉ dùng để tham khảo vì có thể chịu ảnh hưởng của thu gom rác.

Benchmark dùng các mốc 1.000, 5.000, 10.000, 50.000 và 100.000, với hai kịch bản dùng seed 42. Để tái tạo CSV, chạy `./run.ps1 -Benchmark` trong thư mục dự án. Lần chạy đo riêng 100 vòng cho mỗi tác vụ tra cứu, kiểm tra lịch và chọn ô. Chi tiết chế độ sắp xếp và vẽ biểu đồ được ghi trong README.

## Kịch bản demo và ôn vấn đáp

Dùng MySQL demo đã nạp đủ script và chạy `./run.ps1 -Customer`. Chọn **ngày sau ngày nạp dữ liệu mẫu** để khớp lịch đặt chỗ được sinh bởi script 07.

| Thời lượng | Thao tác | Nội dung trình bày |
| --- | --- | --- |
| 0:00–0:55 | Tạo tài khoản, đăng nhập, thêm xe loại CAR | Xe và lịch sử thuộc tài khoản. Thao tác JDBC chạy qua `SwingWorker`. |
| 0:55–1:45 | Tìm DSA Riverside, chọn 09:00–10:00 rồi xem sơ đồ | Seed đã giữ toàn bộ 20 ô. Interval Tree xác định lịch trùng theo khoảng nửa mở. |
| 1:45–2:50 | Tìm DSA Central, xem gợi ý, đặt ô rồi mở lịch sử và hủy | Min-heap xếp theo hạng tương thích rồi khoảng cách. Transaction xác nhận lượt đặt và ghi thao tác hủy. |
| 2:50–3:40 | Mở biểu đồ benchmark giờ cao điểm | So sánh thời gian cho từng tác vụ. Chi phí dựng chỉ mục được đo riêng. |
| 3:40–4:10 | Mở `./run.ps1 -Demo`, chạy ô A | A* và Dijkstra có cùng chi phí trên bản đồ mẫu. Thanh bước cho thấy thứ tự duyệt. |

### Câu hỏi để tập với Huy

1. **Vì sao hai lịch gặp nhau đúng 10:00 vẫn hợp lệ?** Khoảng `[09:00, 10:00)` không chứa mốc 10:00. Điều kiện chồng lấn dùng hai bất đẳng thức nghiêm ngặt.
2. **Vì sao dùng cả Interval Tree và transaction?** Cây trả lời trên dữ liệu vừa đọc. Hai lượt cùng xem có thể thấy cùng một ô trống. Transaction khóa dòng ô và kiểm tra lại trước khi ghi.
3. **Nếu toàn bộ lịch được chèn theo giờ tăng dần thì sao?** AVL quay khi hai cây con lệch chiều cao quá một. Sau mỗi lần quay, chương trình cập nhật lại `maxEnd`.
4. **Nếu hai biển số có cùng hash thì sao?** Chúng có thể nằm chung bucket. Tra cứu so sánh khóa thật trong chuỗi. Tăng số bucket giảm mức tải trung bình khi hash phân bố tốt.
5. **Khi nào duyệt tìm min là đủ?** Nếu chỉ cần chọn một ô và danh sách vừa tạo, duyệt và dựng heap đều tốn tuyến tính. Heap thuận tiện khi giữ tập ứng viên để chọn tiếp hoặc cập nhật.
6. **Vì sao kết quả benchmark khác thời gian trên giao diện?** Benchmark đo thao tác trong bộ nhớ, còn giao diện cần đọc JDBC, dựng chỉ mục và vẽ các trạng thái. Ba phần này có chi phí riêng.
7. **Khi nào A* gần giống Dijkstra?** Khi cạnh rẻ vượt nhiều ô buộc hệ số Manhattan về 0, A* dùng cùng thứ tự ưu tiên theo chi phí thực như Dijkstra.

## Tài liệu tham khảo

- Thomas H. Cormen, Charles E. Leiserson, Ronald L. Rivest và Clifford Stein, *Introduction to Algorithms*, ấn bản thứ tư, MIT Press, 2022. [Trang sách của MIT Press](https://mitpress.mit.edu/9780262046305/introduction-to-algorithms/)
- Thiết kế và cách chạy của dự án. [README](../../docs/setup.md)
