# Mã đi kèm giáo trình "Phát triển ứng dụng phía máy chủ"

Dự án Spring Boot chứa các đoạn mã trong sách, kiểm thử cho từng đoạn và mã của các thực nghiệm.

| Thư mục | Nội dung |
|---|---|
| `src/ma_sach` | Mã trích nguyên văn từ sách, do `lay_ma.py` tạo; không sửa tay |
| `src/main`, `src/test` | Phần nền để mã trong sách chạy được và kiểm thử |
| `thuc_nghiem` | Mã của các khung thực nghiệm trong sách |

Cần JDK 25, Maven và Docker. Chạy kiểm thử: `mvn test`. Đã chạy ngày 31/12/2026 trên Linux với Spring Boot 4.2.1 và PostgreSQL 18.

Trên Windows đặt múi giờ Việt Nam, Java dùng tên cũ `Asia/Saigon` và image `postgres:18` từ chối kết nối với lỗi `invalid value for parameter "TimeZone"`. `pom.xml` đã đặt múi giờ cho kiểm thử. Khi tự chạy ứng dụng, thêm `-Duser.timezone=Asia/Ho_Chi_Minh` vào lệnh `java`.

Trên Windows đặt múi giờ Việt Nam, Java dùng tên múi giờ cũ `Asia/Saigon` và PostgreSQL trong image `postgres:18` từ chối kết nối với lỗi `invalid value for parameter "TimeZone": "Asia/Saigon"`. Thêm `-Duser.timezone=Asia/Ho_Chi_Minh` khi chạy: `java -Duser.timezone=Asia/Ho_Chi_Minh -jar target/cua-hang-1.0.0.jar`; với Maven, đặt biến môi trường `JAVA_TOOL_OPTIONS=-Duser.timezone=Asia/Ho_Chi_Minh`.

## Thực nghiệm

Kết quả là các dòng bắt đầu bằng `KQ`. Khi ghi số liệu, ghi kèm máy đo, ngày đo và phiên bản phần mềm.

| Chương | Lệnh | Cần thêm |
|---|---|---|
| 1 | `python thuc_nghiem/chuong_1/ket_noi.py https://api.github.com/ http://localhost:8080/api/chao` | curl; ứng dụng cục bộ nếu đo địa chỉ thứ hai |
| 2 | `mvn -f thuc_nghiem/jmh/pom.xml package`, rồi `java -jar thuc_nghiem/jmh/target/do-jmh.jar DoanhThu` | |
| 3 | `mvn test -Pthuc-nghiem -Dtest=ThucNghiemTest#ch3*`; máy chủ giả: xem đầu tệp `thuc_nghiem/chuong_3/khach.mjs` | Node.js 24 cho máy chủ giả |
| 4, 5, 6, 8, 11 | `mvn test -Pthuc-nghiem` | |
| 7 | `python thuc_nghiem/chuong_7/chi_muc.py` | |
| 9 | `python thuc_nghiem/tai/chay.py 9` | k6 |
| 10 | `java -jar thuc_nghiem/jmh/target/do-jmh.jar BamMatKhau` | gói JAR như Chương 2 |
| 12 | `mvn -Ppit test-compile org.pitest:pitest-maven:mutationCoverage`; thêm `-Dpit.them=khong` để đo khi chưa có kiểm thử bổ sung | |
| 14 | `python thuc_nghiem/chuong_14/rag.py bge-m3 <mô hình sinh>` | Ollama |
| 15 | `python thuc_nghiem/tai/chay.py 15` | k6, .NET SDK 10, Node.js |

Không chạy chương trình khác khi đo Chương 2, 7, 9, 10 và 15. Chương 9 và 15 dùng cùng một máy cho máy chủ và công cụ tạo tải, nên số liệu dùng để so sánh các phương án, không phải thông lượng tối đa.

## Giấy phép

Mã trong kho này theo giấy phép MIT, xem `LICENSE`.
