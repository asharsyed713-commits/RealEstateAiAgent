package com.realestate.ai.tools;

import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.service.PropertySearchService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PropertySearchTools {

    private final PropertySearchService propertySearchService;


    public PropertySearchTools(PropertySearchService propertySearchService) {
        this.propertySearchService = propertySearchService;
    }

    @Tool(description = """
            Search the real estate property database.
            Use this tool when the user asks to find,
            search, or recommend properties.
            You can filter by property type, bedrooms,
            city, maximum budget, and location.
            """)
    public List<Property> searchProperties(
            @ToolParam(description = "Property type such as Apartment or Villa",
            required = false) String propertyType,
            @ToolParam(
                    description = "Number of bedrooms such as 2 or 3",
                    required = false
            )
            Integer bedrooms,

            @ToolParam(
                    description = "City where the property is located",
                    required = false
            )
            String city,

            @ToolParam(
                    description = "Maximum property budget in INR",
                    required = false
            )
            Double budget,

            @ToolParam(
                    description = "Locality or area of the property",
                    required = false
            )
            String location
    ){
        PropertySearchRequest request = new PropertySearchRequest(
                propertyType,
                bedrooms,
                city,
                budget,
                location
        );
        return propertySearchService.searchProperties(request);
    }
}
