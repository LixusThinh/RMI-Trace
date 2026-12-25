# RMI Trace • Codex • JavaFX 21

## Trình chiếu trên Windows

Lần đầu hãy chạy `build.bat`, sau đó mở `run.bat`, bấm F11 để phóng lớn sơ đồ và ẩn nhật ký. Esc trở về cửa sổ. F5 gọi hàm, F8 đi tiếp ở chế độ Từng bước. Nút **English / Tiếng Việt** đổi ngôn ngữ ngay trong lúc trình chiếu.

Màu xanh lá đánh dấu yêu cầu, màu vàng đánh dấu kết quả. Hoạt ảnh minh họa giữa các mốc quan sát thực. Bỏ chọn Hiệu ứng để chuyển thẳng đến từng mốc.

## Chạy nhanh
Giải nén vào thư mục có quyền ghi. Dùng JDK 21 x64 có java và rmiregistry trong cùng thư mục bin. Kiểm tra java -version. OpenJFX 21.0.6 cho Windows x64 và Linux x64 đã nằm trong lib. Không cần IDE, Maven hay Internet.

- Windows x64: chạy `build.bat` rồi `run.bat`.
- Linux x64 có desktop và GTK 3: chạy `bash build.sh` rồi `bash run.sh`.
- Không tự mở Registry trước. Ứng dụng tự mở hai JVM con và dừng chúng khi đóng cửa sổ. Chừa trống TCP 1099 và 5000. Nếu bị lỗi, xem registry.log và server.log rồi chọn Khởi động lại.
- Chỉ trình diễn trên máy cá nhân trong mạng tin cậy, giữ tường lửa chặn kết nối từ bên ngoài. Địa chỉ 127.0.0.1 trong Stub không giới hạn mọi socket lắng nghe. Dịch vụ chưa xác thực hoặc dùng TLS.

## Kịch bản 3 phút
1. Nhấn Gọi hàm với 7 + 5 ở chế độ Trình chiếu. Quan sát chiều đi màu xanh và chiều về màu vàng. Lưu log trước khi chạy lượt khác.
2. Chuyển sang Từng bước, chọn Tra cứu lại, nhấn Gọi hàm. Mỗi lần nhấn Bước tiếp sẽ cho phép chương trình thực hiện thao tác kế tiếp. Dừng ở Skeleton và chỉ vào UnicastServerRef.dispatch. Mỗi điểm dừng chờ tối đa 120 giây. Nếu hết giờ, chọn Khởi động lại.
3. Đổi sang Trực tiếp, bỏ chọn Tra cứu lại và tắt Registry. Stub cũ vẫn gọi được. Chọn Tra cứu lại và gọi lần nữa để thấy ConnectException. Chọn Khởi động lại để đăng ký lại Calc.
4. Thử chia cho 0 để nhận ArithmeticException. Kết quả dùng double nên có thể có sai số thập phân.

## Đọc đúng dữ liệu
- Ba tiến trình là JavaFX Client, rmiregistry độc lập và Server. Registry chỉ dùng để tìm Stub. Giao tiếp nghiệp vụ dùng RMI/JRMP thật. Dòng lệnh khởi tạo nằm trong src/client/Lab.java.
- Client ghi nhận Stub ngay trước khi gọi proxy. JVM Server phát sự kiện tại logger sun.rmi.server.call khi bắt gặp compute và stack có dispatch. Đây là vai trò Skeleton của runtime hiện đại. Nếu logger thay đổi, dự phòng bằng StackWalker ở đầu compute và ghi rõ nguồn quan sát. Không có lớp Skeleton thủ công.
- Server gửi từng dấu mốc qua stdout và chờ tín hiệu tiếp tục trên stdin. Các mốc là sự kiện của chương trình. Chuyển động giữa các nút là minh họa, không phải bắt gói TCP. Thời gian tính từ khi gọi đến lúc Client quan sát mốc, có cả thời gian dừng và chi phí đo, không dùng làm benchmark.
- Trình chiếu giữ 1,25 giây mỗi mốc. Từng bước chờ người dùng. Trực tiếp không thêm thời gian chờ trình chiếu nên các bước có thể quá nhanh để thấy trên sơ đồ. Xem nhật ký để theo dõi đầy đủ. Chỉ xử lý một yêu cầu tại một thời điểm.
- Lưu log ghi nội dung lần gọi hiện tại dưới dạng văn bản UTF-8.

## Mã nguồn và tài liệu
src/api/Calculator.java định nghĩa hợp đồng. src/server/Server.java thực hiện dịch vụ và quan sát dispatch. src/client/Main.java điều khiển UI, Route.java vẽ Canvas, theme.css định kiểu. out chứa bytecode. Thư viện OpenJFX lấy từ org.openjfx trên Maven Central, giấy phép trong legal.
https://docs.oracle.com/en/java/javase/21/docs/api/java.rmi/java/rmi/server/Skeleton.html
https://docs.oracle.com/en/java/javase/21/docs/specs/rmi/properties.html
https://docs.oracle.com/en/java/javase/21/docs/api/java.rmi/java/rmi/registry/Registry.html

