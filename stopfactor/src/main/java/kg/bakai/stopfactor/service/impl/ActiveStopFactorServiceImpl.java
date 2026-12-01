package kg.bakai.stopfactor.service.impl;

import kg.bakai.stopfactor.entity.StopFactor;
import kg.bakai.stopfactor.repository.StopFactorRepository;
import kg.bakai.stopfactor.service.ActiveStopFactorService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Cached by date, so the first check after midnight reads the new box. Console changes do not evict it: they start
 * at midnight and cannot change the stop factors of today. After a restart, or on another instance, the dates of the
 * boxes give the same stop factors.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActiveStopFactorServiceImpl implements ActiveStopFactorService {

    static final String CACHE = "active-stop-factors";

    private final StopFactorRepository factorRepository;

    // sync: at midnight one check loads the stop factors, the others wait for them
    @Override
    @Cacheable(cacheNames = CACHE, key = "#moment.toLocalDate()", sync = true)
    @Transactional(readOnly = true)
    public List<StopFactor> findActiveAt(LocalDateTime moment) {
        List<StopFactor> factors = factorRepository.findActiveAt(moment);
        // everything a check reads is loaded here (in batches): later checks use these after this transaction ends.
        // Sharing them is safe, saved stop factors never change
        factors.forEach(factor -> {
            Hibernate.initialize(factor.getConditions());
            Hibernate.initialize(factor.getProductIds());
        });
        log.info("Стоп-факторы на {} загружены: {}", moment.toLocalDate(), factors.size());
        return List.copyOf(factors);
    }
}
