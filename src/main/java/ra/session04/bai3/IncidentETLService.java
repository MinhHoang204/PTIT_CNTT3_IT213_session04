package ra.session04.bai3;

import com.rlogistics.etl.dto.IncidentExtraction;
import com.rlogistics.etl.entity.IncidentReport;
import com.rlogistics.etl.exception.InvalidIncidentDataException;
import com.rlogistics.etl.repository.IncidentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IncidentETLService {
    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    // Pattern Regex loại bỏ thẻ Markdown code block: ```json ... ``` hoặc ``` ... ```
    private static final Pattern MARKDOWN_CLEANUP_PATTERN =
            Pattern.compile("```(?:json)?\\s*(.*?)\\s*```", Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    // Regex biển số xe Việt Nam tiêu chuẩn (Ví dụ: 29A-123.45, 51H-9999, 30F12345)
    private static final Pattern LICENSE_PLATE_PATTERN =
            Pattern.compile("^[0-9]{2}[A-Z]{1,2}-[0-9]{3,5}(\\.[0-9]{2})?\(|^[0-9]{2}[A-Z]{1,2}[0-9]{4,5}\)");

    private static final Set<String> VALID_URGENCIES =
            new HashSet<>(Arrays.asList("LOW", "MEDIUM", "HIGH", "CRITICAL"));

    private final ChatModel chatModel;
    private final IncidentRepository repository;
    private final BeanOutputConverter<IncidentExtraction> converter;

    @Autowired
    public IncidentETLService(ChatModel chatModel, IncidentRepository repository) {
        this.chatModel = chatModel;
        this.repository = repository;
        this.converter = new BeanOutputConverter<>(IncidentExtraction.class);
    }

    @Transactional(rollbackFor = Exception.class)
    public IncidentReport processReport(String rawMessage) {
        log.info("Starting Incident ETL process for raw message: [{}]", rawMessage);

        if (!StringUtils.hasText(rawMessage)) {
            log.error("Process aborted: Raw message is null or empty.");
            throw new InvalidIncidentDataException("Raw driver message cannot be empty.");
        }

        try {
            // 1. Dựng Prompt kèm Hướng dẫn định dạng (Format Instructions)
            String formatInstructions = converter.getFormat();
            String promptText = """
                    Phân tích tin nhắn sự cố từ tài xế và bóc tách thông tin chính xác.
                    
                    Tin nhắn thô:
                    %s
                    
                    Quy định định dạng phản hồi:
                    %s
                    """.formatted(rawMessage, formatInstructions);

            Prompt prompt = new Prompt(promptText);

            // 2. Gọi LLM
            log.debug("Calling ChatModel to extract incident data...");
            String rawResponse = chatModel.call(prompt).getResult().getOutput().getText();
            log.debug("Received raw response from LLM: [{}]", rawResponse);

            // 3. Xử lý làm sạch Markdown Block
            String cleanedJson = cleanMarkdownFormatting(rawResponse);
            log.debug("Cleaned JSON string for parsing: [{}]", cleanedJson);

            // 4. Parse JSON sang DTO
            IncidentExtraction dto = converter.convert(cleanedJson);
            log.info("Successfully parsed AI response into IncidentExtraction DTO: {}", dto);

            // 5. Kiểm chứng dữ liệu phòng thủ (Defensive Validation)
            validateIncidentDto(dto);

            // 6. Ánh xạ DTO sang Entity và lưu Database
            IncidentReport entity = new IncidentReport();
            entity.setOrderCode(dto.orderCode().trim().toUpperCase());
            entity.setLicensePlate(dto.licensePlate().trim().toUpperCase());
            entity.setIncidentType(dto.incidentType().trim());
            entity.setUrgency(dto.urgency().trim().toUpperCase());

            IncidentReport savedEntity = repository.save(entity);
            log.info("Successfully persisted IncidentReport with ID: {} for Order: {}",
                    savedEntity.getId(), savedEntity.getOrderCode());

            return savedEntity;

        } catch (InvalidIncidentDataException e) {
            log.error("Defensive Validation Failed for message [{}]: {}", rawMessage, e.getMessage());
            throw e; // Kích hoạt @Transactional Rollback
        } catch (Exception e) {
            log.error("Unexpected error occurred during Incident ETL processing for message [{}]: {}",
                    rawMessage, e.getMessage(), e);
            throw new RuntimeException("Incident ETL processing failed: " + e.getMessage(), e); // Kích hoạt Rollback
        }
    }

    /**
     * Hàm Helper loại bỏ thẻ markdown bọc quanh JSON.
     */
    private String cleanMarkdownFormatting(String rawResponse) {
        if (!StringUtils.hasText(rawResponse)) {
            return "";
        }
        Matcher matcher = MARKDOWN_CLEANUP_PATTERN.matcher(rawResponse.trim());
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return rawResponse.trim();
    }

    /**
     * Hàm kiểm chứng dữ liệu phòng thủ thủ công (Defensive Validation).
     */
    private void validateIncidentDto(IncidentExtraction dto) {
        if (dto == null) {
            throw new InvalidIncidentDataException("Parsed IncidentExtraction DTO is null.");
        }

        // Validate OrderCode
        if (!StringUtils.hasText(dto.orderCode())) {
            throw new InvalidIncidentDataException("Validation Error: orderCode is missing or empty.");
        }

        // Validate LicensePlate
        if (!StringUtils.hasText(dto.licensePlate())) {
            throw new InvalidIncidentDataException("Validation Error: licensePlate is missing or empty.");
        }
        String normalizedPlate = dto.licensePlate().trim().toUpperCase();
        if (!LICENSE_PLATE_PATTERN.matcher(normalizedPlate).matches()) {
            throw new InvalidIncidentDataException("Validation Error: Invalid licensePlate format [" + dto.licensePlate() + "].");
        }

        // Validate IncidentType
        if (!StringUtils.hasText(dto.incidentType())) {
            throw new InvalidIncidentDataException("Validation Error: incidentType is missing or empty.");
        }

        // Validate Urgency
        if (!StringUtils.hasText(dto.urgency())) {
            throw new InvalidIncidentDataException("Validation Error: urgency is missing or empty.");
        }
        String normalizedUrgency = dto.urgency().trim().toUpperCase();
        if (!VALID_URGENCIES.contains(normalizedUrgency)) {
            throw new InvalidIncidentDataException("Validation Error: Urgency [" + dto.urgency() +
                    "] is invalid. Allowed values: " + VALID_URGENCIES);
        }
    }
}