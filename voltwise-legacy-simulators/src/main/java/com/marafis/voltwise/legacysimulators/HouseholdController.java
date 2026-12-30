package com.marafis.voltwise.legacysimulators;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/crm/households")
public class HouseholdController {

    private final SeedData seedData;

    public HouseholdController(SeedData seedData) {
        this.seedData = seedData;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Household> household(@PathVariable("id") String id) {
        return seedData.household(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
