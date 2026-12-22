package vn.finora.wallet.controller;

import jakarta.validation.Valid;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.common.web.StatusFilter;
import vn.finora.wallet.dto.CreateWalletRequest;
import vn.finora.wallet.dto.UpdateWalletRequest;
import vn.finora.wallet.dto.WalletListResponse;
import vn.finora.wallet.dto.WalletResponse;
import vn.finora.wallet.entity.WalletType;
import vn.finora.wallet.service.WalletService;

@RestController
@RequestMapping("/api/v1/wallets")
public class WalletController {

    private final WalletService wallets;

    WalletController(WalletService wallets) {
        this.wallets = wallets;
    }

    @GetMapping
    WalletListResponse list(@AuthenticatedUserId Long userId, @RequestParam(defaultValue = "ACTIVE") StatusFilter status,
            @RequestParam(defaultValue = "") Set<WalletType> type) {
        return wallets.list(userId, status, type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WalletResponse create(@AuthenticatedUserId Long userId, @Valid @RequestBody CreateWalletRequest body) {
        return wallets.create(userId, body);
    }

    @GetMapping("/{id}")
    WalletResponse get(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return wallets.get(userId, id);
    }

    @PutMapping("/{id}")
    WalletResponse update(@AuthenticatedUserId Long userId, @PathVariable Long id, @Valid @RequestBody UpdateWalletRequest body) {
        return wallets.update(userId, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        wallets.delete(userId, id);
    }

    @PostMapping("/{id}/archive")
    WalletResponse archive(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return wallets.archive(userId, id);
    }

    @PostMapping("/{id}/unarchive")
    WalletResponse unarchive(@AuthenticatedUserId Long userId, @PathVariable Long id) {
        return wallets.unarchive(userId, id);
    }
}
