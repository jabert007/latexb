package com.example.app.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "rubber_price_prediction")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RubberPricePrediction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "prediction_date", nullable = false)
    private LocalDate predictionDate;
    @Column(name = "predicted_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal predictedPrice;
    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;
    @Column(length = 50)
    private String method;

    @PrePersist
    protected void onCreate() { generatedAt = LocalDateTime.now(); }
}
