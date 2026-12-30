package com.marafis.voltwise.seed;

import com.marafis.voltwise.seed.domain.HouseholdProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class HouseholdGeneratorTest {

    @Test
    void generate() {
        var households1 = HouseholdGenerator.generate(12345L, 20);
        var households2 = HouseholdGenerator.generate(12345L, 20);
        var households3 = HouseholdGenerator.generate(54321L, 20);
        assertEquals(households1, households2);
        assertNotEquals(households1, households3);
        assertEquals(20, households1.size());
        assertEquals(20, households1.stream().map(HouseholdProfile::id).distinct().count());
    }
}