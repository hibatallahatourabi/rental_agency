package ma.uir.awd.config;

import ma.uir.awd.service.facade.ILateRiskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Runs after the data seeder: loads the saved model, or trains a first one. */
@Component
@Order(2)
public class MlStartupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MlStartupRunner.class);
    private final ILateRiskService lateRiskService;

    public MlStartupRunner(ILateRiskService lateRiskService) { this.lateRiskService = lateRiskService; }

    @Override
    public void run(ApplicationArguments args) {
        try {
            lateRiskService.initialize();
        } catch (Exception e) {
            log.warn("ML initialisation skipped: {}", e.getMessage());
        }
    }
}
