package vn.finora.common.validation;

public final class Texts {

    private Texts() {
    }

    /** Bỏ khoảng trắng hai đầu; chuỗi trống thành null. */
    public static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
