package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Setting;

import java.math.BigDecimal;

public interface ISettingService {
    Setting get();
    Setting update(BigDecimal vatRate, BigDecimal lateFeeRate);
}
