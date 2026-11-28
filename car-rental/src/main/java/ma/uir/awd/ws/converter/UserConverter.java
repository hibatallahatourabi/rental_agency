package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.AppUser;
import ma.uir.awd.ws.dto.RegisterRequest;
import ma.uir.awd.ws.dto.UserDto;
import ma.uir.awd.ws.dto.UserRequest;
import org.springframework.stereotype.Component;

@Component
public class UserConverter {

    public UserDto toDto(AppUser u) {
        return new UserDto(u.getId(), u.getUsername(), u.getEmail(), u.getFullName(), u.getRole(), u.isEnabled());
    }

    public AppUser toEntity(UserRequest r) {
        AppUser u = new AppUser();
        u.setUsername(r.username().trim());
        u.setEmail(r.email().trim().toLowerCase());
        u.setFullName(r.fullName().trim());
        u.setRole(r.role());
        u.setEnabled(r.enabled() == null || r.enabled());
        return u;
    }

    public AppUser toEntity(RegisterRequest r) {
        AppUser u = new AppUser();
        u.setUsername(r.username().trim());
        u.setEmail(r.email().trim().toLowerCase());
        u.setFullName(r.fullName().trim());
        return u;
    }
}
