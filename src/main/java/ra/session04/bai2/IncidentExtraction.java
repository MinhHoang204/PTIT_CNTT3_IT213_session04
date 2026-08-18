package ra.session04.bai2;

public record IncidentExtraction(
        String driverCode,
        String incidentType,
        String description,
        String severity
) {
}