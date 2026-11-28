package ma.uir.awd.ws.facade;

import jakarta.validation.Valid;
import ma.uir.awd.service.facade.ICategoryService;
import ma.uir.awd.ws.converter.CategoryConverter;
import ma.uir.awd.ws.dto.CategoryDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final ICategoryService service;
    private final CategoryConverter converter;

    public CategoryController(ICategoryService service, CategoryConverter converter) {
        this.service = service;
        this.converter = converter;
    }

    @GetMapping
    public List<CategoryDto> list() { return service.findAll().stream().map(converter::toDto).toList(); }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto create(@Valid @RequestBody CategoryDto dto) { return converter.toDto(service.create(converter.toEntity(dto))); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryDto update(@PathVariable Long id, @Valid @RequestBody CategoryDto dto) {
        return converter.toDto(service.update(id, converter.toEntity(dto)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { service.delete(id); }
}
