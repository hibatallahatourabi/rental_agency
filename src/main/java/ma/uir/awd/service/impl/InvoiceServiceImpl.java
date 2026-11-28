package ma.uir.awd.service.impl;

import ma.uir.awd.dao.InvoiceDao;
import ma.uir.awd.entity.Invoice;
import ma.uir.awd.service.facade.IInvoiceService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional(readOnly = true)
public class InvoiceServiceImpl implements IInvoiceService {

    private final InvoiceDao invoiceDao;

    public InvoiceServiceImpl(InvoiceDao invoiceDao) { this.invoiceDao = invoiceDao; }

    @Override
    public List<Invoice> findByCustomer(String username) { return invoiceDao.findByCustomer(username); }

    @Override
    public List<Invoice> findRecent(int limit) { return invoiceDao.findAllByOrderByIssuedAtDesc(PageRequest.of(0, limit)); }

    @Override
    public long count() { return invoiceDao.count(); }

    @Override
    public Map<String, BigDecimal> revenueByMonth() {
        Map<String, BigDecimal> byMonth = new TreeMap<>();
        for (Object[] row : invoiceDao.findDatesAndTotals()) {
            LocalDateTime at = row[0] instanceof Timestamp ts ? ts.toLocalDateTime() : (LocalDateTime) row[0];
            byMonth.merge(YearMonth.from(at).toString(), (BigDecimal) row[1], BigDecimal::add);
        }
        return byMonth;
    }

    @Override
    public Map<String, BigDecimal> revenueByCategory() {
        Map<String, BigDecimal> result = new LinkedHashMap<>();
        for (Object[] row : invoiceDao.revenueByCategory()) result.put((String) row[0], (BigDecimal) row[1]);
        return result;
    }
}
