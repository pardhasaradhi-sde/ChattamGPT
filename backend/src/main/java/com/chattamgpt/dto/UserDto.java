package com.chattamgpt.dto;

import com.chattamgpt.enums.Role;

public record UserDto(Long id, String name, String email, Role role) {}
