package ma.uir.awd.ws.dto;

import java.math.BigDecimal;
import java.util.Map;

public record RevenueDto(BigDecimal totalRevenue, long invoiceCount,
                         Map<String, BigDecimal> byMonth, Map<String, BigDecimal> byCategory) { }
