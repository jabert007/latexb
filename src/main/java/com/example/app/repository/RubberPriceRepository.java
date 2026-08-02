package com.example.app.repository;

import com.example.app.domain.RubberPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface RubberPriceRepository extends JpaRepository<RubberPrice, Long> {

    List<RubberPrice> findByPriceDate(LocalDate priceDate);

    List<RubberPrice> findByPriceDateBetweenOrderByPriceDateAscQualityAsc(LocalDate from, LocalDate to);


    List<RubberPrice> findTop10ByOrderByPriceDateDescQualityAsc();
}
