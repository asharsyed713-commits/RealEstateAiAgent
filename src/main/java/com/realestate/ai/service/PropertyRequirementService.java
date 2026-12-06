package com.realestate.ai.service;

import com.realestate.ai.dto.PropertySearchRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PropertyRequirementService {

    public List<String> findMissingRequirements(
            PropertySearchRequest request) {

        List<String> missingFields = new ArrayList<>();

        if (request.city() == null
                || request.city().isBlank()) {
            missingFields.add("city");
        }

        if (request.propertyType() == null
                || request.propertyType().isBlank()) {
            missingFields.add("propertyType");
        }

        if (request.bedrooms() == null) {
            missingFields.add("bedrooms");
        }

        if (request.budget() == null) {
            missingFields.add("budget");
        }

        return missingFields;
    }
}
