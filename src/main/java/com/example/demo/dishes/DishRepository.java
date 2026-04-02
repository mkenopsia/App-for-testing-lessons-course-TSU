package com.example.demo.dishes;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface DishRepository extends JpaRepository<Dish, String>, JpaSpecificationExecutor<Dish> {

    /**
     * Найти блюда по ID продукта в составе
     */
    Page<Dish> findByCompositionProductId(String productId, Pageable pageable);
}
