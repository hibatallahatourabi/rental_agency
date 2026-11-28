package ma.uir.awd.service.facade;

import ma.uir.awd.entity.AppUser;

import java.util.List;

public interface IUserService {
    /** Public sign-up: always creates a CUSTOMER. */
    AppUser register(AppUser user, String rawPassword);
    /** Administrator creates a user with any role. */
    AppUser create(AppUser user, String rawPassword);
    AppUser update(Long id, AppUser changes, String rawPasswordOrNull);
    void delete(Long id, String actingUsername);
    List<AppUser> findAll();
    AppUser findById(Long id);
    AppUser findByUsername(String username);
}
