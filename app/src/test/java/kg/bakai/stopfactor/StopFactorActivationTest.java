package kg.bakai.stopfactor;

import jakarta.persistence.EntityManager;
import kg.bakai.spr.core.kib.KibService;
import kg.bakai.spr.core.kib.dto.OverdueForStopFactor;
import kg.bakai.spr.core.ob.dto.TotalDebtReportData;
import kg.bakai.spr.core.ob.dto.response.TotalDebtFinalResponse;
import kg.bakai.stopfactor.dto.StopFactorDecision;
import kg.bakai.stopfactor.dto.StopFactorResponse;
import kg.bakai.stopfactor.entity.StopFactor;
import kg.bakai.stopfactor.report.KibOverdueHistoryReader;
import kg.bakai.stopfactor.service.ActiveStopFactorService;
import kg.bakai.stopfactor.service.StopFactorConsoleService;
import kg.bakai.stopfactor.service.StopFactorService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static kg.bakai.stopfactor.enums.StopFactorStatus.REJECTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** A change is checked with from the next midnight; the stop factors of a day are cached. With the real cache. */
@SpringBootTest
@Transactional
class StopFactorActivationTest {

    private static final String CACHE = "active-stop-factors";
    /** "Текущая просрочка" in days: rejects above 0. */
    private static final long CURRENT_OVERDUE_DAYS = 9;

    @MockitoBean
    private KibService kibService;
    @MockitoBean
    private KibOverdueHistoryReader overdueHistoryReader;

    @Autowired
    private ActiveStopFactorService activeStopFactorService;
    @Autowired
    private StopFactorConsoleService consoleService;
    @Autowired
    private StopFactorService stopFactorService;
    @Autowired
    private CacheManager cacheManager;
    @Autowired
    private EntityManager entityManager;

    private final LocalDateTime now = LocalDateTime.now();
    private final LocalDateTime midnight = LocalDate.now().plusDays(1).atStartOfDay();

    @BeforeEach
    void setUp() {
        clearCache();
        when(kibService.getOverdueByPeriodAndCount(any(), any())).thenReturn(OverdueForStopFactor.NONE);
        when(overdueHistoryReader.read(any(), any())).thenReturn(null);
    }

    // the changes of a test are rolled back, the cache is not
    @AfterEach
    void clearCache() {
        cacheManager.getCache(CACHE).clear();
    }

    @Test
    void aChangeIsCheckedWithFromMidnightEvenWhenTheCacheIsEmpty() {
        StopFactorResponse before = consoleService.get(CURRENT_OVERDUE_DAYS);
        StopFactorResponse after = changeThreshold("5");
        assertThat(after.validFrom()).isEqualTo(midnight);

        // the cache is empty, as after a restart: the dates of the boxes decide
        assertThat(versionAt(now)).isEqualTo(before.versionNumber());
        assertThat(versionAt(midnight.minusNanos(1000))).isEqualTo(before.versionNumber());
        assertThat(versionAt(midnight)).isEqualTo(after.versionNumber());
    }

    @Test
    void onlyTheLastChangeOfTheDayIsCheckedWith() {
        changeThreshold("5");
        StopFactorResponse last = changeThreshold("7");

        assertThat(versionAt(midnight)).isEqualTo(last.versionNumber());
        assertThat(activeStopFactorService.findActiveAt(midnight)).extracting(StopFactor::getFactorId).doesNotHaveDuplicates();
    }

    @Test
    void aNewStopFactorStartsAndADeletedOneEndsAtMidnight() {
        long created = consoleService.create(TestFactors.create(TestFactors.disputes(null, java.util.Set.of()))).factorId();
        consoleService.delete(CURRENT_OVERDUE_DAYS, "Больше не нужен");

        assertThat(factorIdsAt(now)).contains(CURRENT_OVERDUE_DAYS).doesNotContain(created);
        assertThat(factorIdsAt(midnight)).contains(created).doesNotContain(CURRENT_OVERDUE_DAYS);
    }

    @Test
    void theStopFactorsOfADayAreLoadedOnce() {
        List<StopFactor> first = activeStopFactorService.findActiveAt(now);

        assertThat(activeStopFactorService.findActiveAt(now)).isSameAs(first);
        assertThat(activeStopFactorService.findActiveAt(midnight)).isNotSameAs(first);
    }

    @Test
    void theCacheLivesForOneDay() {
        CaffeineCache cache = (CaffeineCache) cacheManager.getCache(CACHE);

        assertThat(cache.getNativeCache().policy().expireAfterWrite().orElseThrow().getExpiresAfter())
                .isEqualTo(Duration.ofDays(1));
    }

    @Test
    void checksRunAndSaveWithTheCachedStopFactors() {
        StopFactorDecision first = check(-901);
        entityManager.clear();      // the next check has a session of its own
        StopFactorDecision second = check(-902);

        assertThat(first.status()).isEqualTo(REJECTED);
        assertThat(second).isEqualTo(first);
        assertThat(stopFactorService.findByScoringId(-902L))
                .isNotEmpty()
                .hasSameSizeAs(stopFactorService.findByScoringId(-901L));
    }

    // ------------------------------------------------------------------------------------------------

    private StopFactorResponse changeThreshold(String value) {
        StopFactorResponse current = consoleService.get(CURRENT_OVERDUE_DAYS);
        return consoleService.update(CURRENT_OVERDUE_DAYS, TestFactors.change(current,
                TestFactors.withRejectedValue(TestFactors.dto(current), value), "Порог " + value));
    }

    private int versionAt(LocalDateTime moment) {
        clearCache();
        return activeStopFactorService.findActiveAt(moment).stream()
                .filter(f -> f.getFactorId() == CURRENT_OVERDUE_DAYS)
                .findFirst().orElseThrow().getVersionNumber();
    }

    private List<Long> factorIdsAt(LocalDateTime moment) {
        return activeStopFactorService.findActiveAt(moment).stream().map(StopFactor::getFactorId).toList();
    }

    /** One OB credit with 3 days of current overdue. */
    private StopFactorDecision check(long scoringId) {
        StopFactorDecision decision = stopFactorService.check(scoringId, null, null, null,
                new TotalDebtFinalResponse(new ArrayList<>(List.of(new TotalDebtReportData(3L, null, null)))),
                LocalDate.of(2026, 11, 3));
        entityManager.flush();
        return decision;
    }
}
