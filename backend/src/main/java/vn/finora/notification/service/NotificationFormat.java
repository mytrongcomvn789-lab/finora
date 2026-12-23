package vn.finora.notification.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.user.entity.DateFormat;
import vn.finora.user.entity.NumberFormat;

/** Viết tiền và ngày theo tuỳ chọn của người dùng, giống {@code formatMoney} và {@code formatDate} ở frontend. */
record NotificationFormat(DateFormat dateFormat, NumberFormat numberFormat) {

    private static final DateTimeFormatter DAY_FIRST = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    static NotificationFormat of(SettingsResponse settings) {
        return new NotificationFormat(settings.dateFormat(), settings.numberFormat());
    }

    /** {@code 1.250.000 ₫}; dấu cách không ngắt dòng để ký hiệu tiền không bị rơi xuống dòng dưới. */
    String money(BigDecimal amount) {
        boolean dots = numberFormat == NumberFormat.DOT_GROUPING;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator(dots ? '.' : ',');
        symbols.setDecimalSeparator(dots ? ',' : '.');
        return new DecimalFormat("#,##0.##", symbols).format(amount) + "\u00A0₫";
    }

    String date(LocalDate date) {
        return dateFormat == DateFormat.DD_MM_YYYY ? DAY_FIRST.format(date) : date.toString();
    }
}
