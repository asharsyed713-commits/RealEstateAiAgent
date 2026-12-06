package com.realestate.ai.service;

import com.realestate.ai.dto.PropertySearchRequest;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PropertyFollowUpService {

    private final ChatClient chatClient;

    private final PropertyRequirementService requirementService;

    public PropertyFollowUpService(
            ChatClient.Builder chatClientBuilder,
            PropertyRequirementService requirementService) {

        this.chatClient = chatClientBuilder.build();
        this.requirementService = requirementService;
    }

    public String generateFollowUpQuestion(
            PropertySearchRequest request) {

        List<String> missingFields =
                requirementService.findMissingRequirements(request);

        if (missingFields.isEmpty()) {
            return "I have all the required details. Let me search for matching properties.";
        }

        return chatClient.prompt()
                .system("""
                        You are a professional real estate sales assistant.

                        Your task is to ask the customer for missing
                        property requirements.

                        Ask only one concise question at a time.

                        Missing fields:
                        - city: Ask which city they prefer.
                        - propertyType: Ask apartment or villa.
                        - bedrooms: Ask how many bedrooms they need.
                        - budget: Ask their maximum budget.

                        Do not ask about fields that are already available.

                        Do not invent customer requirements.
                        """)
                .user("Missing requirements: " + missingFields)
                .call()
                .content();
    }
}
