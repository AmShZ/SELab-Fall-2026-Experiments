package ir.ac.sharif.selab.service;

import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class PersianTwentyPointScale implements GradingStrategy {
    private static final int MIN_GRADE = 0;
    private static final int MAX_GRADE = 20;
    private record Band(int minimum, String letter) {}
    private static final List<Band> BANDS = List.of(
            new Band(18, "الف"), new Band(16, "ب"), new Band(14, "ج"),
            new Band(12, "د"), new Band(10, "ه"), new Band(MIN_GRADE, "و"));

    @Override
    public String letterFor(Integer grade) {
        if (grade == null) {
            return null;
        }
        if (grade < MIN_GRADE || grade > MAX_GRADE) {
            return "نامعتبر";
        }
        return BANDS.stream().filter(band -> grade >= band.minimum())
                .findFirst().orElseThrow().letter();
    }
}
