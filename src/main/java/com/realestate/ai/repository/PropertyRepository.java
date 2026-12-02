
package com.realestate.ai.repository;

import com.realestate.ai.entity.Property;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PropertyRepository extends JpaRepository<Property, Long> {

    // Normal property search with partial text matching
    @Query("""
            SELECT p FROM Property p
            WHERE (:propertyType IS NULL OR LOWER(p.propertyType) LIKE LOWER(CONCAT('%', CAST(:propertyType AS string), '%')))
            AND (:bedrooms IS NULL OR p.bedrooms = :bedrooms)
            AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', CAST(:city AS string), '%')))
            AND (:budget IS NULL OR p.price <= :budget)
            AND (:location IS NULL OR LOWER(p.location) LIKE LOWER(CONCAT('%', CAST(:location AS string), '%')))
            """)
    List<Property> searchProperties(
            @Param("propertyType") String propertyType,
            @Param("bedrooms") Integer bedrooms,
            @Param("city") String city,
            @Param("budget") Double budget,
            @Param("location") String location
    );

    // Paginated property search with partial text matching
    @Query(
            value = """
                    SELECT p FROM Property p
                    WHERE (:propertyType IS NULL OR LOWER(p.propertyType) LIKE LOWER(CONCAT('%', CAST(:propertyType AS string), '%')))
                    AND (:bedrooms IS NULL OR p.bedrooms = :bedrooms)
                    AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', CAST(:city AS string), '%')))
                    AND (:budget IS NULL OR p.price <= :budget)
                    AND (:location IS NULL OR LOWER(p.location) LIKE LOWER(CONCAT('%', CAST(:location AS string), '%')))
                    """,
            countQuery = """
                    SELECT COUNT(p) FROM Property p
                    WHERE (:propertyType IS NULL OR LOWER(p.propertyType) LIKE LOWER(CONCAT('%', CAST(:propertyType AS string), '%')))
                    AND (:bedrooms IS NULL OR p.bedrooms = :bedrooms)
                    AND (:city IS NULL OR LOWER(p.city) LIKE LOWER(CONCAT('%', CAST(:city AS string), '%')))
                    AND (:budget IS NULL OR p.price <= :budget)
                    AND (:location IS NULL OR LOWER(p.location) LIKE LOWER(CONCAT('%', CAST(:location AS string), '%')))
                    """
    )
    Page<Property> searchPropertiesPaged(
            @Param("propertyType") String propertyType,
            @Param("bedrooms") Integer bedrooms,
            @Param("city") String city,
            @Param("budget") Double budget,
            @Param("location") String location,
            Pageable pageable
    );
}
