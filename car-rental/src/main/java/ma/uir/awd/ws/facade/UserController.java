package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.service.facade.IUserService;
import ma.uir.awd.ws.converter.UserConverter;
import ma.uir.awd.ws.dto.UserDto;
import ma.uir.awd.ws.dto.UserRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Administrator: full CRUD on users. */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final IUserService service;
    private final UserConverter converter;

    public UserController(IUserService service, UserConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    @GetMapping
    public List<UserDto> list() { return service.findAll().stream().map(converter::toDto).toList(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody UserRequest req) {
        return converter.toDto(service.create(converter.toEntity(req), req.password()));
    }

    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UserRequest req) {
        return converter.toDto(service.update(id, converter.toEntity(req), req.password()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) { service.delete(id, auth.getName()); }
}
