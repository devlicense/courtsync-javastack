package com.courtsync.dto.auth;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String name;
    private String phone;
    private String avatar;
}
