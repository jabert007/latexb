package com.example.app.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class PriceForecastDTO {
    private List<RubberPriceDTO> prices;
    private LocalDate predictionDate;
    private BigDecimal predictedPrice;
}
