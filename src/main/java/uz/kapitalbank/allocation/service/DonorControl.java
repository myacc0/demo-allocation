package uz.kapitalbank.allocation.service;

import java.math.BigDecimal;

/**
 * Total weight of the active links of one donor, in percent.
 */
public record DonorControl(BigDecimal totalPct) {

    private static final BigDecimal FULL = BigDecimal.valueOf(100);
    private static final BigDecimal TOLERANCE = new BigDecimal("0.0001");

    public enum Status {
        OK, UNDER, OVER
    }

    public Status status() {
        BigDecimal deviation = totalPct.subtract(FULL);
        if (deviation.abs().compareTo(TOLERANCE) < 0) {
            return Status.OK;
        }
        return deviation.signum() < 0 ? Status.UNDER : Status.OVER;
    }

    /**
     * @return unallocated share for {@link Status#UNDER}, excess for {@link Status#OVER}
     */
    public BigDecimal deviationPct() {
        return totalPct.subtract(FULL).abs();
    }
}
