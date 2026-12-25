package client;

import javafx.animation.*;
import javafx.geometry.VPos;
import javafx.scene.canvas.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.*;
import javafx.util.Duration;

final class Route extends Region {
    final Canvas canvas = new Canvas();
    final GraphicsContext g = canvas.getGraphicsContext2D();
    int step = -2;
    double progress = 1;
    Timeline clock;
    boolean error = false;
    String errorText = "";
    String callLabel = "";
    String resultLabel = "";

    static final String[] nodes = {"Client", "Stub", "Skeleton", "Server"};
    static final String[] notes = {
        "Ứng dụng JavaFX",
        "Dynamic Proxy",
        "RMI Dispatch • JDK 21",
        "Calculator.compute"
    };
    static final String[] steps = {
        "01  GỌI", "02  STUB", "03  PHÂN PHỐI", "04  XỬ LÝ", "05  TRẢ VỀ", "06  NHẬN KQ"
    };

    // High-contrast projector-friendly dark observability palette
    static final String teal = "#22c55e", tealBright = "#86efac", tealDark = "#052e16";
    static final String gold = "#fbbf24", goldBright = "#fde68a", goldDark = "#1c1917";
    static final String lookupCol = "#818cf8", lookupSoft = "#c7d2fe";
    static final String errCol = "#f87171", errBg = "#450a0a";
    static final String faint = "#94a3b8";

    private final Language language;

    Route(Language language) {
        this.language = language;
        getChildren().add(canvas);
        setMinHeight(196);
        setPrefHeight(264);
        setMaxHeight(320);
        setAccessibleText("Sơ đồ luồng gọi RMI thời gian thực từ Client qua Stub, Skeleton đến Server và trả về");
    }

    @Override
    protected void layoutChildren() {
        double w = getWidth(), h = getHeight();
        if (w != canvas.getWidth() || h != canvas.getHeight()) {
            canvas.setWidth(w);
            canvas.setHeight(h);
        }
        paint();
    }

    void setCallMeta(String req, String res) {
        callLabel = req == null ? "" : req;
        resultLabel = res == null ? "" : res;
        paint();
    }

    void setError(boolean on, String detail) {
        error = on;
        errorText = detail == null ? "" : detail;
        if (on && clock != null) {
            clock.stop();
            progress = 1;
        }
        paint();
    }

    void show(int n, boolean animate) {
        if (clock != null) clock.stop();
        step = n;
        error = false;
        errorText = "";
        progress = 1;
        boolean shouldAnimate = animate && (n == -1 || n == 1 || n == 2 || n == 3 || n == 5);
        if (shouldAnimate) {
            progress = 0;
            var fraction = new javafx.beans.property.SimpleDoubleProperty();
            fraction.addListener((o, old, value) -> {
                progress = value.doubleValue();
                paint();
            });
            clock = new Timeline(new KeyFrame(Duration.millis(n == 5 ? 1080 : 790),
                new KeyValue(fraction, 1.0, Interpolator.LINEAR)));
            clock.play();
        }
        paint();
    }

    void ink(String hex) {
        Color c = Color.web(hex);
        g.setFill(c);
        g.setStroke(c);
    }

    void text(String s, double x, double y, double size, String color, boolean bold, boolean mono) {
        g.setFill(Color.web(color));
        g.setFont(Font.font(mono ? "Fira Code" : "Fira Sans", bold ? FontWeight.BOLD : FontWeight.NORMAL, size));
        g.fillText(language.translate(s), x, y);
    }

    void arrowHead(double tipX, double tipY, boolean right, double size) {
        double dir = right ? -1 : 1;
        g.fillPolygon(
            new double[]{tipX, tipX + dir * size, tipX + dir * size},
            new double[]{tipY, tipY - size * 0.62, tipY + size * 0.62},
            3
        );
    }

