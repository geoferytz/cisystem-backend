package com.cosmetics.inventory.stockmovement;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovementEntity, Long> {
	List<StockMovementEntity> findAllByOrderByCreatedAtDesc();

	/**
	 * SQL-level filtering + pagination: all filtering happens in the database,
	 * only the requested page ever leaves it. Null parameters match everything.
	 * Location compare is exact — branch codes are normalized uppercase end-to-end,
	 * which also lets the (location, created_at) index do its job.
	 */
	@Query("SELECT m FROM StockMovementEntity m "
			+ "WHERE (:type IS NULL OR m.type = :type) "
			+ "AND (:productId IS NULL OR m.batch.product.id = :productId) "
			+ "AND (:batchId IS NULL OR m.batch.id = :batchId) "
			+ "AND (:location IS NULL OR m.location = :location) "
			+ "ORDER BY m.createdAt DESC, m.id DESC")
	Page<StockMovementEntity> search(@Param("type") StockMovementType type,
									 @Param("productId") Long productId,
									 @Param("batchId") Long batchId,
									 @Param("location") String location,
									 Pageable pageable);

	/** Same filtering without pagination — for bounded consumers (analytics) that genuinely need all matches. */
	@Query("SELECT m FROM StockMovementEntity m "
			+ "WHERE (:type IS NULL OR m.type = :type) "
			+ "AND (:productId IS NULL OR m.batch.product.id = :productId) "
			+ "AND (:batchId IS NULL OR m.batch.id = :batchId) "
			+ "AND (:location IS NULL OR m.location = :location) "
			+ "ORDER BY m.createdAt DESC, m.id DESC")
	List<StockMovementEntity> searchAll(@Param("type") StockMovementType type,
										@Param("productId") Long productId,
										@Param("batchId") Long batchId,
										@Param("location") String location);
}
