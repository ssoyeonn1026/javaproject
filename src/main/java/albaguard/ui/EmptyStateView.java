package albaguard.ui;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public final class EmptyStateView {
    private EmptyStateView() {}

    public static VBox create(String title, String description, String actionText, Runnable onAction) {
        VBox box = new VBox(8);
        box.getStyleClass().add("empty-state-box");

        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        Label descLbl = new Label(description);
        descLbl.setStyle("-fx-text-fill: #64748B;");

        box.getChildren().addAll(titleLbl, descLbl);

        if (actionText != null && onAction != null) {
            Button btn = new Button(actionText);
            btn.getStyleClass().add("btn-primary");
            btn.setOnAction(e -> onAction.run());
            box.getChildren().add(btn);
        }
        return box;
    }
}