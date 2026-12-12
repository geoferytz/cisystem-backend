package com.cosmetics.inventory.discount;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DiscountRepository extends JpaRepository<DiscountEntity, Long> {

	@Query("select distinct d from DiscountEntity d left join fetch d.products order by d.createdAt desc")
	List<DiscountEntity> findAllWithProducts();

	@Query("select d from DiscountEntity d join d.products p where p.id = :productId and d.active = true")
	List<DiscountEntity> findActiveForProduct(@Param("productId") long productId);
}
