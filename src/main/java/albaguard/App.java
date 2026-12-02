package albaguard;

import albaguard.report.HtmlReportService;
import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;
import albaguard.service.ReportService;
import albaguard.service.ViolationService;
import albaguard.engine.DefaultComparisonService;
import albaguard.engine.DefaultPayrollService;
import albaguard.engine.DefaultViolationService;
import albaguard.storage.JsonRecordService;
import albaguard.ui.AppState;
import albaguard.ui.MainView;
import atlantafx.base.theme.PrimerLight;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());

        // 실행 중 저장 실패 등 처리되지 않은 UncheckedIOException을 한 곳에서 알림창으로 보여 준다.
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            showErrorLater(error);
        });

        Path dataFile = Path.of("data", "albaguard.json");
        String brokenNotice = null;
        RecordService recordService;
        try {
            recordService = new JsonRecordService(dataFile);
        } catch (UncheckedIOException e) {
            Path backup = backupBrokenFile(dataFile);
            recordService = new JsonRecordService(dataFile);
            brokenNotice = "저장 파일을 읽을 수 없어 새로 시작합니다. 기존 파일은 " + backup + "에 보관했습니다.";
        }
        PayrollService payrollService = new DefaultPayrollService(recordService);
        ComparisonService comparisonService = new DefaultComparisonService(payrollService, recordService);
        ViolationService violationService = new DefaultViolationService(payrollService, recordService);
        ReportService reportService = new HtmlReportService(recordService, payrollService, comparisonService, violationService);

        AppState appState = new AppState(YearMonth.now());
        MainView mainView = new MainView(
                appState,
                recordService,
                payrollService,
                comparisonService,
                violationService,
                reportService,
                getHostServices()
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

        if (brokenNotice != null) {
            showAlertLater(Alert.AlertType.WARNING, brokenNotice);
        }
    }

    /** 깨진 저장 파일을 albaguard.json.broken-날짜시간 으로 옮겨 보관하고 그 경로를 돌려준다. */
    private static Path backupBrokenFile(Path file) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path backup = file.resolveSibling(file.getFileName() + ".broken-" + stamp);
        try {
            Files.move(file, backup);
        } catch (IOException e) {
            throw new UncheckedIOException("깨진 저장 파일을 보관할 수 없습니다: " + file, e);
        }
        return backup;
    }

    private static void showErrorLater(Throwable error) {
        Throwable t = error;
        while (t.getCause() != null && !(t instanceof UncheckedIOException)) {
            t = t.getCause();
        }
        String msg = t instanceof UncheckedIOException
                ? "파일 저장/읽기에 실패했습니다.\n" + t.getMessage()
                : "예상하지 못한 오류가 발생했습니다.\n" + t;
        showAlertLater(Alert.AlertType.ERROR, msg);
    }

    private static void showAlertLater(Alert.AlertType type, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type, message);
            alert.setHeaderText(null);
            alert.show();
        });
    }

    public static void main(String[] args) {
        launch(args);
    }
}