package ma.uir.awd.service.impl;

import ma.uir.awd.dao.SettingDao;
import ma.uir.awd.entity.Setting;
import ma.uir.awd.service.exception.BusinessException;
import ma.uir.awd.service.facade.ISettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@Transactional
public class SettingServiceImpl implements ISettingService {

    private static final long SETTINGS_ID = 1L;
    private final SettingDao settingDao;

    public SettingServiceImpl(SettingDao settingDao) { this.settingDao = settingDao; }

    @Override
    public Setting get() {
        return settingDao.findById(SETTINGS_ID).orElseGet(() ->
                settingDao.save(new Setting(SETTINGS_ID, new BigDecimal("0.2000"), new BigDecimal("1.50"))));
    }

    @Override
    public Setting update(BigDecimal vatRate, BigDecimal lateFeeRate) {
        if (vatRate.signum() < 0 || vatRate.compareTo(BigDecimal.ONE) > 0)
            throw new BusinessException("VAT rate must be between 0 and 1 (e.g. 0.20 for 20%)");
        if (lateFeeRate.signum() < 0) throw new BusinessException("Late-fee rate cannot be negative");
        Setting s = get();
        s.setVatRate(vatRate);
        s.setLateFeeRate(lateFeeRate);
        return settingDao.save(s);
    }
}
