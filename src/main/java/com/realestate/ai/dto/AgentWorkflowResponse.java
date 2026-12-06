package com.realestate.ai.dto;

import com.realestate.ai.entity.Property;

import java.util.List;

public record AgentWorkflowResponse(
        String status,
        String message,
        PropertySearchRequest requirements,
        List<Property> properties
) {
}
