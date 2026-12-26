package com.MoonCrest.journalApp.dto;

import com.MoonCrest.journalApp.Entity.Role;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class UserResponse {

    private String userName;
    private Role role;
}
