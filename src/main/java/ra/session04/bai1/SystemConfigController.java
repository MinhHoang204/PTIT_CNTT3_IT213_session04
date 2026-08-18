package ra.session04.bai1;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/incident")
public class SystemConfigController {
    private final Environment environment;

    public SystemConfigController(Environment environment) {
        this.environment = environment;
    }

    @GetMapping("/config")
    public Map<String, Object> getCurrentLlmConfig() {
        String[] activeProfiles = environment.getActiveProfiles();

        String model;
        String provider;

        if (Arrays.asList(activeProfiles).contains("cloud")) {
            provider = "OpenRouter";
            model = environment.getProperty(
                    "spring.ai.openai.chat.options.model",
                    "not-configured"
            );
        } else {
            provider = "Ollama";
            model = environment.getProperty(
                    "spring.ai.ollama.chat.options.model",
                    "not-configured"
            );
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("application", environment.getProperty("spring.application.name"));
        response.put("activeProfiles", activeProfiles);
        response.put("provider", provider);
        response.put("llmModel", model);

        return response;
    }
}
