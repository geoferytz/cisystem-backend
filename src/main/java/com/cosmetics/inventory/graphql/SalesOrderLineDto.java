package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.sales.SalesOrderLineEntity;

import java.util.List;

public record SalesOrderLineDto(
		Long id,
		Long productId,
		String sku,
		String productName,
		int quantity,
		String location,
		double unitPrice,
		Double originalPrice,
		Double lineDiscount,
		List<SalesDeductionDto> deductions,
		int returnedQuantity
) {
	public static SalesOrderLineDto from(SalesOrderLineEntity line) {
		return from(line, 0);
	}

	public static SalesOrderLineDto from(SalesOrderLineEntity line, int returnedQuantity) {
		var p = line.getProduct();
		return new SalesOrderLineDto(
				line.getId(),
				p.getId(),
				p.getSku(),
				p.getName(),
				line.getQuantity(),
				(line.getLocation() == null || line.getLocation().isBlank()) ? "MAIN" : line.getLocation(),
				line.getUnitPrice().doubleValue(),
				line.getOriginalPrice() == null ? null : line.getOriginalPrice().doubleValue(),
				line.getLineDiscount() == null ? null : line.getLineDiscount().doubleValue(),
				line.getDeductions().stream().map(SalesDeductionDto::from).toList(),
				returnedQuantity
		);
	}
}
