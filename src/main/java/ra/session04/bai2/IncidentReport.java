package ra.session04.bai2;
import com.rlogistics.incident.dto.IncidentExtraction;
import jakarta.persistence.*;

@Entity
@Table(name = "incident_reports")
public class IncidentReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "driver_code", nullable = false, length = 50)
    private String driverCode;

    @Column(name = "incident_type", nullable = false, length = 100)
    private String incidentType;

    @Column(name = "description", nullable = false, length = 1000)
    private String description;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "validated", nullable = false)
    private boolean validated;

    protected IncidentReport() {
    }

    public static IncidentReport fromExtraction(IncidentExtraction extraction) {
        if (extraction == null) {
            throw new IllegalArgumentException("AI extraction must not be null");
        }

        String driverCode = requireText(extraction.driverCode(), "driverCode");
        String incidentType = requireText(extraction.incidentType(), "incidentType");
        String description = requireText(extraction.description(), "description");
        String severity = requireText(extraction.severity(), "severity").toUpperCase();

        if (!severity.equals("LOW")
                && !severity.equals("MEDIUM")
                && !severity.equals("HIGH")
                && !severity.equals("CRITICAL")) {
            throw new IllegalArgumentException("Unsupported severity: " + severity);
        }

        IncidentReport entity = new IncidentReport();
        entity.driverCode = driverCode;
        entity.incidentType = incidentType;
        entity.description = description;
        entity.severity = severity;
        entity.validated = true;
        return entity;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    public Long getId() {
        return id;
    }

    public String getDriverCode() {
        return driverCode;
    }

    public String getIncidentType() {
        return incidentType;
    }

    public String getDescription() {
        return description;
    }

    public String getSeverity() {
        return severity;
    }

    public boolean isValidated() {
        return validated;
    }
}