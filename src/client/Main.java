package client;

import javafx.application.*;
import javafx.beans.binding.Bindings;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Application {
    Lab lab;
    final Language language = new Language();
    final Route route = new Route(language);
    final VBox logs = new VBox(4);
    final ScrollPane scroll = new ScrollPane(logs);
    final Label registry = label("Đang kết nối…", "status-pill"),
        status = label("Đang khởi động…", "inspector-status"),
        result = label("—", "result-value"),
        trace = label("CHƯA GỌI", "trace-pill"),
        details = label("", "inspector-details");
    final Label stubState = label("Stub: Chưa tra cứu", "status-pill"),
        stepChip = label("Khởi tạo", "step-chip"),
        exprSummary = label("Chưa có phép tính", "muted");
    final Button send = new Button("Gọi hàm"),
        next = new Button("Bước tiếp →"),
        drop = new Button("Tắt Registry"),
        reset = new Button("Khởi động lại"),
        save = new Button("Lưu log");
    final CheckBox fresh = new CheckBox("Tra cứu lại"),
        motion = new CheckBox("Hiệu ứng");
    final ComboBox<String> mode = new ComboBox<>(),
        op = new ComboBox<>();
    final TextField a = new TextField("7"),
        b = new TextField("5");
    final Semaphore gate = new Semaphore(0);
    final List<String> records = new ArrayList<>();
    final String[] phase = {"Lookup", "Client", "Stub", "Skeleton", "Server", "Trả về", "Client", "Lỗi"};
    final String[] explain = {
        "Registry (cổng 1099) trả về tham chiếu dịch vụ Calc. Sau bước này, Client lưu đệm Stub để tái sử dụng.",
        "Client chuẩn bị lời gọi phương thức compute và tham số truyền sang JVM khác.",
        "Client gọi qua Dynamic Proxy (Stub). Khi tiếp tục, Stub chuyển lời gọi qua JRMP đến cổng 5000.",
        "Trên JDK 21, RMI runtime tự đảm nhiệm vai trò Skeleton (không cần rmic). Xem bằng chứng dispatch trong nhật ký.",
        "Server đã tiếp nhận lời gọi tại Calculator.compute và thực hiện phép tính.",
        "Server đã tính xong. Khi tiếp tục, RMI runtime đóng gói kết quả và gửi ngược về Stub.",
        "Client đã nhận kết quả hoàn chỉnh. Bấm vào một dòng nhật ký để xem lại đúng mốc đó trên sơ đồ."
    };
    int seq = 0;
    long begin;
    String id;
    Stage stage;
    boolean busy;
    int speed;
    VBox resultCard;

    static Label label(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        return l;
    }

    static HBox row(Node... ns) {
        HBox h = new HBox(10, ns);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    static Region gap() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    static Region vDivider() {
        Region d = new Region();
        d.getStyleClass().add("v-divider");
        return d;
    }

    static VBox box(Node... ns) {
        VBox v = new VBox(10, ns);
        v.getStyleClass().add("panel");
        return v;
    }

    @Override
    public void start(Stage window) throws Exception {
        lab = new Lab();
        stage = window;
        Runtime.getRuntime().addShutdownHook(new Thread(lab::close));

        // Inputs & Calculator controls
        a.setPrefWidth(76);
        b.setPrefWidth(76);
        a.setAccessibleText("Số thứ nhất");
        b.setAccessibleText("Số thứ hai");
        a.setTooltip(new Tooltip("Nhập số thứ nhất (hỗ trợ dấu chấm hoặc dấu phẩy)"));
        b.setTooltip(new Tooltip("Nhập số thứ hai"));
        a.textProperty().addListener((o, ov, nv) -> a.getStyleClass().remove("invalid"));
        b.textProperty().addListener((o, ov, nv) -> b.getStyleClass().remove("invalid"));
        a.setOnAction(e -> { if (!busy && !send.isDisable()) call(); });
        b.setOnAction(e -> { if (!busy && !send.isDisable()) call(); });

        op.getItems().addAll("+", "-", "*", "/");
        op.setValue("+");
        op.setPrefWidth(72);
        op.setAccessibleText("Phép toán");
        op.setTooltip(new Tooltip("Chọn phép toán: +, -, *, /"));

        mode.getItems().addAll("Trình chiếu", "Từng bước", "Trực tiếp");
        mode.getSelectionModel().select(0);
        mode.setPrefWidth(164);
        mode.setAccessibleText("Chế độ chạy");
        mode.setTooltip(new Tooltip("Trình chiếu: tự động dừng nhẹ từng mốc • Từng bước: bấm Bước tiếp để đi qua từng mốc • Trực tiếp: chạy ngay không trễ"));

        fresh.setTooltip(new Tooltip("Bật để tra cứu lại Calc từ Registry (:1099); tắt để dùng Stub đã lưu đệm"));
        motion.setSelected(true);
        motion.setTooltip(new Tooltip("Bật hoặc tắt chuyển động gói tin trên sơ đồ (giảm chuyển động)"));

        send.getStyleClass().add("primary");
        send.setPrefWidth(104);
        send.setTooltip(new Tooltip("Thực thi lời gọi RMI compute(a, op, b)"));

        next.getStyleClass().add("step-next");
        next.setPrefWidth(122);
        next.setDisable(true);
        next.setTooltip(new Tooltip("Đi tiếp sang mốc kế tiếp trong chế độ Từng bước"));
        next.disabledProperty().addListener((o, x, disabled) -> {
            if (disabled) {
                next.getStyleClass().remove("primary");
            } else if (!next.getStyleClass().contains("primary")) {
                next.getStyleClass().add("primary");
            }
        });

        drop.getStyleClass().addAll("danger-outline", "compact");
        drop.setTooltip(new Tooltip("Thí nghiệm: dừng rmiregistry (:1099) để kiểm chứng Stub đã lưu đệm"));
        reset.getStyleClass().add("compact");
        reset.setTooltip(new Tooltip("Khởi động lại cả Registry (:1099) và Server (:5000)"));
        save.getStyleClass().add("compact");
        save.setDisable(true);
        save.setTooltip(new Tooltip("Xuất nhật ký thực thi hiện tại ra tệp văn bản (.txt)"));

        // 1. Header Bar
        Button runtimePill = new Button("Toàn màn hình  F11");
        runtimePill.getStyleClass().add("compact");
        Button toggle = new Button("English");
        toggle.setId("language");
        toggle.getStyleClass().add("compact");
        toggle.setMinWidth(Region.USE_PREF_SIZE);
        HBox brandGroup = new HBox(7, label("RMI", "brand"), label("Trace  /  Codex", "app-title"), runtimePill, toggle);
        brandGroup.setAlignment(Pos.CENTER_LEFT);

        HBox envControls = new HBox(8, registry, stubState, vDivider(), drop, reset);
        envControls.setAlignment(Pos.CENTER_LEFT);

        HBox header = new HBox(12, brandGroup, gap(), envControls);
        header.setAlignment(Pos.CENTER_LEFT);

        // 2. Command & Calculator Bar
        Label fnOpen = label("compute(", "code-label");
        fnOpen.setLabelFor(a);
        Label fnClose = label(")", "code-label");
        HBox calcGroup = new HBox(7, fnOpen, a, op, b, fnClose, send);
        calcGroup.setAlignment(Pos.CENTER_LEFT);

        HBox flowControls = new HBox(10, fresh, mode, next);
        flowControls.setAlignment(Pos.CENTER_LEFT);

        HBox commandBar = new HBox(12, calcGroup, gap(), vDivider(), flowControls);
        commandBar.setAlignment(Pos.CENTER_LEFT);
        commandBar.getStyleClass().add("command-bar");

        // 3. Centerpiece Journey Stage
        Label reqLegend = label("→ Yêu cầu", "legend-req");
        Label retLegend = label("← Trả về", "legend-ret");
        HBox stageHeader = new HBox(10,
            label("Luồng gọi từ xa", "heading"),
            trace,
            gap(),
            reqLegend,
            retLegend,
            vDivider(),
            motion
        );
        stageHeader.setAlignment(Pos.CENTER_LEFT);
        VBox stageShell = new VBox(8, stageHeader, route);
        stageShell.getStyleClass().add("stage-shell");

        // 4. Bottom Split: Execution Log + Observation Inspector
        Label logHint = label("Bấm dòng để xem lại bước", "muted");
        HBox historyHeader = new HBox(10, label("Nhật ký thực thi", "heading"), logHint, gap(), save);
        historyHeader.setAlignment(Pos.CENTER_LEFT);

        Label colTime = label("THỜI GIAN", "kicker");
        colTime.setMinWidth(74);
        Label colPhase = label("GIAI ĐOẠN", "kicker");
        colPhase.setMinWidth(84);
        Label colEvent = label("SỰ KIỆN THỰC THI", "kicker");
        HBox logColumns = new HBox(10, colTime, colPhase, colEvent);
        logColumns.setAlignment(Pos.CENTER_LEFT);
        logColumns.getStyleClass().add("log-header");

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox history = new VBox(8, historyHeader, logColumns, scroll);
        history.getStyleClass().add("panel");
        history.setMinWidth(520);
        history.setMaxWidth(Double.MAX_VALUE);

        status.setWrapText(true);
        details.setWrapText(true);
        details.setMaxWidth(Double.MAX_VALUE);
        result.setWrapText(true);

        HBox inspectorHeader = new HBox(8, label("ĐIỂM QUAN SÁT", "kicker"), gap(), stepChip);
        inspectorHeader.setAlignment(Pos.CENTER_LEFT);

        VBox detailsWrap = new VBox(6, status, details);
        VBox.setVgrow(detailsWrap, Priority.ALWAYS);

        HBox resultHeader = new HBox(8, label("KẾT QUẢ TRẢ VỀ", "kicker"), gap(), exprSummary);
        resultHeader.setAlignment(Pos.CENTER_LEFT);
        resultCard = new VBox(4, resultHeader, result);
        resultCard.getStyleClass().add("result-card");

        VBox inspector = box(inspectorHeader, detailsWrap, resultCard);
        inspector.setMinWidth(300);
        inspector.setMaxWidth(420);

        HBox bottom = new HBox(12, history, inspector);
        HBox.setHgrow(history, Priority.ALWAYS);
        inspector.prefWidthProperty().bind(Bindings.max(300, Bindings.min(410, bottom.widthProperty().multiply(0.33))));
        VBox.setVgrow(bottom, Priority.ALWAYS);
        bottom.setMinHeight(190);

        VBox root = new VBox(8, header, stageShell, commandBar, bottom);
        root.setPadding(new Insets(10, 16, 10, 16));

        Scene scene = new Scene(root, 1220, 760);
        scene.getStylesheets().add(Main.class.getResource("theme.css").toExternalForm());
        window.setTitle("RMI Trace Codex  •  JavaFX / JDK 21");
        window.setScene(scene);
        window.setMinWidth(1040);
        window.setMinHeight(680);
        window.show();

        route.setMaxHeight(Double.MAX_VALUE);
        route.prefHeightProperty().bind(Bindings.when(window.fullScreenProperty())
            .then(Bindings.max(215, scene.heightProperty().subtract(370)))
            .otherwise(Bindings.max(200, scene.heightProperty().multiply(0.34))));
        runtimePill.setOnAction(e -> window.setFullScreen(!window.isFullScreen()));
        window.setFullScreenExitHint("");
        window.fullScreenProperty().addListener((o, old, full) -> {
            language.set(runtimePill, full ? "Thu nhỏ  Esc" : "Toàn màn hình  F11");
            history.setManaged(!full);
            history.setVisible(!full);
            inspector.setMaxWidth(full ? Double.MAX_VALUE : 420);
            HBox.setHgrow(inspector, full ? Priority.ALWAYS : Priority.NEVER);
            if (full) {
                inspector.getChildren().remove(resultCard);
                bottom.getChildren().add(resultCard);
                resultCard.setPrefWidth(300);
                root.getStyleClass().add("projector");
            } else {
                bottom.getChildren().remove(resultCard);
                inspector.getChildren().add(resultCard);
                root.getStyleClass().remove("projector");
            }
        });
        scene.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.F11) runtimePill.fire();
            else if (e.getCode() == KeyCode.F5) send.fire();
            else if (e.getCode() == KeyCode.F8) next.fire();
            else return;
            e.consume();
        });
        send.setText("Gọi hàm  F5");
        next.setText("Bước tiếp  F8");
        bottom.setMinHeight(150);

        // Actions
        send.setOnAction(e -> call());
        next.setOnAction(e -> {
            next.setDisable(true);
            gate.release();
        });
        reset.setOnAction(e -> boot());
        drop.setOnAction(e -> {
            lock(true);
            run(() -> {
                lab.drop();
                fx(() -> {
                    lock(false);
                    setStatusState("Registry đã dừng", "inspector-status-return", "Registry tắt", "step-chip-ret");
                    language.set(details, "Registry (:1099) đã tắt. Bỏ chọn \"Tra cứu lại\" để dùng Stub đã lưu đệm, hoặc bật \"Tra cứu lại\" để thử kết nối mới.");
                });
            });
        });
        save.setOnAction(e -> {
            FileChooser f = new FileChooser();
            f.setInitialFileName("Trace-" + (id == null ? "log" : id) + ".txt");
            var file = f.showSaveDialog(stage);
            if (file != null) {
                try {
                    Files.write(file.toPath(), records.stream().map(language::translate).toList());
                } catch (Exception ex) {
                    language.set(details, "Không thể lưu tệp nhật ký: " + ex.getMessage());
                }
            }
        });

        language.attach(root);
        toggle.textProperty().bind(Bindings.when(language.english).then("Tiếng Việt").otherwise("English"));
        toggle.setOnAction(e -> {
            int index = mode.getSelectionModel().getSelectedIndex();
            language.toggle();
            mode.getItems().setAll(language.english.get()
                ? List.of("Presentation", "Step by step", "Live")
                : List.of("Trình chiếu", "Từng bước", "Trực tiếp"));
            mode.getSelectionModel().select(index);
            route.paint();
        });
        boot();
    }

    void fx(Runnable action) {
        Platform.runLater(action);
    }

    void setStatusState(String title, String statusClass, String chipText, String chipClass) {
        language.set(status, title);
        status.getStyleClass().removeAll(
            "inspector-status-active", "inspector-status-return", "inspector-status-ok", "inspector-status-error"
        );
        if (statusClass != null) status.getStyleClass().add(statusClass);

        language.set(stepChip, chipText);
        stepChip.getStyleClass().removeAll("step-chip-req", "step-chip-ret", "step-chip-err");
        if (chipClass != null) stepChip.getStyleClass().add(chipClass);
    }

    void setResultStyle(String modeStyle) {
        resultCard.getStyleClass().removeAll("result-card-ok", "result-card-error");
        result.getStyleClass().removeAll("result-value-ok", "result-value-error");
        if ("ok".equals(modeStyle)) {
            resultCard.getStyleClass().add("result-card-ok");
            result.getStyleClass().add("result-value-ok");
        } else if ("error".equals(modeStyle)) {
            resultCard.getStyleClass().add("result-card-error");
            result.getStyleClass().add("result-value-error");
        }
    }

    void refreshBadges() {
        boolean regOn = lab != null && lab.online();
        language.set(registry, regOn ? "●  Registry :1099" : "○  Registry tắt");
        registry.getStyleClass().removeAll("status-online", "status-offline");
        registry.getStyleClass().add(regOn ? "status-online" : "status-offline");

        boolean hasStub = lab != null && lab.cached();
        language.set(stubState, hasStub ? "●  Stub đã lưu đệm" : "○  Stub chưa tra cứu");
        stubState.getStyleClass().removeAll("status-cached", "status-uncached");
        stubState.getStyleClass().add(hasStub ? "status-cached" : "status-uncached");
    }

    void lock(boolean on) {
        busy = on;
        for (Node n : List.of(a, b, op, mode, send, reset, fresh)) {
            n.setDisable(on);
        }
        drop.setDisable(on || !lab.online());
        save.setDisable(on || records.isEmpty());
        refreshBadges();
    }

    interface Action {
        void go() throws Exception;
    }

    void run(Action task) {
        Thread.startVirtualThread(() -> {
            try {
                task.go();
            } catch (Exception ex) {
                if (ex instanceof TimeoutException) lab.stop();
                Throwable reason = ex instanceof ExecutionException ? ex.getCause() : ex;
                fx(() -> {
                    next.setDisable(true);
                    lock(false);
                    setStatusState("Không hoàn tất", "inspector-status-error", "Lỗi", "step-chip-err");
                    language.set(result, "Lỗi");
                    setResultStyle("error");
                    String msg = reason instanceof java.rmi.ConnectException
                        ? "Registry hoặc Server từ chối kết nối"
                        : (reason == null ? ex.toString() : reason.toString()).split("\\n")[0];
                    language.set(details, msg + "   •   " + (lab.online()
                        ? "Kiểm tra dữ liệu đầu vào và cổng 5000, 1099."
                        : "Khởi động lại dịch vụ hoặc bỏ chọn \"Tra cứu lại\" để dùng Stub cũ nếu còn hiệu lực."));
                    route.setError(true, msg);
                    if (id != null) {
                        entry(6, msg, elapsed());
                        save.setDisable(false);
                    }
                    if (lab.serverMissing()) send.setDisable(true);
                });
            }
        });
    }

    void boot() {
        lock(true);
        id = null;
        records.clear();
        logs.getChildren().clear();
        language.set(trace, "CHƯA GỌI");
        trace.getStyleClass().remove("trace-pill-active");
        language.set(exprSummary, "Chưa có phép tính");
        route.setCallMeta("", "");
        route.show(-2, false);
        language.set(result, "—");
        setResultStyle(null);
        setStatusState("Khởi động Registry và Server…", "inspector-status-active", "Khởi động", "step-chip-req");
        language.set(details, "Đang khởi tạo rmiregistry tại 127.0.0.1:1099 và xuất bản đối tượng Calc trên cổng 5000.");
        run(() -> {
            lab.start();
            fx(() -> {
                lock(false);
                setStatusState("Sẵn sàng", "inspector-status-ok", "Sẵn sàng", null);
                language.set(details, "Chọn \"Từng bước\" để dừng và quan sát ở mỗi mốc. Lần gọi đầu sẽ tự tra cứu dịch vụ Calc từ Registry.");
                Label readyNote = label("Calc đã đăng ký tại cổng 1099. Dịch vụ RMI sẵn sàng nhận lời gọi tại cổng 5000.", "boot-note");
                readyNote.setWrapText(true);
                language.attach(readyNote);
                readyNote.setMaxWidth(Double.MAX_VALUE);
                logs.getChildren().add(readyNote);
            });
        });
    }

    long elapsed() {
        return (System.nanoTime() - begin) / 1000000;
    }

    String phaseStyle(int n) {
        if (n == -1) return "phase-lookup";
        if (n == 2) return "phase-dispatch";
        if (n == 3) return "phase-server";
        if (n == 4 || n == 5) return "phase-return";
        if (n == 6) return "phase-error";
        return "phase-request";
    }

    void entry(int n, String msg, long ms) {
        String t = "+" + ms + " ms";
        records.add(id + "\t" + t + "\t" + phase[n + 1] + "\t" + msg);

        Label stamp = label(t, "log-time");
        stamp.setMinWidth(74);
        stamp.setPrefWidth(74);

        Label tag = label(phase[n + 1], "phase-badge");
        tag.getStyleClass().add(phaseStyle(n));
        tag.setMinWidth(84);
        tag.setPrefWidth(84);

        Label content = label(msg, "log");
        content.setMaxWidth(Double.MAX_VALUE);
        content.setTooltip(new Tooltip(msg));
        HBox.setHgrow(content, Priority.ALWAYS);

        HBox line = row(stamp, tag, content);
        line.setPadding(new Insets(6, 10, 6, 10));
        line.getStyleClass().add("event");
        line.setFocusTraversable(true);
        line.setAccessibleText(phase[n + 1] + " " + t + " " + msg);
        language.attach(line);
        mark(line);

        Runnable replay = () -> {
            if (busy) return;
            mark(line);
            route.show(n == 6 ? -2 : n, false);
            if (n == 6) {
                route.setError(true, msg);
                setStatusState("Xem lại  /  " + phase[n + 1], "inspector-status-error", "Xem lại", "step-chip-err");
            } else {
                String stCls = n >= 4 ? "inspector-status-return" : "inspector-status-active";
                String chCls = n >= 4 ? "step-chip-ret" : "step-chip-req";
                setStatusState("Xem lại  /  " + phase[n + 1], stCls, "Xem lại", chCls);
            }
            language.set(details, n == 6 ? msg : explain[n + 1]);
        };

        line.setOnMouseClicked(e -> replay.run());
        line.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                replay.run();
                e.consume();
            }
        });

        logs.getChildren().add(line);
        fx(() -> scroll.setVvalue(1));
    }

    void mark(Node node) {
        for (Node child : logs.getChildren()) {
            child.getStyleClass().remove("current");
        }
        node.getStyleClass().add("current");
    }

    void call() {
        double x, y;
        a.getStyleClass().remove("invalid");
        b.getStyleClass().remove("invalid");
        try {
            x = Double.parseDouble(a.getText().trim().replace(',', '.'));
            if (!Double.isFinite(x)) throw new NumberFormatException();
        } catch (Exception bad) {
            a.getStyleClass().add("invalid");
            a.requestFocus();
            setStatusState("Dữ liệu chưa hợp lệ", "inspector-status-error", "Kiểm tra", "step-chip-err");
            language.set(details, "Số thứ nhất phải là số hữu hạn, ví dụ 7 hoặc 3.5.");
            return;
        }
        try {
            y = Double.parseDouble(b.getText().trim().replace(',', '.'));
            if (!Double.isFinite(y)) throw new NumberFormatException();
        } catch (Exception bad) {
            b.getStyleClass().add("invalid");
            b.requestFocus();
            setStatusState("Dữ liệu chưa hợp lệ", "inspector-status-error", "Kiểm tra", "step-chip-err");
            language.set(details, "Số thứ hai phải là số hữu hạn, ví dụ 5 hoặc 2.5.");
            return;
        }

        boolean lookup = fresh.isSelected();
        boolean animate = motion.isSelected();
        String operator = op.getValue();
        speed = mode.getSelectionModel().getSelectedIndex();
        id = String.format("#%03d", ++seq);
        gate.drainPermits();
        records.clear();
        logs.getChildren().clear();

        String expr = x + " " + operator + " " + y;
        language.set(result, "…");
        setResultStyle(null);
        language.set(exprSummary, "compute(" + x + ", " + operator + ", " + y + ")");
        language.set(trace, id + "  •  " + expr);
        if (!trace.getStyleClass().contains("trace-pill-active")) {
            trace.getStyleClass().add("trace-pill-active");
        }
        route.setCallMeta(id + "  " + expr, "");
        lock(true);
        begin = System.nanoTime();

        run(() -> {
            double v = lab.invoke(id, x, operator, y, lookup, (n, text) -> {
                long time = elapsed();
                fx(() -> {
                    entry(n, text, time);
                    if (n == 4 && text.startsWith("return ")) {
                        route.setCallMeta(id + "  " + expr, "= " + text.substring(7));
                    }
                    route.show(n, animate && speed != 2);
                    refreshBadges();
                    String chip = n < 0 ? "Tra cứu" : ("Bước " + (n + 1) + "/6");
                    String stCls = n >= 4 ? "inspector-status-return" : "inspector-status-active";
                    String chCls = n >= 4 ? "step-chip-ret" : "step-chip-req";
                    setStatusState(
                        phase[n + 1] + "  •  " + (n < 0 ? "Tra cứu dịch vụ" : (n + 1) + " trên 6"),
                        stCls,
                        chip,
                        chCls
                    );
                    language.set(details, explain[n + 1]);
                    next.setDisable(speed != 1 || n == 5);
                });
                if (n < 5) {
                    if (speed == 0) Thread.sleep(1250);
                    if (speed == 1 && !gate.tryAcquire(120, TimeUnit.SECONDS)) {
                        throw new TimeoutException("Quá 120 giây. Khởi động lại.");
                    }
                }
            });
            fx(() -> {
                lock(false);
                route.setCallMeta(id + "  " + expr, "= " + v);
                language.set(result, "= " + v);
                setResultStyle("ok");
                setStatusState("Hoàn tất  •  " + id, "inspector-status-ok", "Hoàn tất", "step-chip-ret");
            });
        });
    }

    @Override
    public void stop() {
        lab.close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

