package albaguard.ui.pages;

import albaguard.service.ReportService;
import albaguard.ui.FormatUtils;
import albaguard.ui.Page;
import java.io.File;
import javafx.application.HostServices;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.stream.Stream;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

public class ReportPage implements Page {

    private final ReportService reportService;
    private final HostServices hostServices;

    private final VBox root = new VBox(16);
    private final ComboBox<String> formatCombo = new ComboBox<>();
    private final TextArea previewArea = new TextArea();
    private final Label statusLabel = new Label("");

    private YearMonth currentMonth = YearMonth.now();

    public ReportPage(ReportService reportService, HostServices hostServices) {
        this.reportService = reportService;
        this.hostServices = hostServices;
        buildView();
        refresh(currentMonth);
    }

    @Override
    public String title() {
        return "리포트 내보내기";
    }

    @Override
    public Parent getView() {
        return root;
    }

    @Override
    public void refresh(YearMonth month) {
        if (month != null) {
            this.currentMonth = month;
        }
        refreshPreview();
    }

    private void buildView() {
        root.setPadding(new Insets(24));

        Label titleLabel = new Label("증빙 리포트 생성 및 내보내기");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        Label descLabel = new Label("선택한 월의 증빙 리포트 미리보기를 확인하고 파일로 저장합니다.");
        descLabel.setStyle("-fx-text-fill: -color-fg-muted;");

        formatCombo.getItems().addAll("HTML", "TXT");
        formatCombo.setValue("HTML");
        formatCombo.setOnAction(e -> refreshPreview());

        Button refreshBtn = new Button("미리보기 새로고침");
        refreshBtn.setOnAction(e -> refreshPreview());

        Button saveBtn = new Button("파일로 저장");
        saveBtn.setStyle("-fx-font-weight: bold;");
        saveBtn.setOnAction(e -> exportReport());

        Button browserBtn = new Button("브라우저로 열기");
        browserBtn.setOnAction(e -> openInBrowser());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox toolbar = new HBox(10, new Label("형식:"), formatCombo, refreshBtn, spacer, browserBtn, saveBtn);
        toolbar.setAlignment(Pos.CENTER_LEFT);

        previewArea.setEditable(false);
        previewArea.setWrapText(true);
        previewArea.setStyle("-fx-font-family: 'Consolas', 'Malgun Gothic', monospace; -fx-font-size: 13px;");
        VBox.setVgrow(previewArea, Priority.ALWAYS);

        statusLabel.setStyle("-fx-text-fill: -color-fg-muted;");

        root.getChildren().addAll(titleLabel, descLabel, toolbar, previewArea, statusLabel);
    }

    private String buildPreviewContent(String format) {
        String monthText = FormatUtils.formatMonth(currentMonth);
        if ("HTML".equalsIgnoreCase(format)) {
            return """
                    <!DOCTYPE html>
                    <html lang="ko">
                    <head>
                      <meta charset="UTF-8">
                      <title>알바 지킴이 리포트 - %s</title>
                    </head>
                    <body>
                      <h2>알바 지킴이 증빙 리포트 (%s)</h2>
                      <p>대상 기간: %s ~ %s</p>
                      <p>'파일로 저장' 버튼을 누르면 리포트가 생성되어 지정한 위치에 저장됩니다.</p>
                    </body>
                    </html>
                    """.formatted(monthText, monthText, currentMonth, currentMonth);
        }
        return """
                ========================================
                알바 지킴이 증빙 리포트 (%s)
                ========================================
                대상 기간: %s ~ %s
                '파일로 저장' 버튼을 누르면 리포트가 생성되어 지정한 위치에 저장됩니다.
                """.formatted(monthText, currentMonth, currentMonth);
    }

