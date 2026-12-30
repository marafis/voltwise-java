package com.marafis.voltwise.seed;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class SeedMainTest {

    @Test
    void mainRuns() {
        assertThatCode(() -> SeedMain.main(new String[0])).doesNotThrowAnyException();
    }
}
