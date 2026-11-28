package ma.uir.awd.dao;

import ma.uir.awd.entity.Setting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SettingDao extends JpaRepository<Setting, Long> {
}
