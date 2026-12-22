package vn.finora.category.service;

import java.util.Set;

/** Icon lucide được chọn cho danh mục. Phải trùng danh sách trong docs/UI_GUIDELINES.md §11. */
final class CategoryIcons {

    static final Set<String> ALLOWED = Set.of(
            "utensils", "coffee", "beer", "shopping-cart", "shopping-bag", "shirt",
            "car", "bus", "bike", "fuel", "plane",
            "house", "bed", "lamp", "receipt", "zap", "droplets", "wifi", "smartphone",
            "tv", "gamepad-2", "clapperboard", "music",
            "book-open", "graduation-cap", "baby", "paw-print",
            "heart-pulse", "pill", "dumbbell", "sparkles", "scissors",
            "gift", "heart-handshake",
            "wallet", "banknote", "piggy-bank", "landmark", "trending-up", "briefcase", "laptop", "store", "wrench",
            "circle-ellipsis");

    private CategoryIcons() {
    }
}
