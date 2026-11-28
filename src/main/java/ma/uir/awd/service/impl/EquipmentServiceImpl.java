package ma.uir.awd.service.impl;

import ma.uir.awd.dao.EquipmentDao;
import ma.uir.awd.entity.Equipment;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.exception.NotFoundException;
import ma.uir.awd.service.facade.IEquipmentService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EquipmentServiceImpl implements IEquipmentService {

    private final EquipmentDao equipmentDao;

    public EquipmentServiceImpl(EquipmentDao equipmentDao) { this.equipmentDao = equipmentDao; }

    @Override
    @Transactional(readOnly = true)
    public List<Equipment> findAll() { return equipmentDao.findAll(); }

    @Override
    public Equipment create(Equipment e) {
        equipmentDao.findByName(e.getName()).ifPresent(o -> { throw new BusinessException("Equipment already exists"); });
        return equipmentDao.save(e);
    }

    @Override
    public Equipment update(Long id, Equipment e) {
        Equipment existing = equipmentDao.findById(id).orElseThrow(() -> new NotFoundException("Equipment " + id + " not found"));
        equipmentDao.findByName(e.getName()).filter(o -> !o.getId().equals(id))
                .ifPresent(o -> { throw new BusinessException("Equipment already exists"); });
        existing.setName(e.getName());
        existing.setDailyPrice(e.getDailyPrice());
        return equipmentDao.save(existing);
    }

    @Override
    public void delete(Long id) {
        Equipment existing = equipmentDao.findById(id).orElseThrow(() -> new NotFoundException("Equipment " + id + " not found"));
        try {
            equipmentDao.delete(existing);
            equipmentDao.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("Equipment is used by existing reservations and cannot be deleted");
        }
    }
}
