package ma.uir.awd.ws.converter;

import ma.uir.awd.entity.Category;
import ma.uir.awd.ws.dto.CategoryDto;
import org.springframework.stereotype.Component;

@Component
public class CategoryConverter {

    public CategoryDto toDto(Category c) { return new CategoryDto(c.getId(), c.getName(), c.getDescription()); }

    public Category toEntity(CategoryDto d) {
        Category c = new Category();
        c.setName(d.name().trim());
        c.setDescription(d.description());
        return c;
    }
}
