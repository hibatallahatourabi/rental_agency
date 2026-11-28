package ma.uir.awd.dao;

import ma.uir.awd.entity.MaintenanceLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MaintenanceLogDao extends JpaRepository<MaintenanceLog, Long> {
    List<MaintenanceLog> findByVehicleIdOrderByPerformedOnDesc(Long vehicleId);
}
