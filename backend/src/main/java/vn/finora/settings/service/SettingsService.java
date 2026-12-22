package vn.finora.settings.service;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.settings.dto.UpdateSettingsRequest;
import vn.finora.user.entity.UserPreferences;
import vn.finora.user.repository.UserPreferencesRepository;
import vn.finora.wallet.service.WalletService;

@Service
public class SettingsService {

    private final UserPreferencesRepository preferences;
    private final WalletService wallets;

    SettingsService(UserPreferencesRepository preferences, WalletService wallets) {
        this.preferences = preferences;
        this.wallets = wallets;
    }

    @Transactional(readOnly = true)
    public SettingsResponse get(Long userId) {
        return SettingsResponse.of(find(userId));
    }

    @Transactional
    public SettingsResponse update(Long userId, UpdateSettingsRequest request) {
        // Khoá ví trước khi đọc tuỳ chọn, để không ghi lại ví mặc định vừa bị lưu trữ hay xoá ở request khác
        if (request.defaultWalletId() != null) {
            wallets.requireActive(userId, request.defaultWalletId());
        }
        UserPreferences current = find(userId);
        UpdateSettingsRequest.Notifications groups = request.notifications();
        current.update(request.theme(), request.dateFormat(), request.numberFormat(), request.defaultWalletId(),
                Map.of("BUDGET", groups.budget(), "GOAL", groups.goal(), "RECURRING", groups.recurring()));
        return SettingsResponse.of(current);
    }

    /** Dòng tuỳ chọn được tạo cùng tài khoản, nên thiếu nghĩa là tài khoản không còn. */
    private UserPreferences find(Long userId) {
        return preferences.findById(userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
