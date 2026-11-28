package ma.uir.awd.ws.dto;

import ma.uir.awd.entity.Role;

public record UserDto(Long id, String username, String email, String fullName, Role role, boolean enabled) { }
