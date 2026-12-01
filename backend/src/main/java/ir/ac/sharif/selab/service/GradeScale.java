package ir.ac.sharif.selab.service;

import org.springframework.stereotype.Component;

@Component
public class GradeScale {
    private final GradingStrategy strategy;

    public GradeScale(GradingStrategy strategy) {
        this.strategy = strategy;
    }

    public String letterFor(Integer grade) {
        return strategy.letterFor(grade);
    }
}
