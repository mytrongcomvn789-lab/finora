package vn.finora.user.dto;

import java.time.OffsetDateTime;
import java.util.Locale;
import vn.finora.common.time.AppClock;
import vn.finora.user.entity.User;

/** {@code avatarUrl} luôn null cho tới khi có tính năng ảnh đại diện. */
public record CurrentUserResponse(Long id, String email, String fullName, String initials, String avatarUrl, OffsetDateTime createdAt) {

    public static CurrentUserResponse of(User user) {
        return new CurrentUserResponse(user.getId(), user.getEmail(), user.getFullName(), initials(user.getFullName()), null,
                user.getCreatedAt().atZone(AppClock.ZONE).toOffsetDateTime());
    }

    /** Chữ cái đầu của từ đầu và từ cuối: "Nguyễn Văn An" thành "NA", "An" thành "A". */
    static String initials(String fullName) {
        String[] words = fullName.strip().split("\\s+");
        String first = firstLetter(words[0]);
        return (words.length == 1 ? first : first + firstLetter(words[words.length - 1])).toUpperCase(Locale.ROOT);
    }

    private static String firstLetter(String word) {
        return word.isEmpty() ? "" : word.substring(0, word.offsetByCodePoints(0, 1));
    }
}
