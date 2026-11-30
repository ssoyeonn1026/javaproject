package albaguard.ui.pages;

import albaguard.domain.ComparisonResult;
import albaguard.domain.ItemDifference;
import albaguard.domain.PayrollResult;
import albaguard.domain.Violation;
import albaguard.service.ValidationException;
import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.ViolationService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class DashboardPage implements Page {

    private final PayrollService payrollService;
    private final ComparisonService comparisonService;
    private final ViolationService violationService;
    private final Consumer<String> navigateTo;

    private final VBox view = new VBox(20);
    private final Label heading = new Label();
    private final Label workVal = new Label("-");
    private final Label legalVal = new Label("-");
    private final Label recVal = new Label("-");
    private final Label diffVal = new Label("-");
    private final VBox chartBox = new VBox(10);
    private final Label violHeading = new Label("위반 의심");
    private final VBox violPreview = new VBox(10);

    public DashboardPage(
            PayrollService payrollService,
            ComparisonService comparisonService,
            ViolationService violationService,
            Consumer<String> navigateTo
    ) {
        this.payrollService = payrollService;
        this.comparisonService = comparisonService;
        this.violationService = violationService;
        this.navigateTo = navigateTo;
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));
        heading.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        VBox c1 = card("총 근무시간", workVal, "-color-bg-subtle", null);
        VBox c2 = card("법정 급여", legalVal, "-color-bg-subtle", null);
        VBox c3 = card("받은 금액", recVal, "-color-bg-subtle", null);
        VBox c4 = card("덜 받은 금액", diffVal, "-color-danger-subtle", "-color-danger-fg");

        HBox cards = new HBox(14, c1, c2, c3, c4);
        for (Node n : cards.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }

        VBox left = new VBox(10, new Label("항목별 비교 (법정 vs 받음)"), chartBox);
        left.setPadding(new Insets(16));
        left.setStyle("-fx-background-color: -color-bg-subtle; -fx-background-radius: 10;");
        HBox.setHgrow(left, Priority.ALWAYS);

        Button allBtn = new Button("전체 보기");
        allBtn.setOnAction(e -> navigateTo.accept("위반 알림"));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        violHeading.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        HBox vHead = new HBox(8, violHeading, sp, allBtn);
        vHead.setAlignment(Pos.CENTER_LEFT);

        VBox right = new VBox(10, vHead, violPreview);
        right.setPadding(new Insets(16));
        right.setStyle("-fx-background-color: -color-bg-subtle; -fx-background-radius: 10;");
        HBox.setHgrow(right, Priority.ALWAYS);

        view.getChildren().addAll(heading, cards, new HBox(16, left, right));
    }

    private VBox card(String title, Label value, String bg, String fg) {
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");
        value.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;" + (fg != null ? " -fx-text-fill: " + fg + ";" : ""));
        VBox box = new VBox(6, t, value);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 10;");
        return box;
    }

    @Override
    public String title() {
        return "대시보드";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        heading.setText(month.getMonthValue() + "월 요약");
        chartBox.getChildren().clear();
        violPreview.getChildren().clear();

        try {
            PayrollResult p = payrollService.calculate(month);
            workVal.setText(FormatUtils.minutesToHourMinute(p.totalWorkMinutes()));
            legalVal.setText(FormatUtils.won(p.total()));

            Optional<ComparisonResult> compOpt = comparisonService.compare(month);
            if (compOpt.isPresent()) {
                ComparisonResult comp = compOpt.get();
                recVal.setText(FormatUtils.won(comp.receivedTotal()));
                diffVal.setText(FormatUtils.won(Math.max(0, comp.difference())));

                int max = comp.items().stream()
                        .mapToInt(d -> Math.max(d.legalAmount(), d.receivedAmount() != null ? d.receivedAmount() : 0))
                        .max().orElse(1);

                for (ItemDifference d : comp.items()) {
                    Integer received = d.receivedAmount();
                    String receivedText = received == null ? "비교 안 함" : "받음 " + FormatUtils.won(received);
                    Label lbl = new Label(d.item().label() + " (법정 " + FormatUtils.won(d.legalAmount()) + " / " + receivedText + ")");
                    lbl.setWrapText(true);
                    lbl.setMinHeight(Region.USE_PREF_SIZE);
                    ProgressBar b1 = new ProgressBar(Math.min(1.0, (double) d.legalAmount() / Math.max(1, max)));
                    b1.setMaxWidth(Double.MAX_VALUE);
                    VBox row = new VBox(3, lbl, b1);
                    if (received != null) {
                        ProgressBar b2 = new ProgressBar(Math.min(1.0, (double) received / Math.max(1, max)));
                        b2.setMaxWidth(Double.MAX_VALUE);
                        row.getChildren().add(b2);
                    }
                    chartBox.getChildren().add(row);
                }
            } else {
                recVal.setText("미입력");
                diffVal.setText("-");
                chartBox.getChildren().add(new Label("받은 금액이 아직 입력되지 않았습니다."));
            }

            List<Violation> list = violationService.detect(month);
            violHeading.setText("위반 의심 " + list.size() + "건");
            if (list.isEmpty()) {
                violPreview.getChildren().add(new Label("감지된 법 위반 의심 항목이 없습니다."));
            } else {
                for (Violation v : list.stream().limit(2).toList()) {
                    VBox item = new VBox(4);
                    item.setPadding(new Insets(10));
                    item.setStyle("-fx-background-color: -color-bg-default; -fx-background-radius: 8;");

                    Label top = new Label(v.type().label() + " · " + FormatUtils.formatShortDate(v.date()));
                    top.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-danger-fg;");

                    Label msg = new Label(v.message());
                    msg.setWrapText(true);

                    Label sub = new Label("금액 " + FormatUtils.won(v.amount()) + " · " + v.legalBasis());
                    sub.setStyle("-fx-font-size: 11px; -fx-text-fill: -color-fg-muted;");

                    item.getChildren().addAll(top, msg, sub);
                    violPreview.getChildren().add(item);
                }
            }
        } catch (ValidationException ex) {
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        }
    }
}