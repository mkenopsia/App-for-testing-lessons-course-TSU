package com.example.demo.products;

import com.example.demo.dishes.Dish;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, String>, JpaSpecificationExecutor<Product> {

    /**
     * Найти продукты, в которых используется данный продукт
     */
    @Query("SELECT DISTINCT d FROM Dish d JOIN d.composition c WHERE c.product.id = :productId")
    List<Dish> findByCompositionProductId(@Param("productId") String productId);

    boolean existsByName(String name);
}