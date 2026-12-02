package albaguard;

import albaguard.report.HtmlReportService;
import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;
import albaguard.service.ReportService;
import albaguard.service.ViolationService;
import albaguard.service.fake2.FakeComparisonService;
import albaguard.service.fake2.FakePayrollService;
import albaguard.service.fake2.FakeRecordService;
import albaguard.service.fake2.FakeViolationService;
import albaguard.ui.AppState;
import albaguard.ui.MainView;
import atlantafx.base.theme.PrimerLight;
import java.time.YearMonth;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        RecordService recordService = new FakeRecordService();
        PayrollService payrollService = new FakePayrollService();
        ComparisonService comparisonService = new FakeComparisonService();
        ViolationService violationService = new FakeViolationService();
        ReportService reportService = new HtmlReportService(recordService, payrollService, comparisonService, violationService);

        AppState appState = new AppState(YearMonth.of(2026, 11));
        MainView mainView = new MainView(
                appState,
                recordService,
                payrollService,
                comparisonService,
                violationService,
                reportService
        );

        Scene scene = new Scene(mainView.getRoot(), 1180, 780);
        stage.setTitle("알바 지킴이");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(700);
        stage.show();
        
        var cssUrl = getClass().getResource("/style.css");
        System.out.println("CSS URL: " + cssUrl);
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}