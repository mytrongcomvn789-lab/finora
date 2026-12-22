package vn.finora.user.dto;

import vn.finora.common.validation.FullName;

public record UpdateProfileRequest(@FullName String fullName) {

    public UpdateProfileRequest {
        fullName = fullName == null ? null : fullName.strip();
    }
}
