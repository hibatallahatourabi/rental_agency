package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Category;

import java.util.List;

public interface ICategoryService {
    List<Category> findAll();
    Category create(Category category);
    Category update(Long id, Category category);
    void delete(Long id);
}
