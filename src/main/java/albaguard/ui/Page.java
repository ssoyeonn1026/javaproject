package albaguard.ui;

import java.time.YearMonth;
import javafx.scene.Node;

public interface Page {
    String title();

    Node getView();

    void refresh(YearMonth month);
}