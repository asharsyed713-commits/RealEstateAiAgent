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
     if(request.location()!=null
            && property.getLocation()!=null
     && property.getLocation().toLowerCase().contains(request.location().toLowerCase()))
         score+=40;

     // Budget match: 30 points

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

}
