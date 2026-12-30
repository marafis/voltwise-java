package com.marafis.voltwise.legacysimulators;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class TariffController {

    private final SeedData seedData;

    public TariffController(SeedData seedData) {
        this.seedData = seedData;
    }

    @GetMapping("/tariff")
    public List<Tariff> tariffs(HttpServletRequest request) {
        List<Tariff> tariffs = seedData.tariffs();
        return FaultInjection.partial(request) ? tariffs.subList(0, tariffs.size() / 10) : tariffs;
    }
}
