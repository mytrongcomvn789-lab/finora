package vn.finora.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import vn.finora.support.Browser;
import vn.finora.support.IntegrationTest;
import vn.finora.support.MoneyFixtures;
import vn.finora.support.MutableClock;
import vn.finora.support.TestClock;

/** Hôm nay là 15/06/2026. */
@IntegrationTest
class ReportExportTest {

    private static final String JUNE = "from=2026-06-01&to=2026-06-30";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MutableClock clock;

    private MoneyFixtures money;
    private Browser browser;
    private long user;
    private long bank;
    private long cash;
    private long food;

    @BeforeEach
    void setUp() throws Exception {
        clock.set(TestClock.START);
        money = new MoneyFixtures(jdbc);
        browser = Browser.registered(mvc);
        user = MoneyFixtures.userId(browser);
        bank = money.wallet(user, "BANK", 10_000_000);
        cash = money.wallet(user, "CASH", 0);
        food = money.category(user, "Ăn uống", "EXPENSE");
    }

    private void create(String type, long wallet, Long to, Long category, String amount, String date, String title) throws Exception {
        browser.post("/api/v1/transactions", """
                {"clientRequestId": "%s", "type": "%s", "walletId": %d, "toWalletId": %s, "categoryId": %s, "amount": "%s", "transactionDate": "%s", "title": "%s"}"""
                .formatted(UUID.randomUUID(), type, wallet, to, category, amount, date, title)).andExpect(status().isCreated());
    }

    private byte[] download(String query) throws Exception {
        return browser.get("/api/v1/reports/export?format=XLSX&" + query).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
    }

    private byte[] pdf(String query) throws Exception {
        return browser.get("/api/v1/reports/export?format=PDF&" + query).andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf")).andReturn().getResponse().getContentAsByteArray();
    }

