package albaguard.ui.pages;

import albaguard.domain.PayLine;
import albaguard.domain.PayrollResult;
import albaguard.service.ValidationException;
import albaguard.service.PayrollService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.YearMonth;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;

public class PayrollDetailPage implements Page {

    private final PayrollService payrollService;
    private final VBox view = new VBox(16);
    private final Label titleLabel = new Label("급여 상세");
    private final TableView<PayLine> table = new TableView<>();
    private final Label totalLabel = new Label();

    public PayrollDetailPage(PayrollService payrollService) {
        this.payrollService = payrollService;
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        TableColumn<PayLine, String> c1 = new TableColumn<>("항목");
        c1.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().item().label()));
        TableColumn<PayLine, String> c2 = new TableColumn<>("금액");
        c2.setCellValueFactory(p -> new SimpleStringProperty(FormatUtils.won(p.getValue().amount())));
        TableColumn<PayLine, String> c3 = new TableColumn<>("계산 내역");
        c3.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().description()));

        table.getColumns().setAll(c1, c2, c3);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("이번 달 근무 기록이 없어요."));

        totalLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        view.getChildren().addAll(titleLabel, table, totalLabel);
    }

    @Override
    public String title() {
        return "급여 상세";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        try {
            PayrollResult res = payrollService.calculate(month);
            titleLabel.setText(FormatUtils.formatMonth(month) + " 급여 상세 (" + FormatUtils.minutesToHourMinute(res.totalWorkMinutes()) + ")");
            table.setItems(FXCollections.observableArrayList(res.lines()));
            totalLabel.setText("합계: " + FormatUtils.won(res.total()));
        } catch (ValidationException ex) {
            table.getItems().clear();
            totalLabel.setText("계산 불가");
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        }
    }
}