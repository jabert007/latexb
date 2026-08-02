package com.example.app.service;

import com.example.app.domain.RubberPrice;
import com.example.app.domain.User;
import com.example.app.dto.RubberPriceDTO;
import com.example.app.exception.ApiException;
import com.example.app.repository.RubberPriceRepository;
import com.example.app.repository.SubscriptionRepository;
import com.example.app.domain.RubberPricePrediction;
import com.example.app.repository.RubberPricePredictionRepository;
import com.example.app.dto.PriceForecastDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RubberPriceService {

    private final RubberPriceRepository rubberPriceRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final RubberPricePredictionRepository predictionRepository;

    @Transactional(readOnly = true)
    public List<RubberPriceDTO> getTodayPrices(User user) {
        // Verify active subscription
        boolean active = subscriptionRepository.hasActiveSubscription(user, LocalDate.now());
        if (!active) {
            throw new ApiException(
                    "SUBSCRIPTION_REQUIRED",
                    "Please subscribe to view today's rubber price.",
                    HttpStatus.FORBIDDEN
            );
        }

        LocalDate today = LocalDate.now();
        List<RubberPrice> prices = rubberPriceRepository.findByPriceDate(today);

        // Fallback to latest prices if no price entry exists for exact today date
        if (prices.isEmpty()) {
            prices = rubberPriceRepository.findTop10ByOrderByPriceDateDescQualityAsc();
        }

        return prices.stream()
                .map(p -> RubberPriceDTO.builder()
                        .id(p.getId())
                        .priceDate(p.getPriceDate())
                        .quality(p.getQuality())
                        .price(p.getPrice())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<RubberPriceDTO> getMonthlyPrices(User user, int year, int month) {
        ensureSubscribed(user);
        YearMonth requestedMonth;
        try {
            requestedMonth = YearMonth.of(year, month);
        } catch (java.time.DateTimeException ex) {
            throw new ApiException("INVALID_MONTH", "Year and month are invalid.", HttpStatus.BAD_REQUEST);
        }
        return toDto(rubberPriceRepository.findByPriceDateBetweenOrderByPriceDateAscQualityAsc(
                requestedMonth.atDay(1), requestedMonth.atEndOfMonth()));
    }

    @Transactional
    public PriceForecastDTO getRecentPricesAndPrediction(User user) {
        ensureSubscribed(user);
        LocalDate today = LocalDate.now();
        List<RubberPrice> prices = rubberPriceRepository
                .findByPriceDateBetweenOrderByPriceDateAscQualityAsc(today.minusDays(2), today);
        BigDecimal prediction = calculatePrediction(prices);
        LocalDate predictionDate = today.plusDays(1);
        RubberPricePrediction saved = predictionRepository.findByPredictionDate(predictionDate)
                .orElseGet(() -> RubberPricePrediction.builder().predictionDate(predictionDate).build());
        saved.setPredictedPrice(prediction);
        saved.setMethod("THREE_DAY_LINEAR_TREND");
        predictionRepository.save(saved);
        return PriceForecastDTO.builder().prices(toDto(prices)).predictionDate(predictionDate)
                .predictedPrice(prediction).build();
    }

    private void ensureSubscribed(User user) {
        if (!subscriptionRepository.hasActiveSubscription(user, LocalDate.now())) {
            throw new ApiException("SUBSCRIPTION_REQUIRED", "Please subscribe to view rubber prices.", HttpStatus.FORBIDDEN);
        }
    }

    private BigDecimal calculatePrediction(List<RubberPrice> prices) {
        if (prices.isEmpty()) return BigDecimal.ZERO.setScale(2);
        java.util.TreeMap<LocalDate, BigDecimal> daily = prices.stream().collect(Collectors.groupingBy(
                RubberPrice::getPriceDate, java.util.TreeMap::new,
                Collectors.mapping(RubberPrice::getPrice, Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));
        daily.replaceAll((date, total) -> total.divide(BigDecimal.valueOf(
                prices.stream().filter(p -> p.getPriceDate().equals(date)).count()), 2, RoundingMode.HALF_UP));
        BigDecimal first = daily.firstEntry().getValue();
        BigDecimal last = daily.lastEntry().getValue();
        return last.add(last.subtract(first).divide(BigDecimal.valueOf(Math.max(1, daily.size() - 1)), 2, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private List<RubberPriceDTO> toDto(List<RubberPrice> prices) {
        return prices.stream().map(p -> RubberPriceDTO.builder().id(p.getId()).priceDate(p.getPriceDate())
                .quality(p.getQuality()).price(p.getPrice()).build()).collect(Collectors.toList());
    }
}
