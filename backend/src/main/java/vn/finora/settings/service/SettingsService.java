package vn.finora.settings.service;

import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.finora.common.error.ApiException;
import vn.finora.common.error.ErrorCode;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.settings.dto.UpdateSettingsRequest;
import vn.finora.user.entity.UserPreferences;
import vn.finora.user.repository.UserPreferencesRepository;
import vn.finora.wallet.entity.WalletStatus;
import vn.finora.wallet.repository.WalletRepository;

@Service
public class SettingsService {

    private final UserPreferencesRepository preferences;
    private final WalletRepository wallets;

    SettingsService(UserPreferencesRepository preferences, WalletRepository wallets) {
        this.preferences = preferences;
        this.wallets = wallets;
    }

    @Transactional(readOnly = true)
    public SettingsResponse get(Long userId) {
        return SettingsResponse.of(find(userId));
    }

    @Transactional
    public SettingsResponse update(Long userId, UpdateSettingsRequest request) {
        UserPreferences current = find(userId);
        if (request.defaultWalletId() != null && !Objects.equals(request.defaultWalletId(), current.getDefaultWalletId())) {
            requireActiveWallet(userId, request.defaultWalletId());
        }
        UpdateSettingsRequest.Notifications groups = request.notifications();
        current.update(request.theme(), request.dateFormat(), request.numberFormat(), request.defaultWalletId(),
                Map.of("BUDGET", groups.budget(), "GOAL", groups.goal(), "RECURRING", groups.recurring()));
        return SettingsResponse.of(current);
    }

    private void requireActiveWallet(Long userId, Long walletId) {
        WalletStatus status = wallets.findByIdAndUserId(walletId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND)).getStatus();
        if (status != WalletStatus.ACTIVE) {
            throw new ApiException(ErrorCode.WALLET_ARCHIVED);
        }
    }

    /** Dòng tuỳ chọn được tạo cùng tài khoản, nên thiếu nghĩa là tài khoản không còn. */
    private UserPreferences find(Long userId) {
        return preferences.findById(userId).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}
