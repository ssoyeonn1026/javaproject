package albaguard.report;

import albaguard.domain.ComparisonResult;
import albaguard.domain.Contract;
import albaguard.domain.Deduction;
import albaguard.domain.PayLine;
import albaguard.domain.PayrollResult;
import albaguard.domain.Violation;
import albaguard.domain.WorkRecord;
import albaguard.service.ComparisonService;
import albaguard.service.PayrollService;
import albaguard.service.RecordService;
import albaguard.service.ReportService;
import albaguard.service.ViolationService;
import albaguard.ui.FormatUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public class HtmlReportService implements ReportService {

    private final RecordService recordService;
    private final PayrollService payrollService;
    private final ComparisonService comparisonService;
    private final ViolationService violationService;

    public HtmlReportService(
            RecordService recordService,
            PayrollService payrollService,
            ComparisonService comparisonService,
            ViolationService violationService
    ) {
        this.recordService = recordService;
        this.payrollService = payrollService;
        this.comparisonService = comparisonService;
        this.violationService = violationService;
    }

    @Override
    public Path export(YearMonth from, YearMonth to, Path dir) {
        try {
            Files.createDirectories(dir);
            Path out = dir.resolve("report-" + from + "-to-" + to + ".html");

            StringBuilder sb = new StringBuilder();
            sb.append("<!DOCTYPE html><html lang='ko'><head><meta charset='UTF-8'>")
                    .append("<title>알바 지킴이 리포트</title>")
                    .append("<style>body{font-family:sans-serif;margin:24px;}table{border-collapse:collapse;width:100%;margin-bottom:16px;}th,td{border:1px solid #ccc;padding:8px;text-align:left;}</style>")
                    .append("</head><body>");
            sb.append("<h1>알바 지킴이 리포트 (").append(from).append(" ~ ").append(to).append(")</h1>");

            Optional<Contract> cOpt = recordService.getContract();
            if (cOpt.isPresent()) {
                Contract c = cOpt.get();
                sb.append("<p>근무지: <strong>").append(escape(c.workplaceName()))
                        .append("</strong> | 시급: <strong>").append(FormatUtils.won(c.hourlyWage()))
                        .append("</strong> | 사업장 규모: <strong>").append(c.businessSize().label()).append("</strong></p>");
            }

            YearMonth cur = from;
            while (!cur.isAfter(to)) {
                sb.append("<h2>").append(FormatUtils.formatMonth(cur)).append("</h2>");

                PayrollResult pay = payrollService.calculate(cur);
                sb.append("<p>총 근무시간: ").append(FormatUtils.minutesToHourMinute(pay.totalWorkMinutes()))
                        .append(" | 법정 급여 합계: <strong>").append(FormatUtils.won(pay.total())).append("</strong></p>");

                sb.append("<table><tr><th>항목</th><th>금액</th><th>계산 내역</th></tr>");
                for (PayLine line : pay.lines()) {
                    sb.append("<tr><td>").append(line.item().label()).append("</td><td>")
                            .append(FormatUtils.won(line.amount())).append("</td><td>")
                            .append(escape(line.description())).append("</td></tr>");
                }
                sb.append("</table>");

                Optional<ComparisonResult> compOpt = comparisonService.compare(cur);
                if (compOpt.isPresent()) {
                    ComparisonResult comp = compOpt.get();
                    sb.append("<p>받은 금액: ").append(FormatUtils.won(comp.receivedTotal()))
                            .append(" | 공제: ").append(FormatUtils.won(comp.deductionTotal()))
                            .append(" | 차액: <strong>").append(FormatUtils.signedWon(comp.difference())).append("</strong></p>");
                }

                List<WorkRecord> recs = recordService.getRecords(cur);
                sb.append("<h3>근무 기록</h3><table><tr><th>날짜</th><th>출퇴근</th><th>휴게</th><th>메모</th></tr>");
                for (WorkRecord r : recs) {
                    sb.append("<tr><td>").append(r.date()).append("</td><td>")
                            .append(FormatUtils.formatTime(r.clockIn())).append(" ~ ").append(FormatUtils.formatTime(r.clockOut()))
                            .append("</td><td>").append(r.breakMinutes()).append("분</td><td>")
                            .append(escape(r.memo())).append("</td></tr>");
                }
                sb.append("</table>");

                List<Deduction> deds = recordService.getDeductions(cur);
                if (!deds.isEmpty()) {
                    sb.append("<h3>공제 기록</h3><table><tr><th>날짜</th><th>금액</th><th>사유</th></tr>");
                    for (Deduction d : deds) {
                        sb.append("<tr><td>").append(d.date()).append("</td><td>")
                                .append(FormatUtils.won(d.amount())).append("</td><td>")
                                .append(escape(d.reason())).append("</td></tr>");
                    }
                    sb.append("</table>");
                }

                List<Violation> viols = violationService.detect(cur);
                sb.append("<h3>위반 알림</h3>");
                if (viols.isEmpty()) {
                    sb.append("<p>위반 0건</p>");
                } else {
                    sb.append("<ul>");
                    for (Violation v : viols) {
                        sb.append("<li>[").append(v.type().label()).append("] ")
                                .append(escape(v.message())).append(" (").append(escape(v.legalBasis())).append(")</li>");
                    }
                    sb.append("</ul>");
                }

                cur = cur.plusMonths(1);
            }

            sb.append("</body></html>");
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
            return out;
        } catch (IOException e) {
            throw new RuntimeException("리포트 저장 중 오류가 발생했습니다.", e);
        }
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}