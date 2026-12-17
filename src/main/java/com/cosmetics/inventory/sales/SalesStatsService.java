package com.cosmetics.inventory.sales;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Branch-scoped sales aggregates computed entirely in SQL — the summary cards must not
 * require loading orders into memory, otherwise they collapse exactly when sales grow.
 */
@Service
public class SalesStatsService {
	private final EntityManager em;

	public SalesStatsService(EntityManager em) {
		this.em = em;
	}

	public record SalesStats(BigDecimal totalSalesValue, BigDecimal todayCollectionValue, long orderCount) {}

	/**
	 * Net value per order = max(0, line totals - order discount - returned value);
	 * mirrors the frontend saleNetValue exactly. An order counts in a branch when any
	 * of its lines was sold there. todayStart is the client timezone's midnight.
	 */
	@Transactional(readOnly = true)
	public SalesStats stats(String branch, Instant todayStart) {
		String sql = """
				WITH branch_orders AS (
				  SELECT o.id, o.discount, o.sold_at FROM sales_orders o
				  WHERE (:branch IS NULL OR EXISTS (
				    SELECT 1 FROM sales_order_lines l WHERE l.sales_order_id = o.id AND l.location = :branch))
				), line_totals AS (
				  SELECT sales_order_id, SUM(quantity * unit_price) AS total
				  FROM sales_order_lines GROUP BY sales_order_id
				), return_totals AS (
				  SELECT original_sales_order_id, SUM(return_value) AS rval
				  FROM sales_returns GROUP BY original_sales_order_id
				)
				SELECT
				  COALESCE(SUM(GREATEST(0, COALESCE(lt.total, 0) - COALESCE(bo.discount, 0) - COALESCE(rt.rval, 0))), 0),
				  COALESCE(SUM(CASE WHEN bo.sold_at >= :todayStart
				    THEN GREATEST(0, COALESCE(lt.total, 0) - COALESCE(bo.discount, 0) - COALESCE(rt.rval, 0)) ELSE 0 END), 0),
				  COUNT(*)
				FROM branch_orders bo
				LEFT JOIN line_totals lt ON lt.sales_order_id = bo.id
				LEFT JOIN return_totals rt ON rt.original_sales_order_id = bo.id
				""";
		Object[] row = (Object[]) em.createNativeQuery(sql)
				.setParameter("branch", branch)
				.setParameter("todayStart", todayStart)
				.getSingleResult();
		return new SalesStats(
				row[0] instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(row[0])),
				row[1] instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(row[1])),
				row[2] instanceof Number n ? n.longValue() : 0L);
	}
}
