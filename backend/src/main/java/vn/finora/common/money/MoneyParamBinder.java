package vn.finora.common.money;

import java.beans.PropertyEditorSupport;
import java.math.BigDecimal;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;

/**
 * Số tiền trên URL theo cùng định dạng với JSON. Phải là property editor: nếu dùng {@code Converter} thì khi nó từ chối,
 * Spring thử tiếp bộ đọc số mặc định và nhận cả "1.5" hay "1e3".
 */
@ControllerAdvice
class MoneyParamBinder {

    @InitBinder
    void bind(WebDataBinder binder) {
        binder.registerCustomEditor(BigDecimal.class, new PropertyEditorSupport() {
            @Override
            public void setAsText(String text) {
                setValue(text.isEmpty() ? null : MoneyJson.parse(text).orElseThrow(() -> new IllegalArgumentException("invalid money")));
            }
        });
    }
}
