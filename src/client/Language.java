package client;

import java.util.*;
import javafx.beans.property.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.Pane;

final class Language {
    final BooleanProperty english = new SimpleBooleanProperty(false);
    // Match complete messages first, then fragments of dynamic status and log lines.
    private static final List<Map.Entry<String,String>> messages = List.of(
        Map.entry("Trình chiếu: tự động dừng nhẹ từng mốc • Từng bước: bấm Bước tiếp để đi qua từng mốc • Trực tiếp: chạy ngay không trễ", "Presentation pauses at each step. Step by step waits for Next. Live runs without delays."),
        Map.entry("Registry (:1099) đã tắt. Bỏ chọn \"Tra cứu lại\" để dùng Stub đã lưu đệm, hoặc bật \"Tra cứu lại\" để thử kết nối mới.", "Registry (1099) is offline. Clear “New lookup” to reuse the cached stub, or select it to try a new connection."),
        Map.entry("Trên JDK 21, RMI runtime tự đảm nhiệm vai trò Skeleton (không cần rmic). Xem bằng chứng dispatch trong nhật ký.", "On JDK 21, the RMI runtime acts as the Skeleton. No rmic is needed. See the dispatch event in the log."),
        Map.entry("Registry (cổng 1099) trả về tham chiếu dịch vụ Calc. Sau bước này, Client lưu đệm Stub để tái sử dụng.", "The Registry on port 1099 returns a reference to Calc. The client caches the stub for reuse."),
        Map.entry("Chọn \"Từng bước\" để dừng và quan sát ở mỗi mốc. Lần gọi đầu sẽ tự tra cứu dịch vụ Calc từ Registry.", "Choose “Step by step” to pause at each stage. The first call looks up Calc in the Registry."),
        Map.entry("Client gọi qua Dynamic Proxy (Stub). Khi tiếp tục, Stub chuyển lời gọi qua JRMP đến cổng 5000.", "The client calls the dynamic proxy (Stub). The stub forwards the request via JRMP to port 5000."),
        Map.entry("Client đã nhận kết quả hoàn chỉnh. Bấm vào một dòng nhật ký để xem lại đúng mốc đó trên sơ đồ.", "The client has received the result. Select a log entry to review that step on the diagram."),
        Map.entry("Đang khởi tạo rmiregistry tại 127.0.0.1:1099 và xuất bản đối tượng Calc trên cổng 5000.", "Starting rmiregistry at 127.0.0.1:1099 and exporting Calc on port 5000."),
        Map.entry("Server đã tính xong. Khi tiếp tục, RMI runtime đóng gói kết quả và gửi ngược về Stub.", "The server has finished computing. The RMI runtime packages the result and sends it back to the stub."),
        Map.entry("Sơ đồ luồng gọi RMI thời gian thực từ Client qua Stub, Skeleton đến Server và trả về", "Live RMI call from Client via Stub and Skeleton to Server and back"),
        Map.entry("Khởi động lại dịch vụ hoặc bỏ chọn \"Tra cứu lại\" để dùng Stub cũ nếu còn hiệu lực.", "Restart the service or clear “New lookup” to reuse the cached stub if still valid."),
        Map.entry("Calc đã đăng ký tại cổng 1099. Dịch vụ RMI sẵn sàng nhận lời gọi tại cổng 5000.", "Calc is registered on port 1099. The RMI service is ready on port 5000."),
        Map.entry("Client chuẩn bị lời gọi phương thức compute và tham số truyền sang JVM khác.", "The client prepares the compute call and its arguments for the remote JVM."),
        Map.entry("Server đã tiếp nhận lời gọi tại Calculator.compute và thực hiện phép tính.", "The server receives the call in Calculator.compute and performs the calculation."),
        Map.entry("Bật để tra cứu lại Calc từ Registry (:1099); tắt để dùng Stub đã lưu đệm", "Look up Calc again on port 1099, or leave unchecked to reuse the cached stub."),
        Map.entry("Thí nghiệm: dừng rmiregistry (:1099) để kiểm chứng Stub đã lưu đệm", "Stop rmiregistry on port 1099 to test the cached stub"),
        Map.entry("Bật hoặc tắt chuyển động gói tin trên sơ đồ (giảm chuyển động)", "Toggle packet animation"),
        Map.entry("Xuất nhật ký thực thi hiện tại ra tệp văn bản (.txt)", "Export this call as a UTF-8 text file"),
        Map.entry("Khởi động lại cả Registry (:1099) và Server (:5000)", "Restart the Registry (1099) and Server (5000)"),
        Map.entry("Số thứ nhất phải là số hữu hạn, ví dụ 7 hoặc 3.5.", "The first number must be finite, e.g. 7 or 3.5."),
        Map.entry("Nhập số thứ nhất (hỗ trợ dấu chấm hoặc dấu phẩy)", "Enter the first number (decimal point or comma)"),
        Map.entry("Số thứ hai phải là số hữu hạn, ví dụ 5 hoặc 2.5.", "The second number must be finite, e.g. 5 or 2.5."),
        Map.entry(" đang bận. Đóng bản demo khác rồi khởi động lại.", " is busy. Close the other demo and restart."),
        Map.entry("Đi tiếp sang mốc kế tiếp trong chế độ Từng bước", "Advance one step in step-by-step mode"),
        Map.entry("Kiểm tra dữ liệu đầu vào và cổng 5000, 1099.", "Check the input and ports 5000 and 1099."),
        Map.entry("Thực thi lời gọi RMI compute(a, op, b)", "Invoke compute(a, op, b) via RMI"),
        Map.entry("Registry hoặc Server từ chối kết nối", "Registry or server refused the connection"),
        Map.entry("Không thấy dispatch trong stack", "No dispatch frame found"),
        Map.entry("Khởi động Registry và Server…", "Starting Registry and Server…"),
        Map.entry("Quá 120 giây. Khởi động lại.", "120-second timeout. Restart the service."),
        Map.entry("Không thể lưu tệp nhật ký: ", "Could not save log: "),
        Map.entry("Chọn phép toán: +, -, *, /", "Choose an operator: +, -, *, /"),
        Map.entry("←  SERVER ĐÓNG GÓI KẾT QUẢ", "←  SERVER PACKS RESULT"),
        Map.entry("Bấm dòng để xem lại bước", "Select a row to replay"),
        Map.entry("STUB ĐÓNG GÓI LỜI GỌI  →", "STUB PACKS THE CALL  →"),
        Map.entry("CLIENT TẠO YÊU CẦU  →", "CLIENT CREATES REQUEST  →"),
        Map.entry("SKELETON PHÂN PHỐI  →", "SKELETON DISPATCHES  →"),
        Map.entry("○  Stub chưa tra cứu", "○  No stub yet"),
        Map.entry("←  KẾT QUẢ VỀ CLIENT", "←  RESULT TO CLIENT"),
        Map.entry("Không thể chia cho 0", "Cannot divide by zero"),
        Map.entry("Dữ liệu chưa hợp lệ", "Invalid input"),
        Map.entry("GIÁN ĐOẠN LUỒNG GỌI", "CALL INTERRUPTED"),
        Map.entry("Stub: Chưa tra cứu", "Stub: No lookup yet"),
        Map.entry("Toàn màn hình  F11", "Full screen  F11"),
        Map.entry("●  Stub đã lưu đệm", "●  Stub cached"),
        Map.entry("SẴN SÀNG GỌI TỪ XA", "READY FOR A REMOTE CALL"),
        Map.entry("SERVER THỰC THI  →", "SERVER COMPUTES  →"),
        Map.entry("Chưa có phép tính", "No expression"),
        Map.entry("Nhật ký thực thi", "Execution log"),
        Map.entry("SỰ KIỆN THỰC THI", "EVENT"),
        Map.entry("Registry đã dừng", "Registry stopped"),
        Map.entry("Đang khởi động…", "Starting…"),
        Map.entry("Nhập số thứ hai", "Enter the second number"),
        Map.entry("Luồng gọi từ xa", "Remote call"),
        Map.entry("○  Registry tắt", "○  Registry off"),
        Map.entry("Tra cứu dịch vụ", "Service lookup"),
        Map.entry("Ứng dụng JavaFX", "JavaFX app"),
        Map.entry("TRA CỨU STUB  →", "STUB LOOKUP  →"),
        Map.entry("tại đầu compute", "at compute entry"),
        Map.entry("KẾT QUẢ TRẢ VỀ", "RESULT"),
        Map.entry("Không hoàn tất", "Call failed"),
        Map.entry("Server đã dừng", "Server stopped"),
        Map.entry("Xem server.log", "See server.log"),
        Map.entry("Đang kết nối…", "Connecting…"),
        Map.entry("Khởi động lại", "Restart"),
        Map.entry("ĐIỂM QUAN SÁT", "OBSERVATION"),
        Map.entry("Bước tiếp  F8", "Next  F8"),
        Map.entry("Hoàn tất  •  ", "Completed  •  "),
        Map.entry("03  PHÂN PHỐI", "03  DISPATCH"),
        Map.entry("Tắt Registry", "Stop Registry"),
        Map.entry("Thu nhỏ  Esc", "Exit full screen  Esc"),
        Map.entry("Registry tắt", "Registry off"),
        Map.entry("Xem lại  /  ", "Replay  /  "),
        Map.entry("Stub trả về ", "Stub returned "),
        Map.entry("Bước tiếp →", "Next →"),
        Map.entry("Tra cứu lại", "New lookup"),
        Map.entry("Số thứ nhất", "First number"),
        Map.entry("Trình chiếu", "Presentation"),
        Map.entry("Chế độ chạy", "Run mode"),
        Map.entry("Gọi hàm  F5", "Call  F5"),
        Map.entry("06  NHẬN KQ", "06  RECEIVE"),
        Map.entry("Số thứ hai", "Second number"),
        Map.entry("05  TRẢ VỀ", "05  RETURN"),
        Map.entry("Phép toán", "Operator"),
        Map.entry("Từng bước", "Step by step"),
        Map.entry("Trực tiếp", "Live"),
        Map.entry("→ Yêu cầu", "→ Request"),
        Map.entry("THỜI GIAN", "TIME"),
        Map.entry("GIAI ĐOẠN", "PHASE"),
        Map.entry("Khởi động", "Starting"),
        Map.entry("04  XỬ LÝ", "04  COMPUTE"),
        Map.entry("CHƯA GỌI", "NO CALL"),
        Map.entry("Khởi tạo", "Initializing"),
        Map.entry("Hiệu ứng", "Motion"),
        Map.entry("← Trả về", "← Return"),
        Map.entry("Sẵn sàng", "Ready"),
        Map.entry("Kiểm tra", "Check"),
        Map.entry("Hoàn tất", "Completed"),
        Map.entry("Gọi hàm", "Call"),
        Map.entry("Lưu log", "Save log"),
        Map.entry("Xem lại", "Replay"),
        Map.entry("Tra cứu", "Lookup"),
        Map.entry(" trên 6", " of 6"),
        Map.entry("01  GỌI", "01  CALL"),
        Map.entry("Tràn số", "Numeric overflow"),
        Map.entry("Trả về", "Return"),
        Map.entry("Bước ", "Step "),
        Map.entry("Cổng ", "Port "),
        Map.entry("Lỗi", "Error")
    );

    String translate(String source) {
        if (!english.get() || source == null) return source;
        for (var pair : messages) {
            if (source.equals(pair.getKey())) return pair.getValue();
            source = source.replace(pair.getKey(), pair.getValue());
        }
        return source;
    }

    private void localize(Property<String> property) {
        String source = property.getValue();
        if (source == null || source.isEmpty()) return;
        property.bind(english.map(en -> translate(source)));
    }

    private final Map<Labeled, String> dynamic = new HashMap<>();

    void set(Labeled target, String source) {
        target.textProperty().unbind();
        dynamic.put(target, source);
        target.setText(translate(source));
    }

    void toggle() {
        english.set(!english.get());
        dynamic.forEach((target, source) -> target.setText(translate(source)));
    }

    void attach(Node node) {
        localize(node.accessibleTextProperty());
        if (node instanceof Labeled label) localize(label.textProperty());
        if (node instanceof Control control && control.getTooltip() != null)
            localize(control.getTooltip().textProperty());
        if (node instanceof Pane pane) pane.getChildren().forEach(this::attach);
    }
}

