package com.realestate.ai.tools;

import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.repository.PropertyRepository;
import com.realestate.ai.service.PropertySearchService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PropertySearchTools {

    private final PropertySearchService propertySearchService;
    private final PropertyRepository propertyRepository;


    public PropertySearchTools(PropertySearchService propertySearchService, PropertyRepository propertyRepository) {
        this.propertySearchService = propertySearchService;
        this.propertyRepository = propertyRepository;
    }

    //Search properties tool for the AI agent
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

    //Count properties tool for the AI agent
    @Tool(description = """
            Count the total number of properties available
            in the database.
            Use this when the user asks how many properties exist.
            """)
    public Long countProperties() {
        return propertyRepository.count();
    }

    //Get property by ID tool for the AI agent
    @Tool(description = """
            Get a specific property by its ID.
            Use this when the user asks for details about a particular property.
            """)
    public Optional<Property> getPropertyById(@ToolParam(description = "The ID of the property to retrieve") Long id) {
        return propertyRepository.findById(id);
    }
}