    void icon(int i, double x, double y, String strokeColor, String accentColor) {
        g.save();
        g.translate(x, y);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.setStroke(Color.web(strokeColor));
        g.setFill(Color.web(accentColor));
        switch (i) {
            case 0 -> { // Client: Desktop application window / terminal
                g.setLineWidth(2.0);
                g.strokeRoundRect(-12, -10.5, 24, 16, 4, 4);
                g.setLineWidth(1.2);
                g.strokeLine(-11, -5.8, 11, -5.8);
                g.setLineWidth(1.9);
                g.strokePolyline(new double[]{-6.5, -2.5, -6.5}, new double[]{-2.2, 0.5, 3.2}, 3);
                g.strokeLine(-0.5, 3.2, 5.5, 3.2);
                g.strokeLine(0, 5.5, 0, 10.5);
                g.strokeLine(-6.5, 10.5, 6.5, 10.5);
            }
            case 1 -> { // Stub: Layered dynamic proxy contract
                g.setLineWidth(1.9);
                g.strokePolygon(new double[]{0, 11, 0, -11}, new double[]{-11.5, -5.5, 0.5, -5.5}, 4);
                g.strokePolyline(new double[]{-11, 0, 11}, new double[]{0.5, 6.5, 0.5}, 3);
                g.strokePolyline(new double[]{-11, 0, 11}, new double[]{5.5, 11.5, 5.5}, 3);
                g.fillOval(-2.2, -7.7, 4.4, 4.4);
            }
            case 2 -> { // Skeleton: Modern JDK 21 RMI runtime dispatcher
                g.setLineWidth(1.9);
                g.strokeOval(-13.5, -3.2, 6.4, 6.4);
                g.strokeLine(-7.1, 0, -2.2, 0);
                g.fillOval(-2.6, -2.6, 5.2, 5.2);
                g.strokePolyline(new double[]{1.5, 5.5, 9.8}, new double[]{-1.8, -7.8, -7.8}, 3);
                g.strokeLine(2.5, 0, 9.8, 0);
                g.strokePolyline(new double[]{1.5, 5.5, 9.8}, new double[]{1.8, 7.8, 7.8}, 3);
                g.fillOval(9.2, -10.1, 4.6, 4.6);
                g.fillOval(9.2, -2.3, 4.6, 4.6);
                g.fillOval(9.2, 5.5, 4.6, 4.6);
            }
            case 3 -> { // Server: Dual compute blades with active status LEDs
                g.setLineWidth(1.9);
                g.strokeRoundRect(-12, -10.5, 24, 9, 3, 3);
                g.strokeRoundRect(-12, 1.5, 24, 9, 3, 3);
                g.fillOval(-8.8, -7.6, 3.2, 3.2);
                g.fillOval(-8.8, 4.4, 3.2, 3.2);
                g.strokeLine(-2.5, -6, 8, -6);
                g.strokeLine(-2.5, 6, 4.5, 6);
                g.fillOval(6.6, 4.4, 3.2, 3.2);
            }
        }
        g.restore();
    }

    void drawPacket(double x, double y, boolean forward, String color, String bright) {
        // Outer luminous aura
        g.setFill(Color.web(color + "38"));
        g.fillOval(x - 15, y - 15, 30, 30);
        // Core capsule
        g.setFill(Color.web(color));
        g.fillOval(x - 8.5, y - 8.5, 17, 17);
        g.setStroke(Color.web(bright));
        g.setLineWidth(1.5);
        g.strokeOval(x - 8.5, y - 8.5, 17, 17);
        // High-contrast directional chevron inside packet
        g.setStroke(Color.web("#0f172a"));
        g.setLineWidth(2.1);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        double d = forward ? 1 : -1;
        g.strokePolyline(
            new double[]{x - 2.2 * d, x + 2.4 * d, x - 2.2 * d},
            new double[]{y - 3.4, y, y + 3.4},
            3
        );
    }

    void paint() {
        double w = getWidth(), h = getHeight();
        if (w < 40 || h < 40) return;

        g.clearRect(0, 0, w, h);
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);

