package vn.finora.common.error;

/** Lỗi gắn với một trường của request. */
public record FieldProblem(String field, String code, String message) {
}
