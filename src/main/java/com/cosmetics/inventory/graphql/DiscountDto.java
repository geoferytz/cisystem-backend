package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.discount.DiscountEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DiscountDto(
		Long id,
		String name,
		String type,
		BigDecimal value,
		String startDate,
		String endDate,
		boolean active,
		String branchCode,
		List<ProductRef> products
) {
	public record ProductRef(Long id, String sku, String name, BigDecimal sellingPrice) {}

	public static DiscountDto from(DiscountEntity d) {
		return new DiscountDto(
				d.getId(),
				d.getName(),
				d.getType().name(),
				d.getValue(),
				d.getStartDate() == null ? null : d.getStartDate().toString(),
				d.getEndDate() == null ? null : d.getEndDate().toString(),
				d.isActive(),
				d.getBranchCode(),
				d.getProducts().stream()
						.map(p -> new ProductRef(p.getId(), p.getSku(), p.getName(), p.getSellingPrice()))
						.toList()
		);
	}
}
