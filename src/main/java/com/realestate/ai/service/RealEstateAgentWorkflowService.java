package com.realestate.ai.service;

import com.realestate.ai.dto.AgentWorkflowResponse;
import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class RealEstateAgentWorkflowService {

    private final ChatClient chatClient;
    private final PropertyRequirementService requirementService;
    private final PropertyFollowUpService followUpService;
    private final PropertySearchService propertySearchService;

    public RealEstateAgentWorkflowService(
            ChatClient.Builder chatClientBuilder,
            PropertyRequirementService requirementService,
            PropertyFollowUpService followUpService,
            PropertySearchService propertySearchService) {

        this.chatClient = chatClientBuilder.build();
        this.requirementService = requirementService;
        this.followUpService = followUpService;
        this.propertySearchService = propertySearchService;
    }

    public AgentWorkflowResponse processCustomerMessage(String message) {

        // STEP 1: Extract customer requirements using AI

        PropertySearchRequest request = chatClient.prompt()
                .system("""
                        You are a real estate requirement extraction assistant.

                        Extract these fields from the customer message:
                        - propertyType: Apartment or Villa
                        - bedrooms: number of bedrooms
                        - city: preferred city
                        - budget: maximum budget in INR
                        - location: preferred locality

                        Rules:
                        - Return null for missing fields.
                        - Convert 80 lakh to 8000000.
                        - Convert 1 crore to 10000000.
                        - Do not invent missing information.
                        - Return the result in the requested structured format.
                        """)
                .user(message)
                .call()
                .entity(PropertySearchRequest.class);

        // STEP 2: Check for missing requirements

        List<String> missingFields =
                requirementService.findMissingRequirements(request);

        if (!missingFields.isEmpty()) {

            String followUpQuestion =
                    followUpService.generateFollowUpQuestion(request);

            return new AgentWorkflowResponse(
                    "NEEDS_MORE_INFORMATION",
                    followUpQuestion,
                    request,
                    List.of()
            );
        }

        // STEP 3: Search and rank properties

        List<Property> recommendedProperties =
                propertySearchService.rankPropertiesByRelevance(request)
                        .stream()
                        .limit(3)
                        .toList();

        if (recommendedProperties.isEmpty()) {

            return new AgentWorkflowResponse(
                    "NO_PROPERTIES_FOUND",
                    "Sorry, I couldn't find properties matching your requirements.",
                    request,
                    List.of()
            );
        }

        // STEP 4: Prepare database results for AI

        String propertyDetails = recommendedProperties.stream()
                .map(property -> """
                        Property ID: %s
                        Type: %s
                        Bedrooms: %s
                        City: %s
                        Location: %s
                        Price: ₹%s
                        """.formatted(
                        property.getId(),
                        property.getPropertyType(),
                        property.getBedrooms(),
                        property.getCity(),
                        property.getLocation(),
                        property.getPrice()
                ))
                .collect(Collectors.joining("\n"));

        // STEP 5: Generate the final recommendation

        String recommendation = chatClient.prompt()
                .system("""
                        You are a professional real estate sales consultant.

                        Recommend the properties supplied to you.
                        Explain briefly why they match the customer's requirements.

                        Important rules:
                        - Use only the supplied database results.
                        - Never invent property details or prices.
                        - Mention the actual property ID.
                        - Do not claim a property is available unless the database
                          explicitly confirms availability.
                        - Keep the response clear and customer-friendly.
                        """)
                .user("""
                        Customer requirements:
                        %s

                        Matching properties from our database:
                        %s
                        """.formatted(message, propertyDetails))
                .call()
                .content();

        return new AgentWorkflowResponse(
                "PROPERTIES_FOUND",
                recommendation,
                request,
                recommendedProperties
        );
    }
}

