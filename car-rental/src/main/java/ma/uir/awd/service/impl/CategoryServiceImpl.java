package ma.uir.awd.service.impl;

import ma.uir.awd.dao.CategoryDao;
import ma.uir.awd.entity.Category;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.ICategoryService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryServiceImpl implements ICategoryService {

    private final CategoryDao categoryDao;

    public CategoryServiceImpl(CategoryDao categoryDao) { this.categoryDao = categoryDao; }

    @Override
    @Transactional(readOnly = true)
    public List<Category> findAll() { return categoryDao.findAll(); }

    @Override
    public Category create(Category c) {
        categoryDao.findByName(c.getName()).ifPresent(o -> { throw new BusinessException("Category name already exists"); });
        return categoryDao.save(c);
    }

    @Override
    public Category update(Long id, Category c) {
        Category existing = categoryDao.findById(id).orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
        categoryDao.findByName(c.getName()).filter(o -> !o.getId().equals(id))
                .ifPresent(o -> { throw new BusinessException("Category name already exists"); });
        existing.setName(c.getName());
        existing.setDescription(c.getDescription());
        return categoryDao.save(existing);
    }

    @Override
    public void delete(Long id) {
        Category existing = categoryDao.findById(id).orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
        try {
            categoryDao.delete(existing);
            categoryDao.flush();
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Category still has vehicles; move or delete them first");
        }
    }
}
