package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Equipment;

import java.util.List;

public interface IEquipmentService {
    List<Equipment> findAll();
    Equipment create(Equipment equipment);
    Equipment update(Long id, Equipment equipment);
    void delete(Long id);
}
