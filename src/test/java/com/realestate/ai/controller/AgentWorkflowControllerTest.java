package com.realestate.ai.controller;


import com.realestate.ai.dto.AgentWorkflowResponse;
import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.service.RealEstateAgentWorkflowService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AgentWorkflowController.class)
class AgentWorkflowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RealEstateAgentWorkflowService workflowService;

    @Test
    void shouldReturnPropertiesFound() throws Exception {

        PropertySearchRequest request =
                new PropertySearchRequest(
                        "Apartment",
                        2,
                        "Hyderabad",
                        8000000.0,
                        "Kondapur"
                );

        Property property = new Property();
        property.setId(5L);
        property.setPropertyType("Apartment");
        property.setBedrooms(2);
        property.setCity("Hyderabad");
        property.setPrice(7500000.0);
        property.setLocation("Kondapur");

        AgentWorkflowResponse response =
                new AgentWorkflowResponse(
                        "PROPERTIES_FOUND",
                        "Here are your matching properties.",
                        request,
                        List.of(property)
                );

        when(workflowService.processCustomerMessage(anyString()))
                .thenReturn(response);

        mockMvc.perform(post("/api/agent/workflow")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("I need a 2BHK apartment in Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("PROPERTIES_FOUND"))
                .andExpect(jsonPath("$.properties[0].id")
                        .value(5));
    }

    @Test
    void shouldReturnNeedsMoreInformation() throws Exception {

        PropertySearchRequest request =
                new PropertySearchRequest(
                        "Apartment",
                        2,
                        "Hyderabad",
                        null,
                        null
                );

        AgentWorkflowResponse response =
                new AgentWorkflowResponse(
                        "NEEDS_MORE_INFORMATION",
                        "What is your maximum budget?",
                        request,
                        List.of()
                );

        when(workflowService.processCustomerMessage(anyString()))
                .thenReturn(response);

        mockMvc.perform(post("/api/agent/workflow")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("I need a 2BHK apartment in Hyderabad"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("NEEDS_MORE_INFORMATION"));
    }

    @Test
    void shouldReturnNoPropertiesFound() throws Exception {

        AgentWorkflowResponse response =
                new AgentWorkflowResponse(
                        "NO_PROPERTIES_FOUND",
                        "No matching properties found.",
                        null,
                        List.of()
                );

        when(workflowService.processCustomerMessage(anyString()))
                .thenReturn(response);

        mockMvc.perform(post("/api/agent/workflow")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("I need a 5BHK villa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("NO_PROPERTIES_FOUND"))
                .andExpect(jsonPath("$.properties.length()")
                        .value(0));
    }
}

