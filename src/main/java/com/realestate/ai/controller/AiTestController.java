package com.realestate.ai.controller;

import com.realestate.ai.config.AiConfig;
import com.realestate.ai.dto.EmiCalculationResponse;
import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.repository.PropertyRepository;
import com.realestate.ai.service.ConversationMemoryService;
import com.realestate.ai.service.EmiCalculatorService;
import com.realestate.ai.service.PropertyFollowUpService;
import com.realestate.ai.service.PropertySearchService;
import com.realestate.ai.tools.PropertySearchTools;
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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/ai")
public class AiTestController {

    private final ChatClient chatClient;
    private final PropertySearchService propertySearchService;
    private final PropertyRepository propertyRepository;
    private final PropertySearchTools propertySearchTools;
    private final EmiCalculatorService emiCalculatorService;
    private final ConversationMemoryService conversationMemoryService;
    private final PropertyFollowUpService propertyFollowUpService;

    public AiTestController(ChatClient.Builder chatClient, PropertySearchService propertySearchService, PropertyRepository propertyRepository, PropertySearchTools propertySearchTools, EmiCalculatorService emiCalculatorService, ConversationMemoryService conversationMemoryService, PropertyFollowUpService propertyFollowUpService) {
        this.chatClient = chatClient.build();
        this.propertySearchService = propertySearchService;
        this.propertyRepository = propertyRepository;
        this.propertySearchTools = propertySearchTools;
        this.emiCalculatorService = emiCalculatorService;
        this.conversationMemoryService = conversationMemoryService;
        this.propertyFollowUpService = propertyFollowUpService;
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
            @RequestParam String city,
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

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamChat(@RequestParam String message) {
        return chatClient.prompt()
                .system(AiConfig.GENERAL_SYSTEM_PROMPT)
                .user(message)
                .stream()
                .content();
    }

    @GetMapping("/extract")
    public PropertySearchRequest extractPropertyDetails(@RequestParam String message) {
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
    public List<Property> searchProperties(@RequestParam String message) {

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
        return propertySearchService.rankPropertiesByRelevance(request);
    }

    @PostMapping("/properties")
    public com.realestate.ai.entity.Property saveProperty(@RequestBody com.realestate.ai.entity.Property property) {
        return propertyRepository.save(property);
    }

    @GetMapping("/properties")
    public List<com.realestate.ai.entity.Property> getAllProperties() {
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

    @GetMapping("/tool-search")
    public String toolSearch(@RequestParam String message) {
        return chatClient.prompt()
                .system("""
                         You are a helpful real estate AI assistant.
                         You have access to three tools:
                        
                         1. searchProperties:
                            Search properties using filters.
                        
                         2. countProperties:
                            Count all properties in the database.
                        
                        3. getPropertyById:
                           Retrieve a property using its ID.
                        
                        Rules:
                         - Select the appropriate tool based on user intent.
                         - Never invent property information.
                         - Only provide property details returned by tools.
                         - If a property ID does not exist, explain that it was not found.
                         - Explain results in simple language.
                        """)
                .user(message)
                .tools(propertySearchTools)
                .call()
                .content();
    }

    @GetMapping("/cheapest-property")
    public String findCheapestProperty(
            @RequestParam String city,
            @RequestParam Integer bedrooms
    ) {

        return chatClient.prompt()
                .system("""
                            You are an intelligent real estate AI assistant.
                        
                                                                                  You have access to these tools:
                                                                                  1. searchProperties
                                                                                  2. countProperties
                                                                                  3. getPropertyById
                        
                                                                                  TOOL USAGE RULES:
                        
                                                                                  1. Use searchProperties when the user wants to
                                                                                     find or filter properties.
                        
                                                                                  2. Use countProperties when the user asks
                                                                                     for the total number of properties.
                        
                                                                                  3. Use getPropertyById when the user asks
                                                                                     for details about a specific property ID.
                        
                                                                                  4. Do not call any tool for general conversation,
                                                                                     greetings, or general real estate knowledge.
                        
                                                                                  5. Never invent property information.
                        
                                                                                  6. If a tool returns no results, clearly
                                                                                     inform the user.
                        
                                                                                  7. Use only the information returned by tools
                                                                                     when answering database-related questions.
                        """)
                .user("""
                        Find the cheapest property in %s
                        with %d bedrooms and show me its complete details.
                        """.formatted(city, bedrooms))
                .tools(propertySearchTools)
                .call()
                .content();
    }

    @GetMapping("/cheapest-property-java")
    public ResponseEntity<Property> findCheapestPropertyJava(
            @RequestParam String city,
            @RequestParam Integer bedrooms
    ){
        PropertySearchRequest request = new PropertySearchRequest(null, bedrooms, city, null, null);
        return propertySearchService.findCheapestProperty(request)
                .map(ResponseEntity::ok)
                .orElseGet(()->ResponseEntity.notFound().build());
    }

  @PostMapping("/recommend-properties")
    public String recommendProperties(@RequestBody String message) {
      PropertySearchRequest request = chatClient.prompt()
              .system("""
                      Extract property search requirements
                                          from the user's message.
                      
                                          Extract:
                                          - propertyType
                                          - bedrooms
                                          - city
                                          - budget
                                          - location
                      
                                          Rules:
                                          - Return null for missing information.
                                          - Budget must be a numeric amount in INR.
                                          - Convert amounts such as 80 lakh into 8000000.
                                          - Do not invent missing requirements.
                      """)
              .user(message)
              .call()
              .entity(PropertySearchRequest.class);

      List<Property> properties = propertySearchService.searchProperties(request);

      if(properties.isEmpty()){
          return "Sorry, no properties were found matching your requirements. Please try adjusting your search criteria.";

      }
     String propertyDetails =  properties.stream().map(property->
              """
                Property ID: %s)
                Property Type: %s
                Bedrooms: %s
                City: %s
                Location: %s
                Price: %s INR
                      """.formatted(
                              property.getId(),
                              property.getPropertyType(),
                              property.getBedrooms(),
                              property.getCity(),
                              property.getLocation(),
                              property.getPrice()
                      )
      ).collect(Collectors.joining("\n"));

      return chatClient.prompt()
              .system("""
                      You are a professional real estate consultant.
                      
                                      Recommend properties using only the
                                      database results provided to you.
                      
                                      Explain why each property matches the
                                      customer's requirements.
                      
                                      Never invent property details or prices.
                                      If a property detail is missing, do not assume it.""")
              .user("""
                      Customer request:
                                      %s
                      
                                      Matching properties from the database:
                                      %s
                      """.formatted(message,propertyDetails)).call().content();

  }


    @GetMapping("/top-recommendations")
    public List<Property> getTopRecommendations(
            @RequestParam String city,
            @RequestParam Integer bedrooms,
            @RequestParam Double budget,
            @RequestParam(required = false) String propertyType,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "3") int limit) {

        PropertySearchRequest request =
                new PropertySearchRequest(
                        propertyType,
                        bedrooms,
                        city,
                        budget,
                        location
                );

        return propertySearchService
                .getTopRecommendedProperties(request, limit);
    }

    @GetMapping("/compare-properties")
    public List<Property> compareProperties(
            @RequestParam List<Long> ids) {

        return propertySearchService.compareProperties(ids);
    }


    @GetMapping("/calculate-emi")
    public EmiCalculationResponse calculateEmi(
            @RequestParam BigDecimal propertyPrice,
            @RequestParam BigDecimal downPaymentPercentage,
            @RequestParam BigDecimal annualInterestRate,
            @RequestParam int tenureYears) {

        return emiCalculatorService.calculateEmi(
                propertyPrice,
                downPaymentPercentage,
                annualInterestRate,
                tenureYears
        );
    }

   @PostMapping("/memory-chat")
    public String memoryChat(@RequestParam String conversationId,
                             @RequestBody String message){
        return conversationMemoryService.chat(conversationId,message);
   }

    @PostMapping("/follow-up-question")
    public String followUpQuestion(
            @RequestBody PropertySearchRequest request) {

        return propertyFollowUpService
                .generateFollowUpQuestion(request);
    }
}
