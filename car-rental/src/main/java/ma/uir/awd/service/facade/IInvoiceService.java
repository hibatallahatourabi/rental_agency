package ma.uir.awd.service.facade;

import ma.uir.awd.entity.Invoice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface IInvoiceService {
    List<Invoice> findByCustomer(String username);
    List<Invoice> findRecent(int limit);
    long count();
    /** Revenue per month, key "yyyy-MM", ordered chronologically. */
    Map<String, BigDecimal> revenueByMonth();
    /** Revenue per vehicle category, biggest first. */
    Map<String, BigDecimal> revenueByCategory();
}
