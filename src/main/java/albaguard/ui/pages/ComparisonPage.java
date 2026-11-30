package albaguard.ui.pages;

import albaguard.domain.ComparisonResult;
import albaguard.domain.ItemDifference;
import albaguard.domain.PayItem;
import albaguard.domain.ReceivedPay;
import albaguard.service.ValidationException;
import albaguard.service.ComparisonService;
import albaguard.service.RecordService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ComparisonPage implements Page {

    private final RecordService recordService;
    private final ComparisonService comparisonService;

    private final VBox view = new VBox(16);
    private final TextField inputField = new TextField();
    private final TextField taxField = new TextField();
    private final Label summaryLabel = new Label();
    private final TableView<ItemDifference> table = new TableView<>();
    private YearMonth currentMonth;

    public ComparisonPage(RecordService recordService, ComparisonService comparisonService) {
        this.recordService = recordService;
        this.comparisonService = comparisonService;
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));

        Label title = new Label("받은 금액 비교");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        inputField.setPromptText("예: 838590");
        taxField.setPromptText("없으면 0");
        Button saveBtn = new Button("저장");
        saveBtn.setOnAction(e -> saveReceived());

        HBox row = new HBox(10,
                new Label("실제 입금액(원):"), inputField,
                new Label("세금·보험 공제액(원):"), taxField,
                saveBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        Label taxHint = new Label("3.3% 원천징수, 4대보험처럼 합법적으로 뗀 금액은 덜 받은 돈에서 제외돼요.");
        taxHint.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");

        summaryLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        TableColumn<ItemDifference, String> c1 = new TableColumn<>("항목");
        c1.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().item().label()));
        TableColumn<ItemDifference, String> c2 = new TableColumn<>("법정");
        c2.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.won(p.getValue().legalAmount())));
        TableColumn<ItemDifference, String> c3 = new TableColumn<>("받음");
        c3.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().receivedAmount() == null ? "비교 안 함" : FormatUtils.won(p.getValue().receivedAmount())));
        TableColumn<ItemDifference, String> c4 = new TableColumn<>("차액");
        c4.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.signedWon(p.getValue().difference())));

        table.getColumns().setAll(c1, c2, c3, c4);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("받은 금액을 입력하면 항목별로 비교해요."));

        view.getChildren().addAll(title, row, taxHint, summaryLabel, table);
    }

    private void saveReceived() {
        try {
            int amt = FormatUtils.parseInt(inputField.getText(), "실제 입금액");
            if (amt < 0) {
                throw new IllegalArgumentException("실제 입금액은 0 이상이어야 합니다.");
            }
            int tax = taxField.getText() == null || taxField.getText().isBlank()
                    ? 0
                    : FormatUtils.parseInt(taxField.getText(), "세금·보험 공제액");
            if (tax < 0) {
                throw new IllegalArgumentException("세금·보험 공제액은 0 이상이어야 합니다.");
            }
            // 이 화면에서는 항목별 명세서를 입력하지 않으므로, 이미 저장된 항목별 금액은 그대로 유지한다
            Map<PayItem, Integer> breakdown = recordService.getReceivedPay(currentMonth)
                    .map(ReceivedPay::breakdown)
                    .orElse(Map.of());
            recordService.saveReceivedPay(new ReceivedPay(currentMonth, amt, tax, breakdown));
            refresh(currentMonth);
            new Alert(Alert.AlertType.INFORMATION, "받은 금액이 저장되었습니다.").showAndWait();
        } catch (ValidationException | IllegalArgumentException ex) {
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        }
    }

    @Override
    public String title() {
        return "받은 금액 비교";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        this.currentMonth = month;
        recordService.getReceivedPay(month).ifPresentOrElse(
                rp -> {
                    inputField.setText(String.valueOf(rp.totalAmount()));
                    taxField.setText(String.valueOf(rp.taxAndInsurance()));
                },
                () -> {
                    inputField.clear();
                    taxField.clear();
                }
        );

        try {
            Optional<ComparisonResult> opt = comparisonService.compare(month);
            if (opt.isPresent()) {
                ComparisonResult res = opt.get();
                summaryLabel.setText(
                        "법정 " + FormatUtils.won(res.legalTotal())
                                + " / 입금 " + FormatUtils.won(res.receivedTotal())
                                + " / 세전 지급 " + FormatUtils.won(res.grossReceived())
                                + " / 공제 " + FormatUtils.won(res.deductionTotal())
                                + " / 차액 " + FormatUtils.signedWon(res.difference())
                );
                table.setItems(FXCollections.observableArrayList(res.items()));
            } else {
                summaryLabel.setText("받은 금액 미입력 상태입니다.");
                table.getItems().clear();
            }
        } catch (ValidationException ex) {
            summaryLabel.setText("비교 불가");
            table.getItems().clear();
        }
    }
}