    private void refreshPreview() {
        try {
            String format = formatCombo.getValue();
            previewArea.setText(buildPreviewContent(format));
            statusLabel.setText("미리보기가 업데이트되었습니다. (" + FormatUtils.formatMonth(currentMonth) + ")");
        } catch (Exception ex) {
            previewArea.setText("");
            statusLabel.setText("미리보기 생성 중 오류가 발생했습니다: " + ex.getMessage());
        }
    }

    /** HTML 리포트를 임시 폴더에 만들어 기본 브라우저로 연다. 브라우저가 파일을 읽어야 하므로 즉시 지우지 않는다. */
    private void openInBrowser() {
        try {
            Path tempDir = Files.createTempDirectory("albaguard-report-");
            Path exported = reportService.export(currentMonth, currentMonth, tempDir);
            Path file = resolveExportedFile(exported, tempDir, true);
            if (file == null || !Files.exists(file)) {
                throw new IllegalStateException("내보내기 결과 파일을 찾을 수 없습니다.");
            }
            hostServices.showDocument(file.toUri().toString());
            statusLabel.setText("브라우저로 열었습니다: " + file);
        } catch (Exception ex) {
            statusLabel.setText("브라우저 열기 실패: " + ex.getMessage());
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("열기 오류");
            alert.setHeaderText("리포트를 브라우저로 여는 중 문제가 발생했습니다.");
            alert.setContentText(ex.getMessage() != null ? ex.getMessage() : ex.toString());
            alert.showAndWait();
        }
    }

    private void exportReport() {
        String format = formatCombo.getValue();
        boolean isHtml = "HTML".equalsIgnoreCase(format);

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("증빙 리포트 저장");
        fileChooser.setInitialFileName("albaguard-report-" + currentMonth + (isHtml ? ".html" : ".txt"));
        fileChooser.getExtensionFilters().add(
                isHtml
                        ? new FileChooser.ExtensionFilter("HTML 파일 (*.html)", "*.html")
                        : new FileChooser.ExtensionFilter("텍스트 파일 (*.txt)", "*.txt")
        );

        File targetFile = fileChooser.showSaveDialog(root.getScene() != null ? root.getScene().getWindow() : null);
        if (targetFile == null) {
            return;
        }

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("albaguard-report-");
            Path exported = reportService.export(currentMonth, currentMonth, tempDir);

            Path sourceFile = resolveExportedFile(exported, tempDir, isHtml);
            if (sourceFile == null || !Files.exists(sourceFile)) {
                throw new IllegalStateException("내보내기 결과 파일을 찾을 수 없습니다.");
            }

            Path targetPath = targetFile.toPath();
            Files.copy(sourceFile, targetPath, StandardCopyOption.REPLACE_EXISTING);

            statusLabel.setText("저장 완료: " + targetPath);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("저장 완료");
            alert.setHeaderText(null);
            alert.setContentText("리포트가 저장되었습니다.\n" + targetPath);
            alert.showAndWait();
        } catch (Exception ex) {
            statusLabel.setText("저장 실패: " + ex.getMessage());

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("저장 오류");
            alert.setHeaderText("리포트 저장 중 문제가 발생했습니다.");
            alert.setContentText(ex.getMessage() != null ? ex.getMessage() : ex.toString());
            alert.showAndWait();
        } finally {
            deleteQuietly(tempDir);
        }
    }

    private Path resolveExportedFile(Path exported, Path tempDir, boolean isHtml) throws Exception {
        if (exported != null && Files.isRegularFile(exported)) {
            return exported;
        }
        Path searchRoot = (exported != null && Files.isDirectory(exported)) ? exported : tempDir;
        if (searchRoot == null || !Files.exists(searchRoot)) {
            return null;
        }
        String preferredExt = isHtml ? ".html" : ".txt";
        try (Stream<Path> walk = Files.walk(searchRoot)) {
            return walk.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(p -> !p.getFileName().toString().toLowerCase().endsWith(preferredExt)))
                    .findFirst()
                    .orElse(null);
        }
    }

    private void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (Exception ignored) {
                }
            });
        } catch (Exception ignored) {
        }
    }
}