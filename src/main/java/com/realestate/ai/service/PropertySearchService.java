package com.realestate.ai.service;

import com.realestate.ai.dto.PropertySearchRequest;
import com.realestate.ai.entity.Property;
import com.realestate.ai.repository.PropertyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;


import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class PropertySearchService {
    
    private final PropertyRepository propertyRepository;

    public PropertySearchService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }


    public List<Property> searchProperties(
            PropertySearchRequest request
    ){
       return propertyRepository.searchProperties(
               request.propertyType(),
               request.bedrooms(),
               request.city(),
               request.budget(),
               request.location()
       );
    }

    //New Paginated method
    public Page<Property> searchPropertiesPaged(
            PropertySearchRequest request, Pageable pageable
            ){
         return propertyRepository.searchPropertiesPaged(
                 request.propertyType(),
                 request.bedrooms(),
                 request.city(),
                 request.budget(),
                 request.location(),
                 pageable
         );
    }

    public Optional<Property> findCheapestProperty(PropertySearchRequest request){
        return searchProperties(request)
                .stream()
                .filter(property-> property.getPrice()!=null)
                .min(Comparator.comparing(Property::getPrice));
    }


    public List<Property> rankPropertiesByPrice(
            PropertySearchRequest request) {

        return searchProperties(request)
                .stream()
                .filter(property -> property.getPrice() != null)
                .sorted(Comparator.comparing(Property::getPrice))
                .toList();
    }

 public List<Property> rankPropertiesByRelevance(PropertySearchRequest request){
     List<Property> properties = searchByHardFilters(request);
     return properties.stream()
             .sorted(
                     Comparator.comparingInt(
                             (Property property) ->
                                     calculatePropertyScore(property, request)
                     ).reversed()
             )
             .toList();
 }

 private int calculatePropertyScore(Property property,PropertySearchRequest request){
        int score = 0;

        //Location match: 40 points
     if (request.location() != null
             && !request.location().isBlank()
             && property.getLocation() != null
             && !property.getLocation().isBlank()) {

         String preferredLocation = request.location().trim().toLowerCase();

         String propertyLocation = property.getLocation().trim().toLowerCase();

         if (propertyLocation.equals(preferredLocation)) {

             score += 40;

         } else if (propertyLocation.contains(preferredLocation)) {

             score += 25;
         }
     }


// Budget score: maximum 30 points
     if (request.budget() != null
             && request.budget() > 0
             && property.getPrice() != null
             && property.getPrice() >= 0
             && property.getPrice() <= request.budget()) {

         double affordabilityRatio =
                 (request.budget() - property.getPrice())
                         / request.budget();

         int budgetScore = (int) Math.round(
                 affordabilityRatio * 30
         );

         score += budgetScore;
     }


     // Property type match: 20 points
     if (request.propertyType() != null
             && property.getPropertyType() != null
             && property.getPropertyType().equalsIgnoreCase(
             request.propertyType())) {
         score += 20;
     }

     // Bedrooms match: 10 points
     if (request.bedrooms() != null
             && property.getBedrooms() != null
             && property.getBedrooms().equals(request.bedrooms())) {
         score += 10;
     }

     return score;
 }

 public List<Property> searchByHardFilters(PropertySearchRequest request){
        PropertySearchRequest hardFilterRequest = new PropertySearchRequest(
                request.propertyType(),
                request.bedrooms(),
                request.city(),
                request.budget(),
                null
        );

        return searchProperties(hardFilterRequest);
 }

 public List<Property> getTopRecommendedProperties(PropertySearchRequest request,
                                                   int limit){
     if (limit < 1 || limit > 20) {
         throw new IllegalArgumentException(
                 "Limit must be between 1 and 20"
         );
     }

     return rankPropertiesByRelevance(request)
             .stream()
             .limit(limit)
             .toList();
 }


    public List<Property> compareProperties(List<Long> propertyIds) {

        if (propertyIds == null || propertyIds.size() < 2) {
            throw new IllegalArgumentException(
                    "Please provide at least two property IDs."
            );
        }

        if (propertyIds.size() > 5) {
            throw new IllegalArgumentException(
                    "You can compare a maximum of five properties."
            );
        }

        return propertyIds.stream()
                .distinct()
                .map(id -> propertyRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Property not found with ID: " + id
                                )
                        )
                )
                .toList();
    }





}