    /** Mỗi dòng bảng là một dòng chữ, các ô cách nhau bằng dấu cách. */
    private static List<String> pdfLines(byte[] file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document).lines().map(line -> line.replace('\u00A0', ' ').strip()).toList();
        }
    }

    /** Mỗi dòng nối bằng " | ", theo đúng chữ Excel hiển thị. */
    private static List<String> lines(byte[] file) throws IOException {
        DataFormatter formatter = new DataFormatter(Locale.ROOT);
        List<String> lines = new ArrayList<>();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            for (Row row : workbook.getSheetAt(0)) {
                List<String> cells = new ArrayList<>();
                for (int i = 0; i < row.getLastCellNum(); i++) {
                    cells.add(formatter.formatCellValue(row.getCell(i)));
                }
                lines.add(String.join(" | ", cells));
            }
        }
        return lines;
    }

    private static String grouped(String json, String path) {
        return String.format(Locale.ROOT, "%,d", new BigDecimal(JsonPath.<String>read(json, path)).longValueExact());
    }

    /** T-REP-3. */
    @Test
    void dashboardReportAndFileShowTheSameNumbers() throws Exception {
        create("INCOME", bank, null, money.category(user, "Lương", "INCOME"), "18000001", "2026-06-05", "");
        create("EXPENSE", bank, null, food, "3400002", "2026-06-06", "");
        create("TRANSFER", bank, cash, null, "7", "2026-06-06", "");
        money.adjust(user, cash, 9);

        String overview = browser.get("/api/v1/reports/overview?range=THIS_MONTH").andReturn().getResponse().getContentAsString();
        String report = browser.get("/api/v1/reports/income-expense?" + JUNE).andReturn().getResponse().getContentAsString();
        for (String path : List.of("$.totalIncome", "$.totalExpense", "$.netCashFlow")) {
            assertThat(JsonPath.<String>read(report, path)).isEqualTo(JsonPath.<String>read(overview, path));
        }
        assertThat(lines(download("report=INCOME_EXPENSE&" + JUNE)))
                .contains("Báo cáo thu chi", "Thời gian: 01/06/2026 – 30/06/2026", "Ngày xuất: 15/06/2026",
                        "Tổng thu | " + grouped(overview, "$.totalIncome"), "Tổng chi | " + grouped(overview, "$.totalExpense"),
                        "Dòng tiền ròng | 14,599,999", "Ngày | Thu | Chi | Ròng", "06/06/2026 | 0 | 3,400,002 | -3,400,002",
                        "Tổng | 18,000,001 | 3,400,002 | 14,599,999")
                .hasSize(3 + 3 + 1 + 30 + 1);
        assertThat(lines(download("report=CATEGORY&categoryType=EXPENSE&" + JUNE)))
                .contains("Chi tiêu theo danh mục", "Tổng chi | 3,400,002", "Ăn uống | 1 | 3,400,002 | 100.00%", "Tổng | 1 | 3,400,002");
        assertThat(lines(download("report=CASH_FLOW&groupBy=MONTH&from=2026-05-01&to=2026-06-30&type=EXPENSE&walletId=" + bank)))
                .contains("Ví: Ví BANK", "Loại: Chi", "Tháng | Thu | Chi | Ròng | Luỹ kế", "05/2026 | 0 | 0 | 0 | 0",
                        "06/2026 | 0 | 3,400,002 | -3,400,002 | -3,400,002");
    }

    @Test
    void walletFileListsEveryMovement() throws Exception {
        create("TRANSFER", bank, cash, null, "1000000", "2026-06-10", "Rút tiền mặt");
        create("EXPENSE", cash, null, food, "30000", "2026-06-11", "Phở");
        assertThat(lines(download("report=WALLET&walletId=%d&from=2026-06-02&to=2026-06-30".formatted(cash))))
                .contains("Báo cáo ví Ví CASH", "Số dư đầu kỳ | 0", "Tổng vào | 1,000,000", "Tổng ra | 30,000", "Số dư cuối kỳ | 970,000",
                        "Trong đó: Chi | -30,000", "10/06/2026 | Chuyển tiền | Rút tiền mặt | 1,000,000 | 1,000,000",
                        "11/06/2026 | Chi | Phở | -30,000 | 970,000");
        Browser.registered(mvc).get("/api/v1/reports/export?format=XLSX&report=WALLET&walletId=%d&%s".formatted(cash, JUNE))
                .andExpect(status().isNotFound());
    }

    @Test
    void transactionFileUsesTheListFiltersAndUserDateFormat() throws Exception {
        jdbc.update("UPDATE user_preferences SET date_format = 'YYYY_MM_DD' WHERE user_id = ?", user);
        create("EXPENSE", bank, null, food, "50000", "2026-06-10", "Phở bò");
        create("EXPENSE", bank, null, food, "45000", "2026-06-12", "phở gà");
        create("EXPENSE", bank, null, food, "99000", "2026-06-12", "Bún chả");
        create("TRANSFER", bank, cash, null, "1", "2026-06-12", "phở chung");
        List<String> lines = lines(download("report=TRANSACTIONS&q=phở&type=EXPENSE&minAmount=100&sort=amount,asc&walletId=" + bank));
        assertThat(lines).contains("Thời gian: Tất cả", "Ví: Ví BANK", "Loại: Chi", "Số tiền từ: 100\u00A0₫", "Từ khoá: phở", "Số giao dịch: 2");
        assertThat(lines.subList(lines.size() - 2, lines.size())).containsExactly(
                "2026-06-12 | Chi | phở gà | Ăn uống | Ví BANK |  | 45,000", "2026-06-10 | Chi | Phở bò | Ăn uống | Ví BANK |  | 50,000");
    }

    /** T-REP-4. */
    @Test
    void pdfShowsVietnameseTextAndTheSameNumbers() throws Exception {
        create("INCOME", bank, null, money.category(user, "Lương", "INCOME"), "18000001", "2026-06-05", "");
        create("EXPENSE", bank, null, food, "3400002", "2026-06-06", "");
        byte[] file = pdf("report=INCOME_EXPENSE&" + JUNE);
        assertThat(pdfLines(file)).contains("Báo cáo thu chi", "Thời gian: 01/06/2026 – 30/06/2026", "Ngày xuất: 15/06/2026",
                "Tổng thu 18.000.001 ₫", "Tổng chi 3.400.002 ₫", "Dòng tiền ròng 14.599.999 ₫", "Ngày Thu Chi Ròng",
                "06/06/2026 0 3.400.002 -3.400.002", "Tổng 18.000.001 3.400.002 14.599.999", "Số tiền trong bảng tính bằng đồng (₫).");
        try (PDDocument document = Loader.loadPDF(file)) {
            assertThat(document.getDocumentInformation().getTitle()).isEqualTo("Báo cáo thu chi");
            for (COSName name : document.getPage(0).getResources().getFontNames()) {
                PDFont font = document.getPage(0).getResources().getFont(name);
                assertThat(font.isEmbedded()).as(font.getName()).isTrue();
            }
        }
        assertThat(pdfLines(pdf("report=CATEGORY&categoryType=EXPENSE&" + JUNE))).contains("Chi tiêu theo danh mục", "Ăn uống 1 3.400.002 100%");
    }

    @Test
    void pdfFollowsUserFormatsAndRepeatsTheHeaderOnEveryLandscapePage() throws Exception {
        jdbc.update("UPDATE user_preferences SET date_format = 'YYYY_MM_DD', number_format = 'COMMA_GROUPING' WHERE user_id = ?", user);
        for (int i = 0; i < 40; i++) {
            create("EXPENSE", cash, null, food, "1250000", "2026-06-10", "Phở số " + i);
        }
        byte[] file = pdf("report=TRANSACTIONS&walletId=" + cash);
        assertThat(pdfLines(file)).contains("2026-06-10 Chi Phở số 39 Ăn uống Ví CASH 1,250,000");
        try (PDDocument document = Loader.loadPDF(file)) {
            int pages = document.getNumberOfPages();
            assertThat(pages).isGreaterThan(1);
            assertThat(document.getPage(0).getMediaBox().getWidth()).isGreaterThan(document.getPage(0).getMediaBox().getHeight());
            assertThat(pdfLines(file).stream().filter(line -> line.startsWith("Ngày Loại Tên giao dịch"))).hasSize(pages);
            assertThat(pdfLines(file)).anyMatch(line -> line.contains("Trang " + pages + " / " + pages));
        }
        assertThat(pdfLines(pdf("report=CASH_FLOW&groupBy=MONTH&" + JUNE))).contains("2026-06 0 50,000,000 -50,000,000 -50,000,000");
    }

    /** Người dùng gõ gì vào tên giao dịch thì file vẫn phải tạo được, và chữ đó không thành HTML. */
    @Test
    void pdfSurvivesAnyTitle() throws Exception {
        create("EXPENSE", cash, null, food, "1", "2026-06-10", "<b>A&B</b> \\u0001x");
        create("EXPENSE", cash, null, food, "2", "2026-06-11", "Bie\u0302\u0301u 🎁\uFE0F mẹ");
        create("EXPENSE", cash, null, food, "3", "2026-06-12", "A".repeat(100));
        assertThat(pdfLines(pdf("report=TRANSACTIONS&walletId=" + cash))).contains("10/06/2026 Chi <b>A&B</b> x Ăn uống Ví CASH 1",
                "11/06/2026 Chi Biếu ? mẹ Ăn uống Ví CASH 2");
        assertThat(pdfLines(pdf("report=TRANSACTIONS&q=khongco"))).contains("Danh sách giao dịch", "Không có dữ liệu phù hợp với bộ lọc.");
    }

    @Test
    void textIsNeverAFormulaAndHugeAmountsKeepEveryDigit() throws Exception {
        create("INCOME", bank, null, money.category(user, "Lương", "INCOME"), "12345678901234567", "2026-06-10", "=1+1");
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(download("report=TRANSACTIONS&type=INCOME")))) {
            Sheet sheet = workbook.getSheetAt(0);
            Cell title = sheet.getRow(sheet.getLastRowNum()).getCell(2);
            assertThat(title.getCellType()).isEqualTo(CellType.STRING);
            assertThat(title.getStringCellValue()).isEqualTo("=1+1");
            assertThat(sheet.getRow(sheet.getLastRowNum()).getCell(6).getStringCellValue()).isEqualTo("12345678901234567");
        }
    }

    @Test
    void refusesMoreThanTenThousandRowsInsteadOfCuttingThem() throws Exception {
        String insert = """
                WITH added AS (
                    INSERT INTO transactions (user_id, type, wallet_id, category_id, amount, transaction_date)
                    SELECT ?, 'EXPENSE', ?, ?, 1, '2026-06-10' FROM generate_series(1, ?) RETURNING id)
                INSERT INTO ledger_entries (user_id, transaction_id, wallet_id, amount, entry_date)
                SELECT ?, id, ?, -1, '2026-06-10' FROM added""";
        jdbc.update(insert, user, cash, food, 10_000, user, cash);
        assertThat(lines(download("report=TRANSACTIONS&walletId=" + cash))).contains("Số giao dịch: 10000").hasSizeGreaterThan(10_000);
        jdbc.update(insert, user, cash, food, 1, user, cash);
        for (String report : List.of("TRANSACTIONS", "WALLET")) {
            browser.get("/api/v1/reports/export?format=XLSX&report=%s&walletId=%d&%s".formatted(report, cash, JUNE))
                    .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("REPORT_RANGE_TOO_LARGE"));
        }
        // Trả lại số dư đúng để đối soát của các test khác không thấy lệch
        jdbc.update("DELETE FROM transactions WHERE user_id = ? AND amount = 1", user);
    }

    @ParameterizedTest
    @CsvSource({
            "INCOME_EXPENSE, from=2026-06-01&to=2026-06-30, finora-income-expense-2026-06-01-2026-06-30.xlsx",
            "TRANSACTIONS, '', finora-transactions.xlsx"})
    void fileNameTellsWhatIsInside(String report, String query, String name) throws Exception {
        browser.get("/api/v1/reports/export?format=XLSX&report=" + report + "&" + query).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"" + name + "\""))
                .andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    @ParameterizedTest
    @CsvSource({
            "format=DOCX&report=CASH_FLOW&from=2026-06-01&to=2026-06-30, format",
            "format=XLSX, report",
            "format=XLSX&report=INCOME_EXPENSE, from",
            "format=XLSX&report=CATEGORY&from=2026-06-01&to=2026-06-30, categoryType",
            "format=XLSX&report=WALLET&from=2026-06-01&to=2026-06-30, walletId",
            "format=XLSX&report=TRANSACTIONS&walletId=1&walletId=2, walletId",
            "format=XLSX&report=TRANSACTIONS&sort=note, sort"})
    void rejectsBadParameters(String query, String field) throws Exception {
        browser.get("/api/v1/reports/export?" + query).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED")).andExpect(jsonPath("$.errors[0].field").value(field));
    }

    @Test
    void requiresLogin() throws Exception {
        new Browser(mvc).get("/api/v1/reports/export?format=XLSX&report=TRANSACTIONS").andExpect(status().isUnauthorized());
    }

    @Test
    void eleventhExportInAMinuteIsRefusedForThatUserOnly() throws Exception {
        for (int i = 0; i < 10; i++) {
            download("report=CATEGORY&categoryType=EXPENSE&from=2026-06-01&to=2026-06-30");
        }
        browser.get("/api/v1/reports/export?format=PDF&report=CATEGORY&categoryType=EXPENSE&from=2026-06-01&to=2026-06-30")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "6"))
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
        browser = Browser.registered(mvc);
        download("report=CATEGORY&categoryType=EXPENSE&from=2026-06-01&to=2026-06-30");
    }
}
