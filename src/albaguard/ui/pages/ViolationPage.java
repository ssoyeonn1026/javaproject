package albaguard.ui.pages;

import albaguard.domain.Violation;
import albaguard.exception.ValidationException;
import albaguard.service.ViolationService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.time.YearMonth;
import java.util.List;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ViolationPage implements Page {

    private final ViolationService violationService;
    private final VBox view = new VBox(14);
    private final Label titleLabel = new Label("위반 알림");
    private final VBox listBox = new VBox(12);

    public ViolationPage(ViolationService violationService) {
        this.violationService = violationService;
        buildView();
    }

    private void buildView() {
        view.setPadding(new Insets(24));
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        view.getChildren().addAll(titleLabel, listBox);
    }

    @Override
    public String title() {
        return "위반 알림";
    }

    @Override
    public Node getView() {
        return view;
    }

    @Override
    public void refresh(YearMonth month) {
        listBox.getChildren().clear();
        try {
            List<Violation> list = violationService.detect(month);
            titleLabel.setText(FormatUtils.formatMonth(month) + " 위반 알림 (" + list.size() + "건)");

            if (list.isEmpty()) {
                Label empty = new Label("위반 0건 · 감지된 법 위반 의심 항목이 없습니다.");
                empty.setStyle("-fx-font-size: 15px; -fx-text-fill: -color-fg-muted;");
                listBox.getChildren().add(empty);
                return;
            }

            for (Violation v : list) {
                VBox card = new VBox(6);
                card.setPadding(new Insets(16));
                card.setStyle("-fx-background-color: -color-bg-subtle; -fx-border-color: -color-danger-emphasis; -fx-border-radius: 10; -fx-background-radius: 10;");

                Label typeLbl = new Label("[" + v.type().label() + "]  날짜: " + FormatUtils.formatDate(v.date()));
                typeLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-danger-fg;");

                Label msgLbl = new Label(v.message());
                msgLbl.setWrapText(true);
                msgLbl.setStyle("-fx-font-size: 14px;");

                Label basisLbl = new Label("금액: " + FormatUtils.won(v.amount()) + "  |  근거: " + v.legalBasis());
                basisLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: -color-fg-muted;");

                card.getChildren().addAll(typeLbl, msgLbl, basisLbl);
                listBox.getChildren().add(card);
            }
        } catch (ValidationException ex) {
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        }
    }
}