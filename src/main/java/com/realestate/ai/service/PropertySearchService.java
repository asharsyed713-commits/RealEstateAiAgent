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



}
