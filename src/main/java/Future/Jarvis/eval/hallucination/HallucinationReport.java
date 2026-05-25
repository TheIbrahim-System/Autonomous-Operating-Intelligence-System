package Future.Jarvis.eval.hallucination;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Detection result. Lists every fired signal, the evidence behind each, the
 * confidence the engine assigns to the signal (NOT to the model's answer),
 * and the recommended mitigation actions.
 */
public final class HallucinationReport {

    private final boolean hallucinationDetected;
    private final double severity;
    private final List<Finding> findings;
    private final List<HallucinationSignal.Mitigation> mitigations;

    public HallucinationReport(boolean hallucinationDetected,
                                double severity,
                                List<Finding> findings,
                                List<HallucinationSignal.Mitigation> mitigations) {
        this.hallucinationDetected = hallucinationDetected;
        this.severity = Math.max(0.0, Math.min(1.0, severity));
        this.findings = List.copyOf(findings);
        this.mitigations = List.copyOf(mitigations);
    }

    public boolean hallucinationDetected() { return hallucinationDetected; }
    public double severity() { return severity; }
    public List<Finding> findings() { return findings; }
    public List<HallucinationSignal.Mitigation> mitigations() { return mitigations; }

    public static final class Finding {
        private final HallucinationSignal signal;
        private final double signalConfidence;
        private final String evidence;
        private final Map<String, Object> details;

        public Finding(HallucinationSignal signal, double signalConfidence, String evidence, Map<String, Object> details) {
            this.signal = Objects.requireNonNull(signal);
            this.signalConfidence = Math.max(0.0, Math.min(1.0, signalConfidence));
            this.evidence = evidence == null ? "" : evidence;
            this.details = details == null ? Map.of() : Map.copyOf(details);
        }
        public HallucinationSignal signal() { return signal; }
        public double signalConfidence() { return signalConfidence; }
        public String evidence() { return evidence; }
        public Map<String, Object> details() { return details; }
    }
}
