package kg.bakai.stopfactor.service;

import kg.bakai.stopfactor.entity.StopFactor;

import java.time.LocalDateTime;
import java.util.List;

/** The stop factors checks run with. A change made in the console is checked with from the next midnight. */
public interface ActiveStopFactorService {

    /**
     * The active stop factors of the box valid at this moment, in check order, cached for its date. They are shared
     * between checks, with their metric, conditions and products loaded: read them, never change them.
     */
    List<StopFactor> findActiveAt(LocalDateTime moment);
}
