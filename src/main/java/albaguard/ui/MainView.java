package albaguard.ui;

import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;
import albaguard.service.ReportService;
import albaguard.service.ViolationService;
import albaguard.ui.pages.ComparisonPage;
import albaguard.ui.pages.ContractPage;
import albaguard.ui.pages.DashboardPage;
import albaguard.ui.pages.PayrollDetailPage;
import albaguard.ui.pages.ReportPage;
import albaguard.ui.pages.ViolationPage;
import albaguard.ui.pages.WorkRecordPage;
import java.util.LinkedHashMap;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final AppState appState;
    private final ScrollPane centerScroll = new ScrollPane();
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private Page activePage;

    public MainView(
            AppState appState,
            RecordService recordService,
            PayrollService payrollService,
            ComparisonService comparisonService,
            ViolationService violationService,
            ReportService reportService,
            javafx.application.HostServices hostServices
    ) {
        this.appState = appState;

        pages.put("대시보드", new DashboardPage(payrollService, comparisonService, violationService, this::navigateTo));
        pages.put("근무 기록", new WorkRecordPage(recordService, appState));
        pages.put("급여 상세", new PayrollDetailPage(payrollService));
        pages.put("받은 금액 비교", new ComparisonPage(recordService, comparisonService));
        pages.put("위반 알림", new ViolationPage(violationService));
        pages.put("리포트", new ReportPage(reportService, hostServices));
        pages.put("근로 조건 설정", new ContractPage(recordService, () -> navigateTo("대시보드")));

        root.setTop(buildTopBar());
        root.setLeft(buildSidebar());

        centerScroll.setFitToWidth(true);
        centerScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.setCenter(centerScroll);

        appState.onMonthChange(month -> {
            if (activePage != null) {
                activePage.refresh(month);
            }
        });

        if (recordService.getContract().isEmpty()) {
            navigateTo("근로 조건 설정");
        } else {
            navigateTo("대시보드");
        }
    }

    private HBox buildTopBar() {
        Label brand = new Label("● 알바 지킴이");
        brand.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button prev = new Button("<");
        prev.setOnAction(e -> appState.previousMonth());

        Label monthLabel = new Label(FormatUtils.formatMonth(appState.getCurrentMonth()));
        monthLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-min-width: 110px; -fx-alignment: center;");
        appState.onMonthChange(m -> monthLabel.setText(FormatUtils.formatMonth(m)));

        Button next = new Button(">");
        next.setOnAction(e -> appState.nextMonth());

        HBox monthBox = new HBox(8, prev, monthLabel, next);
        monthBox.setAlignment(Pos.CENTER);

        HBox top = new HBox(12, brand, spacer, monthBox);
        top.setAlignment(Pos.CENTER_LEFT);
        top.setPadding(new Insets(12, 20, 12, 20));
        top.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 0 1 0;");
        return top;
    }

    private VBox buildSidebar() {
        VBox topMenu = new VBox(4);
        VBox bottomMenu = new VBox(4);

        for (Map.Entry<String, Page> entry : pages.entrySet()) {
            String key = entry.getKey();
            Button btn = new Button(entry.getValue().title());
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setAlignment(Pos.CENTER_LEFT);
            btn.setOnAction(e -> navigateTo(key));
            navButtons.put(key, btn);

            if ("근로 조건 설정".equals(key)) {
                bottomMenu.getChildren().add(btn);
            } else {
                topMenu.getChildren().add(btn);
            }
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox side = new VBox(8, topMenu, spacer, bottomMenu);
        side.setPrefWidth(190);
        side.setPadding(new Insets(14));
        side.setStyle("-fx-border-color: -color-border-default; -fx-border-width: 0 1 0 0;");
        return side;
    }

    public void navigateTo(String key) {
        Page target = pages.get(key);
        if (target == null) {
            return;
        }
        activePage = target;
        for (Map.Entry<String, Button> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setStyle(
                    "-fx-alignment: CENTER_LEFT; -fx-padding: 10 14 10 14; "
                            + (active ? "-fx-font-weight: bold; -fx-background-color: -color-accent-subtle;" : "-fx-background-color: transparent;")
            );
        }
        activePage.refresh(appState.getCurrentMonth());
        centerScroll.setContent(activePage.getView());
        centerScroll.setVvalue(0);
    }

    public Parent getRoot() {
        return root;
    }
}