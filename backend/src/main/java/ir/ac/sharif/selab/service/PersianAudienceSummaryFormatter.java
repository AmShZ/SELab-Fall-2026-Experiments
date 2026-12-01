package ir.ac.sharif.selab.service;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class PersianAudienceSummaryFormatter implements AudienceSummaryFormatter {
    @Override
    public String format(List<String> names) {
        return names.isEmpty()
                ? "هیچ دانشجویی ثبت‌نام نکرده است"
                : "دانشجویان: " + String.join("، ", names);
    }
}
