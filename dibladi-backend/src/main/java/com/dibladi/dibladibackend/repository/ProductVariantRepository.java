package com.dibladi.dibladibackend.repository;

import com.dibladi.dibladibackend.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductIdOrderByIdAsc(Long productId);
    List<ProductVariant> findByProductIdAndIsAvailableTrue(Long productId);
        @Query("select pv.product.id, pv.combinationLabel, count(pv.id) " +
            "from ProductVariant pv where pv.product.id in :productIds " +
            "group by pv.product.id, pv.combinationLabel")
    List<Object[]> countVariantsByProductIds(@Param("productIds") List<Long> productIds);
    void deleteByProductId(Long productId);
}
