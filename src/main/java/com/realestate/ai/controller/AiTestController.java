package com.realestate.ai.controller;

import com.realestate.ai.config.AiConfig;
import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.repository.PropertyRepository;
import com.realestate.ai.service.PropertySearchService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.template.st.StTemplateRenderer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final ChatClient chatClient;
    private final PropertySearchService propertySearchService;
    private final PropertyRepository propertyRepository;

    public AiTestController(ChatClient.Builder chatClient, PropertySearchService propertySearchService, PropertyRepository propertyRepository) {
        this.chatClient = chatClient.build();
        this.propertySearchService = propertySearchService;
        this.propertyRepository = propertyRepository;
    }


    @GetMapping("/test")
    public String testConnection(@RequestParam String message) {
        String response = chatClient.prompt()
                .system(AiConfig.PROPERTY_DESCRIPTION_PROMPT)
                .user(message)
                .call()
                .content();

        return response;
    }

    @GetMapping("/describe")
    public String describeProperty(
            @RequestParam String propertyType,
            @RequestParam  String city,
            @RequestParam String budget) {

        String templateText = """
                You are a professional real estate content writer.
                
                Your task is to write and attractive property description
                using the following property details.
                
                Property Type: {propertyType}
                Location: {city}
                Price: {budget}
                
                Requirements:
                        1. Use simple and professional English.
                        2. Make the description attractive to potential buyers.
                        3. Keep the description under 150 words.
                        4. Do not invent amenities, facilities or property features.
                        5. Use only the information provided above.
                
                """;

        PromptTemplate template = PromptTemplate.builder()
                .renderer(StTemplateRenderer.builder().build())
                .template(templateText)
                .build();

        Prompt prompt = template.create(Map.of("propertyType", propertyType,
                "city", city, "budget", budget));

        return chatClient.prompt(prompt)
                .call()
                .content();
    }

    @GetMapping(value = "/stream",produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamChat(@RequestParam String message) {
        return chatClient.prompt()
                .system(AiConfig.GENERAL_SYSTEM_PROMPT)
                .user(message)
                .stream()
                .content();
    }

    @GetMapping("/extract")
    public PropertySearchRequest extractPropertyDetails(@RequestParam String message){
        return chatClient.prompt()
                .system("""
                          You are a real estate search assistant.
                        
                                              Extract property search details from the user's request.
                        
                                              Fields to extract:
                                              - propertyType
                                              - bedrooms
                                              - city
                                              - budget
                                              - location
                        
                                              Rules:
                                              1. Extract only information explicitly mentioned.
                                              2. If a field is not provided, return null.
                                              3. Do not invent property details.
                                              4. Convert budget to a numeric value.
                                              5. Return data matching the requested Java type.
                        """)
                .user(message)
                .call()
                .entity(PropertySearchRequest.class);
    }

    @GetMapping("/search")
    public List<Property> searchProperties(@RequestParam String message){

        PropertySearchRequest request = chatClient.prompt()
                .system("""
                        You are a real estate search assistant.
                        
                                            Extract property search details from the user's request.
                        
                                            Fields:
                                            - propertyType
                                            - bedrooms
                                            - city
                                            - budget
                                            - location
                        
                                            Rules:
                                            1. Extract only explicitly mentioned information.
                                            2. Return null for missing fields.
                                            3. Do not invent property details.
                                            4. Convert budget into a numeric INR value.
                                            5. Return data matching the requested Java type.
                        """)
                .user(message)
                .call()
                .entity(PropertySearchRequest.class);
        return propertySearchService.searchProperties(request);
    }

    @PostMapping("/properties")
    public com.realestate.ai.entity.Property saveProperty(@RequestBody com.realestate.ai.entity.Property property){
        return propertyRepository.save(property);
    }

    @GetMapping("/properties")
    public List<com.realestate.ai.entity.Property> getAllProperties(){
        return propertyRepository.findAll();
    }


    @GetMapping("/search-paged")
    public Page<Property> searchPropertiesPaged(
            @RequestParam String message,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "price") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {

        // Validate page number
        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number cannot be negative"
            );
        }

        // Validate page size
        if (size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 50"
            );
        }

        // Validate sorting field
        if (!List.of("price", "bedrooms", "city", "propertyType")
                .contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sorting field"
            );
        }

        // Validate sorting direction
        if (!direction.equalsIgnoreCase("asc")
                && !direction.equalsIgnoreCase("desc")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Direction must be asc or desc"
            );
        }

        // Extract search information using AI
        PropertySearchRequest request = chatClient.prompt()
                .system("""
                    You are a real estate search assistant.

                    Extract property search details from the user's request.

                    Fields:
                    - propertyType
                    - bedrooms
                    - city
                    - budget
                    - location

                    Rules:
                    1. Extract only explicitly mentioned information.
                    2. Return null for missing fields.
                    3. Do not invent property details.
                    4. Convert budget into a numeric INR value.
                    5. Return data matching the requested Java type.
                    """)
                .user(message)
                .call()
                .entity(PropertySearchRequest.class);

        // Create sorting configuration
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        // Create pagination configuration
        Pageable pageable = PageRequest.of(page, size, sort);

        // Search database
        return propertySearchService.searchPropertiesPaged(
                request,
                pageable
        );
    }

}
