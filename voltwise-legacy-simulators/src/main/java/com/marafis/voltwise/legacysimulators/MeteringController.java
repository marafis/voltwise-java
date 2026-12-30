package com.marafis.voltwise.legacysimulators;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/metering/households")
public class MeteringController {

    private final SeedData seedData;

    public MeteringController(SeedData seedData) {
        this.seedData = seedData;
    }

    @GetMapping("/{id}/readings")
    public ResponseEntity<List<Reading>> readings(
            @PathVariable("id") String id, HttpServletRequest request) {
        if (seedData.household(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        List<Reading> readings = seedData.readings(id);
        return ResponseEntity.ok(FaultInjection.partial(request) ? firstTenPercent(readings) : readings);
    }

    private static List<Reading> firstTenPercent(List<Reading> readings) {
        return readings.subList(0, readings.size() / 10);
    }
}
