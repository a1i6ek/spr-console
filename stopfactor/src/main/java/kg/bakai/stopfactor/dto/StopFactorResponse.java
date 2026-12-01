package kg.bakai.stopfactor.dto;

import kg.bakai.common.enums.ProductSegment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One version of a stop factor: the read model of the console. {@link #factorId} is the stop factor, the same for all
 * its versions; {@link #versionId} is its row in the first box this version was in.
 *
 * @param current      whether this is the latest version; checks run it since validFrom
 * @param validFrom    since when this version is checked with: the midnight after the change, so it can be ahead
 * @param validTo      until when; null for the current version
 * @param changeReason why this version was made
 * @param endReason    why the stop factor ended with this version (deleted); null otherwise
 * @param summary      generated from the metric and the params: the rule as it actually is, whatever the name says
 * @param checks       how many scorings were checked with this version, by result; only in the history
 * @param schedule     the change waiting to start; null when checks already run the latest one, and in the history
 */
public record StopFactorResponse(
        long factorId,
        long versionId,
        int versionNumber,
        boolean current,
        MetricRef metric,
        String name,
        String description,
        boolean active,
        ProductSegment segment,
        Map<String, Object> params,
        List<ConditionDto> conditions,
        Set<Long> productIds,
        String summary,
        int orderNumber,
        LocalDateTime validFrom,
        LocalDateTime validTo,
        String changeReason,
        String endReason,
        Checks checks,
        Schedule schedule
) {
    public enum ScheduledChange { CREATE, UPDATE, DELETE }

    /**
     * A saved change checks do not run with yet.
     *
     * @param change      UPDATE is also turning it on or off
     * @param effectiveAt when checks start to run with it
     * @param versionNow  the version checks run with until then; null for a new stop factor
     * @param activeNow   whether the stop factor checks applications until then
     */
    public record Schedule(ScheduledChange change, LocalDateTime effectiveAt, Integer versionNow, boolean activeNow) {
    }

    /** Scorings checked with a version: all of them, and how many were rejected or sent to the underwriter. */
    public record Checks(long total, long rejected, long underwriter) {
        public static final Checks NONE = new Checks(0, 0, 0);
    }

    public record MetricRef(long id, String title) {
    }
}
