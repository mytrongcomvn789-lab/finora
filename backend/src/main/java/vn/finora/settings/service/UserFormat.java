package vn.finora.settings.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.user.entity.DateFormat;
import vn.finora.user.entity.NumberFormat;

/** Viết tiền và ngày theo tuỳ chọn của người dùng, giống {@code formatMoney} và {@code formatDate} ở frontend. */
public record UserFormat(DateFormat dateFormat, NumberFormat numberFormat) {

    private static final DateTimeFormatter DAY_FIRST = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH_FIRST = DateTimeFormatter.ofPattern("MM/yyyy");

    public static UserFormat of(SettingsResponse settings) {
        return new UserFormat(settings.dateFormat(), settings.numberFormat());
    }

    /** {@code 1.250.000 ₫}; dấu cách không ngắt dòng để ký hiệu tiền không bị rơi xuống dòng dưới. */
    public String money(BigDecimal amount) {
        return number(amount) + "\u00A0₫";
    }

    /** {@code 1.250.000}, tối đa 2 chữ số thập phân. */
    public String number(BigDecimal amount) {
        boolean dots = numberFormat == NumberFormat.DOT_GROUPING;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(dots ? '.' : ',');
        symbols.setDecimalSeparator(dots ? ',' : '.');
        return new DecimalFormat("#,##0.##", symbols).format(amount);
    }

    public String date(LocalDate date) {
        return dateFormat == DateFormat.DD_MM_YYYY ? DAY_FIRST.format(date) : date.toString();
    }

    public String month(LocalDate date) {
        return dateFormat == DateFormat.DD_MM_YYYY ? MONTH_FIRST.format(date) : YearMonth.from(date).toString();
    }
}
