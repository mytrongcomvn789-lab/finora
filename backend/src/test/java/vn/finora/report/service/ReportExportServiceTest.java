package vn.finora.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.report.dto.ExportFormat;
import vn.finora.report.dto.ExportReport;
import vn.finora.report.service.ReportExportService.ExportedFile;

class ReportExportServiceTest {

    private static final ExportCriteria ALL = new ExportCriteria(null, null, null, null, null, null, null);

    private final XlsxWriter xlsx = mock();
    private final PdfWriter pdf = mock();
    private final ReportExportService exports = new ReportExportService(mock(), xlsx, pdf);

    private ExportedFile export(long user, ExportFormat format) {
        return exports.export(user, format, ExportReport.TRANSACTIONS, ALL);
    }

    @Test
    void userCannotStartASecondExportUntilTheFirstFinishes() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        when(pdf.write(any())).thenAnswer(call -> {
            started.countDown();
            finish.await(10, TimeUnit.SECONDS);
            return new byte[] {1};
        });
        when(xlsx.write(any())).thenReturn(new byte[] {2});

        CompletableFuture<ExportedFile> first = CompletableFuture.supplyAsync(() -> export(1, ExportFormat.PDF));
        assertThat(started.await(10, TimeUnit.SECONDS)).isTrue();
        assertThatThrownBy(() -> export(1, ExportFormat.XLSX))
                .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.code()).isEqualTo(ErrorCode.EXPORT_IN_PROGRESS));
        assertThat(export(2, ExportFormat.XLSX).content()).containsExactly(2);

        finish.countDown();
        assertThat(first.get(10, TimeUnit.SECONDS).content()).containsExactly(1);
        assertThat(export(1, ExportFormat.XLSX).content()).containsExactly(2);
    }

    @Test
    void failedExportDoesNotBlockTheNextOne() {
        when(xlsx.write(any())).thenThrow(new IllegalStateException("hỏng")).thenReturn(new byte[] {2});
        assertThatThrownBy(() -> export(1, ExportFormat.XLSX)).isInstanceOf(IllegalStateException.class);
        assertThat(export(1, ExportFormat.XLSX).content()).containsExactly(2);
    }
}
