package ra.session04.bai2;
import com.rlogistics.incident.dto.IncidentExtraction;
import com.rlogistics.incident.entity.IncidentReport;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class IncidentDefenseApplication {
    public static void main(String[] args) {
        SpringApplication.run(IncidentDefenseApplication.class, args);
    }

    @Bean
    CommandLineRunner runtimeEvidence() {
        return args -> {
            IncidentExtraction extraction = new IncidentExtraction(
                    "TRK-001",
                    "Hỏng lốp",
                    "Xe bị thủng lốp trên QL1A",
                    "HIGH"
            );

            IncidentReport entity = IncidentReport.fromExtraction(extraction);

            System.out.println("=== DEFENSIVE EXTRACTION RUNTIME EVIDENCE ===");
            System.out.println("Record class: " + extraction.getClass().getSimpleName());
            System.out.println("Entity class : " + entity.getClass().getSimpleName());
            System.out.println("Driver       : " + entity.getDriverCode());
            System.out.println("Incident     : " + entity.getIncidentType());
            System.out.println("Severity     : " + entity.getSeverity());
            System.out.println("Validated    : " + entity.isValidated());
            System.out.println("ID before DB : " + entity.getId());
            System.out.println("RESULT       : DTO -> validation -> Entity initialization OK");
        };
    }
}