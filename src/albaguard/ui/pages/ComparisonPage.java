package albaguard.ui.pages;

import albaguard.domain.ComparisonResult;
import albaguard.domain.ItemDifference;
import albaguard.domain.ReceivedPay;
import albaguard.exception.ValidationException;
import albaguard.service.ComparisonService;
import albaguard.service.RecordService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.YearMonth;
import java.util.Collections;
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

        inputField.setPromptText("예: 867200");
        Button saveBtn = new Button("저장");
        saveBtn.setOnAction(e -> saveReceived());

        HBox row = new HBox(10, new Label("받은 금액(원):"), inputField, saveBtn);
        row.setAlignment(Pos.CENTER_LEFT);

        summaryLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");

        TableColumn<ItemDifference, String> c1 = new TableColumn<>("항목");
        c1.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().item().label()));
        TableColumn<ItemDifference, String> c2 = new TableColumn<>("법정");
        c2.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.won(p.getValue().legalAmount())));
        TableColumn<ItemDifference, String> c3 = new TableColumn<>("받음");
        c3.setCellValueFactory(p -> new SimpleStringProperty(
                p.getValue().receivedAmount() == null ? "미입력" : FormatUtils.won(p.getValue().receivedAmount())));
        TableColumn<ItemDifference, String> c4 = new TableColumn<>("차액");
        c4.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.signedWon(p.getValue().difference())));

        table.getColumns().setAll(c1, c2, c3, c4);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        view.getChildren().addAll(title, row, summaryLabel, table);
    }

    private void saveReceived() {
        try {
            int amt = FormatUtils.parseInt(inputField.getText(), "받은 금액");
            if (amt < 0) {
                throw new IllegalArgumentException("받은 금액은 0 이상이어야 합니다.");
            }
            recordService.saveReceivedPay(new ReceivedPay(currentMonth, amt, Collections.emptyMap()));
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
                rp -> inputField.setText(String.valueOf(rp.totalAmount())),
                inputField::clear
        );

        try {
            Optional<ComparisonResult> opt = comparisonService.compare(month);
            if (opt.isPresent()) {
                ComparisonResult res = opt.get();
                summaryLabel.setText(
                        "법정 " + FormatUtils.won(res.legalTotal())
                                + " / 받음 " + FormatUtils.won(res.receivedTotal())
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