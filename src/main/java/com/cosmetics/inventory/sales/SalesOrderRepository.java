package com.cosmetics.inventory.sales;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface SalesOrderRepository extends JpaRepository<SalesOrderEntity, Long> {
	List<SalesOrderEntity> findBySoldAtGreaterThanEqualAndSoldAtLessThan(Instant fromInclusive, Instant toExclusive);

	List<SalesOrderEntity> findAllByOrderBySoldAtDescIdDesc();

	long countBySoldAtGreaterThanEqual(Instant fromInclusive);

	boolean existsByReferenceNumber(String referenceNumber);

	@Query("select o from SalesOrderEntity o left join fetch o.lines where o.id = :id")
	Optional<SalesOrderEntity> findWithLinesById(@Param("id") Long id);

	@Query("select o from SalesOrderEntity o left join fetch o.lines where o.customerRef.id = :customerId order by o.soldAt asc, o.id asc")
	List<SalesOrderEntity> findWithLinesByCustomerId(@Param("customerId") Long customerId);

	/**
	 * Branch-scoped paginated browse, fully in SQL. An order belongs to a branch when any of its
	 * lines was sold there (multi-branch orders surface in each participating branch).
	 * The text query matches customer, reference, seller, or any line's product name/sku.
	 */
	@Query("select o from SalesOrderEntity o where "
			+ "(:branch is null or exists (select 1 from SalesOrderLineEntity l where l.salesOrder = o and l.location = :branch)) "
			+ "and (cast(:from as java.time.Instant) is null or o.soldAt >= :from) "
			+ "and (cast(:to as java.time.Instant) is null or o.soldAt < :to) "
			+ "and (cast(:q as string) is null or lower(o.customer) like :q or lower(o.referenceNumber) like :q or lower(o.soldBy) like :q "
			+ "     or exists (select 1 from SalesOrderLineEntity l2 where l2.salesOrder = o and (lower(l2.product.name) like :q or lower(l2.product.sku) like :q))) "
			+ "order by o.soldAt desc, o.id desc")
	Page<SalesOrderEntity> searchPage(@Param("branch") String branch,
									  @Param("from") Instant from,
									  @Param("to") Instant to,
									  @Param("q") String q,
									  Pageable pageable);
}
