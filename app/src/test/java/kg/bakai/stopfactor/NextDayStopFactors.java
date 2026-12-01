package kg.bakai.stopfactor;

import kg.bakai.stopfactor.repository.StopFactorRepository;
import kg.bakai.stopfactor.service.ActiveStopFactorService;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Checks of a test run as on the next day, so a change made in the test is checked with at once, and without the
 * cache, which would keep rolled back stop factors for the next test. StopFactorActivationTest tests both for real.
 */
@TestConfiguration
class NextDayStopFactors {

    @Bean
    @Primary
    ActiveStopFactorService nextDayStopFactorService(StopFactorRepository repository) {
        return moment -> repository.findActiveAt(nextDay());
    }

    static LocalDateTime nextDay() {
        return LocalDate.now().plusDays(1).atStartOfDay();
    }
}
