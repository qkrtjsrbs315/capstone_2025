package com.smu.capstone.global.enums;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum RoleType {
    ADMIN(0, "ADMIN"),
    USER(1, "USER");

    private final Integer value;

    private final String roleType;

    @JsonValue
    public String getRoleType() {
        return this.roleType;
    }

}
