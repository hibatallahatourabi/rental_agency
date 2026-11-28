package ma.uir.awd.service.impl;

import ma.uir.awd.dao.UserDao;
import ma.uir.awd.entity.AppUser;
import ma.uir.awd.entity.Role;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.IUserService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UserServiceImpl implements IUserService {

    private final UserDao userDao;
    private final PasswordEncoder encoder;

    public UserServiceImpl(UserDao userDao, PasswordEncoder encoder) {
        this.userDao = userDao;
        this.encoder = encoder;
    }

    @Override
    public AppUser register(AppUser user, String rawPassword) {
        user.setRole(Role.CUSTOMER);
        user.setEnabled(true);
        return create(user, rawPassword);
    }

    @Override
    public AppUser create(AppUser user, String rawPassword) {
        if (rawPassword == null || rawPassword.length() < 6)
            throw new BusinessException("Password must have at least 6 characters");
        assertUnique(user, null);
        user.setPasswordHash(encoder.encode(rawPassword));   // BCrypt, never stored in clear text
        return userDao.save(user);
    }

    @Override
    public AppUser update(Long id, AppUser changes, String rawPasswordOrNull) {
        AppUser u = findById(id);
        assertUnique(changes, id);
        u.setUsername(changes.getUsername());
        u.setEmail(changes.getEmail());
        u.setFullName(changes.getFullName());
        u.setRole(changes.getRole());
        u.setEnabled(changes.isEnabled());
        if (rawPasswordOrNull != null && !rawPasswordOrNull.isBlank()) {
            if (rawPasswordOrNull.length() < 6) throw new BusinessException("Password must have at least 6 characters");
            u.setPasswordHash(encoder.encode(rawPasswordOrNull));
        }
        return userDao.save(u);
    }

    @Override
    public void delete(Long id, String actingUsername) {
        AppUser u = findById(id);
        if (u.getUsername().equals(actingUsername)) throw new BusinessException("You cannot delete your own account");
        try {
            userDao.delete(u);
            userDao.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("This user has reservations or rentals; disable the account instead of deleting it");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppUser> findAll() { return userDao.findAll(); }

    @Override
    @Transactional(readOnly = true)
    public AppUser findById(Long id) {
        return userDao.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public AppUser findByUsername(String username) {
        return userDao.findByUsername(username).orElseThrow(() -> new NotFoundException("User " + username + " not found"));
    }

    private void assertUnique(AppUser u, Long selfId) {
        userDao.findByUsername(u.getUsername()).filter(o -> !o.getId().equals(selfId))
                .ifPresent(o -> { throw new BusinessException("Username already taken"); });
        userDao.findByEmail(u.getEmail()).filter(o -> !o.getId().equals(selfId))
                .ifPresent(o -> { throw new BusinessException("Email already used"); });
    }
}