        // Backdrop split into Client JVM & Server JVM halves
        g.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
            new Stop(0.0, Color.web("#020617")),
            new Stop(0.49, Color.web("#0f172a")),
            new Stop(0.51, Color.web("#111827")),
            new Stop(1.0, Color.web("#1e293b"))
        ));
        g.fillRoundRect(0, 0, w, h, 16, 16);

        // Subtle architectural dot matrix
        g.setFill(Color.web("#94a3b81c"));
        for (double gx = 16; gx < w - 10; gx += 22) {
            for (double gy = 16; gy < h - 10; gy += 22) {
                g.fillOval(gx, gy, 1.5, 1.5);
            }
        }

        // Crisp outer stage border
        g.setStroke(Color.web(error ? "#ef444488" : "#33415599"));
        g.setLineWidth(1.2);
        g.strokeRoundRect(0.6, 0.6, w - 1.2, h - 1.2, 16, 16);

        // JVM boundary divider line
        double midX = w / 2.0;
        g.setLineDashes(5, 6);
        g.setStroke(Color.web("#64748b80"));
        g.setLineWidth(1.2);
        g.strokeLine(midX, 78, midX, h - 38);
        g.setLineDashes();

        // Layout metrics (responsive for 1100x720 and 1280x800, zero overlap)
        double padX = Math.max(16, Math.min(28, w * 0.022));
        double usableW = w - padX * 2;
        double gap = usableW / 4.0;
        double cardW = Math.min(206, Math.max(142, gap * 0.67));
        double topZoneH = 52;
        double lookupLaneH = 26;
        double bottomZoneH = 30;
        double cardBandTop = topZoneH + lookupLaneH;
        double cardBandBottom = h - bottomZoneH - 8;
        double availH = Math.max(84, cardBandBottom - cardBandTop);
        double cardH = Math.min(h > 360 ? 180 : 132, Math.max(76, availH - 6));
        double cardY = cardBandTop + availH * 0.5;
        double railOffset = Math.min(13, cardH * 0.115);
        double yReq = cardY - railOffset;
        double yRet = cardY + railOffset;

        boolean back = step >= 4;
        boolean isLookup = step == -1;
        int active = step == 5 ? 0 : step == 4 ? 3 : step;
        double eased = progress * progress * (3 - 2 * progress);

        // Top zone badges: CLIENT JVM | Direction Pill | SERVER JVM
        g.setTextAlign(TextAlignment.LEFT);
        text("CLIENT JVM", padX + 4, 19, 12.5, "#bfdbfe", true, true);
        g.setTextAlign(TextAlignment.RIGHT);
        text("SERVER JVM  •  :5000", w - padX - 4, 19, 12.5, "#ddd6fe", true, true);
        g.setTextAlign(TextAlignment.CENTER);

        // Centered Live Direction / State Banner Pill
        String bannerText;
        String bannerBg;
        String bannerStroke;
        String bannerFg;
        if (error) {
            bannerText = "GIÁN ĐOẠN LUỒNG GỌI";
            bannerBg = "#450a0a";
            bannerStroke = "#f87171";
            bannerFg = "#fecaca";
        } else if (isLookup) {
            bannerText = "TRA CỨU STUB  →";
            bannerBg = "#1e1b4b";
            bannerStroke = "#818cf8";
            bannerFg = "#e0e7ff";
        } else if (step == -2) {
            bannerText = "SẴN SÀNG GỌI TỪ XA";
            bannerBg = "#1e293b";
            bannerStroke = "#475569";
            bannerFg = "#cbd5e1";
        } else if (step <= 3) {
            bannerText = switch (step) {
                case 0 -> "CLIENT TẠO YÊU CẦU  →";
                case 1 -> "STUB ĐÓNG GÓI LỜI GỌI  →";
                case 2 -> "SKELETON PHÂN PHỐI  →";
                default -> "SERVER THỰC THI  →";
            };
            bannerBg = "#052e16";
            bannerStroke = teal;
            bannerFg = "#dcfce7";
        } else if (step == 4) {
            bannerText = "←  SERVER ĐÓNG GÓI KẾT QUẢ";
            bannerBg = "#451a03";
            bannerStroke = "#fbbf24";
            bannerFg = "#fde68a";
        } else {
            bannerText = "←  KẾT QUẢ VỀ CLIENT";
            bannerBg = "#451a03";
            bannerStroke = "#fbbf24";
            bannerFg = "#fde68a";
        }
        double pillW = Math.min(w * 0.55, Math.max(300, bannerText.length() * 9.2 + 36));
        g.setFill(Color.web(bannerBg));
        g.fillRoundRect(midX - pillW / 2, 28, pillW, 38, 12, 12);
        g.setStroke(Color.web(bannerStroke));
        g.setLineWidth(1.2);
        g.strokeRoundRect(midX - pillW / 2, 28, pillW, 38, 12, 12);
        text(bannerText, midX, 47, 16, bannerFg, true, false);

        // Compute card centers
        double[] cx = new double[4];
        for (int j = 0; j < 4; j++) {
            cx[j] = padX + (j + 0.5) * gap;
        }

        // Determine return transit stage during step == 5 animation (3 hops: 2 -> 1 -> 0)
        int returnHopIdx = -1;
        double returnHopT = 1.0;
        if (step == 5 && progress < 1.0) {
            double scaled = progress * 3.0;
            int seg = Math.min(2, (int) Math.floor(scaled)); // 0=Server->Skel, 1=Skel->Stub, 2=Stub->Client
            returnHopIdx = 2 - seg; // connector index: 2, 1, 0
            returnHopT = Math.min(1.0, scaled - seg);
        }

        // Draw Dual-Lane Connectors (Top rail: Request →, Bottom rail: ← Return)
        for (int j = 0; j < 3; j++) {
            double leftX = cx[j] + cardW / 2.0 + 3;
            double rightX = cx[j + 1] - cardW / 2.0 - 3;

            // 1. Top Request Rail (Client -> Stub -> Skeleton -> Server)
            boolean reqCompleted = !isLookup && step >= 0 && (back || step > j + 1 || (step == j + 1 && progress >= 1.0));
            boolean reqAnimating = !isLookup && step == j + 1 && progress < 1.0;
            String reqColor = back ? "#22c55e88" : (reqCompleted ? teal : "#475569");

            if (reqAnimating) {
                // Pending portion dashed
                g.setLineDashes(4, 4);
                g.setStroke(Color.web("#475569"));
                g.setLineWidth(2.0);
                g.strokeLine(leftX, yReq, rightX - 6, yReq);
                g.setLineDashes();
                // Illuminated trail behind moving packet
                double px = leftX + (rightX - leftX) * eased;
                g.setStroke(Color.web(teal));
                g.setLineWidth(2.8);
                g.strokeLine(leftX, yReq, px, yReq);
            } else {
                if (!reqCompleted) g.setLineDashes(4, 4);
                g.setStroke(Color.web(reqColor));
                g.setLineWidth(reqCompleted ? 2.5 : 1.7);
                g.strokeLine(leftX, yReq, rightX - 7, yReq);
                g.setLineDashes();
            }
            g.setFill(Color.web(reqCompleted || reqAnimating ? (back ? "#22c55e88" : teal) : "#64748b"));
            arrowHead(rightX - 1, yReq, true, reqCompleted ? 7.0 : 5.5);

            // 2. Bottom Return Rail (Server -> Skeleton -> Stub -> Client)
            boolean retDone = step == 5 && (progress >= 1.0 || j > returnHopIdx);
            boolean retAnimating = step == 5 && progress < 1.0 && j == returnHopIdx;
            boolean retPrimed = step == 4 && j == 2;

            if (retAnimating) {
                g.setLineDashes(4, 4);
                g.setStroke(Color.web("#475569"));
                g.setLineWidth(1.9);
                g.strokeLine(leftX + 6, yRet, rightX, yRet);
                g.setLineDashes();
                double px = rightX - (rightX - leftX) * returnHopT;
                g.setStroke(Color.web(gold));
                g.setLineWidth(2.8);
                g.strokeLine(rightX, yRet, px, yRet);
            } else if (retDone || retPrimed) {
                if (retPrimed) g.setLineDashes(5, 4);
                g.setStroke(Color.web(gold));
                g.setLineWidth(retDone ? 2.6 : 2.2);
                g.strokeLine(leftX + 7, yRet, rightX, yRet);
                g.setLineDashes();
            } else {
                g.setLineDashes(4, 4);
                g.setStroke(Color.web("#334155"));
                g.setLineWidth(1.6);
                g.strokeLine(leftX + 7, yRet, rightX, yRet);
                g.setLineDashes();
            }
            g.setFill(Color.web(retDone || retAnimating || retPrimed ? gold : "#475569"));
            arrowHead(leftX + 1, yRet, false, (retDone || retPrimed) ? 7.0 : 5.2);
        }

        // Center JRMP Protocol Pill (sits cleanly inside center gap above top rail)
        boolean jrmpReqLit = !isLookup && (step >= 2 && step <= 3);
        boolean jrmpRetLit = step == 5 && (progress >= 1.0 || returnHopIdx <= 1);
        double jrmpW = Math.min(68, Math.max(54, gap - cardW - 10));
        double jrmpY = Math.max(cardBandTop + 12, yReq - 34);
        String jrmpBg = jrmpRetLit ? "#451a03" : jrmpReqLit ? tealDark : "#111c33";
        String jrmpStroke = jrmpRetLit ? gold : jrmpReqLit ? teal : "#475569";
        String jrmpTextCol = jrmpRetLit ? goldBright : jrmpReqLit ? tealBright : "#cbd5e1";
        String jrmpLabel = jrmpRetLit ? "← JRMP" : jrmpReqLit ? "JRMP →" : "JRMP";
        g.setFill(Color.web(jrmpBg));
        g.fillRoundRect(midX - jrmpW / 2, jrmpY - 11, jrmpW, 22, 8, 8);
        g.setStroke(Color.web(jrmpStroke));
        g.setLineWidth(1.2);
        g.strokeRoundRect(midX - jrmpW / 2, jrmpY - 11, jrmpW, 22, 8, 8);
        text(jrmpLabel, midX, jrmpY, 10.5, jrmpTextCol, true, true);

        // Lookup Registry :1099 Indicator in dedicated lane above Client & Stub when step == -1
        double regX = (cx[0] + cx[1]) / 2.0;
        double regY = topZoneH + lookupLaneH * 0.5;
        if (isLookup) {
            double regW = 132;
            double cardTopEdge = cardY - cardH / 2.0;
            g.setLineDashes(3, 3);
            g.setStroke(Color.web(lookupCol));
            g.setLineWidth(1.8);
            g.strokeLine(regX - 24, regY + 10, cx[0] + cardW * 0.18, cardTopEdge);
            g.strokeLine(regX + 24, regY + 10, cx[1] - cardW * 0.18, cardTopEdge);
            g.setLineDashes();

            g.setFill(Color.web("#1e1b4b"));
            g.fillRoundRect(regX - regW / 2, regY - 10, regW, 20, 9, 9);
            g.setStroke(Color.web(lookupCol));
            g.setLineWidth(1.5);
            g.strokeRoundRect(regX - regW / 2, regY - 10, regW, 20, 9, 9);
            text("Registry :1099", regX, regY, 10.5, lookupSoft, true, true);
        }

        // Draw the 4 Node Cards
        for (int j = 0; j < 4; j++) {
            double x = cx[j];
            double left = x - cardW / 2.0;
            double top = cardY - cardH / 2.0;

            boolean isClientSide = j < 2;
            boolean isActive = !error && !isLookup && (j == active) && !(step == 5 && progress < 1.0);
            boolean isTransit = !error && step == 5 && progress < 1.0 &&
                ((j == 2 && returnHopIdx == 2 && returnHopT > 0.72) ||
                 (j == 2 && returnHopIdx == 1 && returnHopT < 0.28) ||
                 (j == 1 && returnHopIdx == 1 && returnHopT > 0.72) ||
                 (j == 1 && returnHopIdx == 0 && returnHopT < 0.28) ||
                 (j == 3 && returnHopIdx == 2 && returnHopT < 0.25));
            boolean isLookupHighlight = isLookup && isClientSide;
            boolean isCompleted = !error && !isLookup && step >= 0 && (
                (!back && j < step) ||
                (back && j != active && (step == 5 ? (progress >= 1.0 || j > returnHopIdx) : true))
            );

            String activeFill = back ? gold : teal;
            String activeInk = back ? goldDark : tealDark;
            String activeSub = back ? "#451a03" : "#115e59";

            // Outer active glow halo
            if (isActive) {
                g.setFill(Color.web(activeFill + "2e"));
                g.fillRoundRect(left - 5, top - 5, cardW + 10, cardH + 10, 18, 18);
            } else if (isLookupHighlight) {
                g.setFill(Color.web(lookupCol + "26"));
                g.fillRoundRect(left - 4, top - 4, cardW + 8, cardH + 8, 17, 17);
            } else if (isTransit) {
                g.setFill(Color.web(gold + "28"));
                g.fillRoundRect(left - 4, top - 4, cardW + 8, cardH + 8, 17, 17);
            }

            // Card surface
            String cardFill;
            String cardBorder;
            double borderW = 1.4;
            if (isActive) {
                cardFill = activeFill;
                cardBorder = back ? goldBright : tealBright;
                borderW = 2.0;
            } else if (isLookupHighlight) {
                cardFill = "#1e2750";
                cardBorder = lookupCol;
                borderW = 1.8;
            } else if (isTransit) {
                cardFill = "#2e2416";
                cardBorder = gold;
                borderW = 1.9;
            } else if (isCompleted) {
                cardFill = back ? "#26201a" : "#132c38";
                cardBorder = back ? "#d97706" : teal;
                borderW = 1.5;
            } else {
                cardFill = isClientSide ? "#16243d" : "#1e2445";
                cardBorder = isClientSide ? "#334d75" : "#434c7d";
            }

            g.setFill(Color.web(cardFill));
            g.fillRoundRect(left, top, cardW, cardH, 14, 14);
            g.setStroke(Color.web(cardBorder));
            g.setLineWidth(borderW);
            g.strokeRoundRect(left, top, cardW, cardH, 14, 14);

            // Top-right corner status dot or check indicator (non-color-only affordance)
            if (isActive) {
                g.setFill(Color.web(activeInk));
                g.fillOval(left + cardW - 18, top + 10, 8, 8);
            } else if (isCompleted) {
                String ckCol = back ? gold : teal;
                g.setStroke(Color.web(ckCol));
                g.setLineWidth(1.8);
                double kx = left + cardW - 15, ky = top + 14;
                g.strokePolyline(new double[]{kx - 3.5, kx - 0.5, kx + 4.5}, new double[]{ky, ky + 3, ky - 3.2}, 3);
            }

            // Icon container badge inside card
            double iconY = cardY - cardH * 0.23;
            double badgeR = Math.min(19, cardH * 0.165);
            String badgeBg = isActive
                ? (back ? "#0000001a" : "#00000018")
                : (isLookupHighlight ? "#312e81" : (isClientSide ? "#1e3254" : "#2a315c"));
            g.setFill(Color.web(badgeBg));
            g.fillRoundRect(x - badgeR, iconY - badgeR, badgeR * 2, badgeR * 2, 10, 10);

            String iconStroke = isActive ? activeInk
                : (isLookupHighlight ? lookupSoft
                : (isTransit ? goldBright
                : (isClientSide ? "#93c5fd" : "#c4b5fd")));
            String iconAccent = isActive ? activeInk : (back && isCompleted ? gold : (isClientSide ? "#38bdf8" : "#a78bfa"));
            icon(j, x, iconY, iconStroke, iconAccent);

            // Node Title
            double titleSize = h > 360 ? 25 : cardW < 165 ? 16.5 : 18.5;
            text(nodes[j], x, cardY + cardH * 0.13, titleSize, isActive ? activeInk : "#f8fafc", true, false);

            // Node Technical Subtitle
            double subSize = h > 360 ? 14 : cardW < 165 ? 10.5 : 11.5;
            text(notes[j], x, cardY + cardH * 0.34, subSize, isActive ? activeSub : "#cbd5e1", false, false);
        }

        // Draw Moving Packet on top of rails (never obscuring node titles)
        if (progress < 1.0 && !error) {
            if (isLookup) {
                double sx = regX + 24;
                double sy = regY + 10;
                double tx = cx[1] - cardW * 0.18;
                double ty = cardY - cardH / 2.0;
                double px = sx + (tx - sx) * eased;
                double py = sy + (ty - sy) * eased;
                drawPacket(px, py, true, lookupCol, lookupSoft);
            } else if (step >= 1 && step <= 3) {
                double leftX = cx[step - 1] + cardW / 2.0 + 3;
                double rightX = cx[step] - cardW / 2.0 - 3;
                double px = leftX + (rightX - leftX) * eased;
                drawPacket(px, yReq, true, teal, tealBright);
            } else if (step == 5 && returnHopIdx >= 0) {
                double leftX = cx[returnHopIdx] + cardW / 2.0 + 3;
                double rightX = cx[returnHopIdx + 1] - cardW / 2.0 - 3;
                double px = rightX - (rightX - leftX) * returnHopT;
                drawPacket(px, yRet, false, gold, goldBright);
            }
        }

        // Follow the illustrated transfer with the actual expression or return value.
        if (h > 345 && !error && step >= 0) {
            String payload = back ? resultLabel : callLabel;
            double pos = step == 5 ? 3 * (1 - progress)
                : step == 4 ? 3 : step == 0 ? 0 : step - 1 + eased;
            double x = cx[0] + gap * pos;
            double y = cardY + cardH / 2 + 27;
            if (payload.length() > 22) payload = payload.substring(0, 21) + "…";
            text(payload, x, y, 17, back ? goldBright : tealBright, true, true);
        }

        // Bottom 6-Step Labelled Progress Stepper
        double stepBarY = h - 18;
        double totalStepW = Math.min(w - padX * 2, 920);
        double stepGap = 7;
        double pillStepW = (totalStepW - stepGap * 5) / 6.0;
        double startX = (w - totalStepW) / 2.0;

        for (int j = 0; j < 6; j++) {
            double sx = startX + j * (pillStepW + stepGap);
            boolean reached = !isLookup && step >= j;
            boolean current = !isLookup && step == j;
            boolean isReturnStep = j >= 4;
            String col = isReturnStep ? gold : teal;

            String bg = current ? (isReturnStep ? "#451a03" : tealDark)
                : (reached ? "#1e293b" : "#0f172a");
            String bd = current ? col : (reached ? col + "88" : "#334155");
            String fg = current ? (isReturnStep ? goldBright : tealBright)
                : (reached ? "#e2e8f0" : "#64748b");

            g.setFill(Color.web(bg));
            g.fillRoundRect(sx, stepBarY - 10, pillStepW, 20, 7, 7);
            g.setStroke(Color.web(bd));
            g.setLineWidth(current ? 1.5 : 1.0);
            g.strokeRoundRect(sx, stepBarY - 10, pillStepW, 20, 7, 7);
            text(steps[j], sx + pillStepW / 2.0, stepBarY, pillStepW < 108 ? 10.5 : 12, fg, current || reached, false);
        }
    }
}
