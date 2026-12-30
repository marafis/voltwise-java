package com.marafis.voltwise.legacysimulators;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequestMapping("/billing/households")
public class BillingController {

    private final SeedData seedData;

    public BillingController(SeedData seedData) {
        this.seedData = seedData;
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<BillingSummary> summary(@PathVariable("id") String id) {
        if (seedData.household(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var readings = seedData.readings(id);
        BigDecimal totalKwh = readings.stream()
                .map(Reading::kwh)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ResponseEntity.ok(new BillingSummary(totalKwh, readings.size()));
    }

    public record BillingSummary(BigDecimal totalKwh, int intervalCount) {}
}
