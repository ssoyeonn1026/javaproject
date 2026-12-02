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
import java.util.EnumMap;
import java.util.LinkedHashMap;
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
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ComparisonPage implements Page {

    private final RecordService recordService;
    private final ComparisonService comparisonService;

    private final VBox view = new VBox(16);
    private final TextField inputField = new TextField();
    private final TextField taxField = new TextField();
    private final Map<PayItem, TextField> itemFields = new LinkedHashMap<>();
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
        saveBtn.setDefaultButton(true);
        saveBtn.setOnAction(e -> saveReceived());

        HBox row = new HBox(10,
                new Label("실제 입금액(원):"), inputField,
                new Label("세금·보험 공제액(원):"), taxField,
                saveBtn);
        row.setAlignment(Pos.CENTER_LEFT);
        Label taxHint = new Label("3.3% 원천징수, 4대보험처럼 합법적으로 뗀 금액은 덜 받은 돈에서 제외돼요.");
        taxHint.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");

        Label itemTitle = new Label("급여명세서 항목별 금액 (선택)");
        itemTitle.setStyle("-fx-font-weight: bold;");
        Label itemHint = new Label("명세서에 적힌 항목만 입력하세요. 빈칸은 비교하지 않고, 0을 적으면 받지 않은 것으로 봐요.");
        itemHint.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");
        FlowPane itemPane = new FlowPane(16, 8);
        for (PayItem item : PayItem.values()) {
            TextField f = new TextField();
            f.setPromptText("빈칸=비교 안 함");
            f.setPrefWidth(130);
            itemFields.put(item, f);
            HBox cell = new HBox(6, new Label(item.label() + ":"), f);
            cell.setAlignment(Pos.CENTER_LEFT);
            itemPane.getChildren().add(cell);
        }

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

        view.getChildren().addAll(title, row, taxHint, itemTitle, itemHint, itemPane, summaryLabel, table);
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
            // 빈칸은 명세서에 없는 항목이므로 Map에 넣지 않는다. 0은 "받지 않음"으로 넣는다.
            Map<PayItem, Integer> breakdown = new EnumMap<>(PayItem.class);
            for (Map.Entry<PayItem, TextField> e : itemFields.entrySet()) {
                String text = e.getValue().getText();
                if (text == null || text.isBlank()) {
                    continue;
                }
                String name = e.getKey().label() + " 금액";
                int v = FormatUtils.parseInt(text, name);
                if (v < 0) {
                    throw new IllegalArgumentException(name + "은(는) 0 이상이어야 합니다.");
                }
                breakdown.put(e.getKey(), v);
            }
            recordService.saveReceivedPay(new ReceivedPay(currentMonth, amt, tax, breakdown));
            refresh(currentMonth);
            new Alert(Alert.AlertType.INFORMATION, "받은 금액을 저장했어요.").showAndWait();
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
                    itemFields.forEach((item, f) -> {
                        Integer v = rp.breakdown().get(item);
                        f.setText(v == null ? "" : String.valueOf(v));
                    });
                },
                () -> {
                    inputField.clear();
                    taxField.clear();
                    itemFields.values().forEach(TextField::clear);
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