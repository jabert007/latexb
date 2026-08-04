package com.example.app.repository;

import com.example.app.domain.RubberPricePrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface RubberPricePredictionRepository extends JpaRepository<RubberPricePrediction, Long> {
    Optional<RubberPricePrediction> findByPredictionDate(LocalDate predictionDate);
}
