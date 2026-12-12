package com.cosmetics.inventory.discount;

import com.cosmetics.inventory.product.ProductEntity;
import com.cosmetics.inventory.product.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class DiscountService {
	private final DiscountRepository discounts;
	private final ProductRepository products;

	public DiscountService(DiscountRepository discounts, ProductRepository products) {
		this.discounts = discounts;
		this.products = products;
	}

	@Transactional(readOnly = true)
	public List<DiscountEntity> list() {
		return discounts.findAllWithProducts();
	}

	/**
	 * Effective unit price for a product in a branch today: the selling price minus the
	 * best (largest) applicable active discount. Never below zero.
	 */
	public BigDecimal effectivePrice(ProductEntity product, String branch) {
		BigDecimal selling = product.getSellingPrice();
		if (selling == null) return null;
		BigDecimal best = selling;
		for (DiscountEntity d : applicable(product.getId(), branch, LocalDate.now())) {
			BigDecimal discounted = apply(selling, d);
			if (discounted.compareTo(best) < 0) best = discounted;
		}
		return best.setScale(4, RoundingMode.HALF_UP);
	}

	/** The single best applicable discount for display purposes, or null. */
	public DiscountEntity bestDiscount(long productId, String branch) {
		var product = products.findById(productId).orElse(null);
		if (product == null || product.getSellingPrice() == null) return null;
		DiscountEntity best = null;
		BigDecimal bestPrice = product.getSellingPrice();
		for (DiscountEntity d : applicable(productId, branch, LocalDate.now())) {
			BigDecimal discounted = apply(product.getSellingPrice(), d);
			if (discounted.compareTo(bestPrice) < 0) {
				bestPrice = discounted;
				best = d;
			}
		}
		return best;
	}

	private List<DiscountEntity> applicable(long productId, String branch, LocalDate date) {
		List<DiscountEntity> result = new ArrayList<>();
		for (DiscountEntity d : discounts.findActiveForProduct(productId)) {
			if (!withinWindow(d, date)) continue;
			String scope = d.getBranchCode();
			if (scope != null && !scope.isBlank() && (branch == null || !scope.equalsIgnoreCase(branch.trim()))) continue;
			result.add(d);
		}
		return result;
	}

	private boolean withinWindow(DiscountEntity d, LocalDate date) {
		if (d.getStartDate() != null && date.isBefore(d.getStartDate())) return false;
		return d.getEndDate() == null || !date.isAfter(d.getEndDate());
	}

	private BigDecimal apply(BigDecimal selling, DiscountEntity d) {
		BigDecimal result;
		if (d.getType() == DiscountEntity.Type.PERCENT) {
			BigDecimal factor = BigDecimal.ONE.subtract(d.getValue().movePointLeft(2));
			result = selling.multiply(factor);
		} else {
			result = selling.subtract(d.getValue());
		}
		if (result.signum() < 0) result = BigDecimal.ZERO;
		return result.setScale(4, RoundingMode.HALF_UP);
	}

	@Transactional
	public SaveResult save(Long id, SaveCommand cmd) {
		String name = cmd.name() == null ? "" : cmd.name().trim();
		if (name.isEmpty() || name.length() > 120) {
			throw new IllegalArgumentException("Discount name is required (max 120 characters)");
		}
		if (cmd.type() == null) {
			throw new IllegalArgumentException("Discount type is required");
		}
		if (cmd.value() == null || cmd.value().signum() <= 0) {
			throw new IllegalArgumentException("Discount value must be greater than zero");
		}
		if (cmd.type() == DiscountEntity.Type.PERCENT && cmd.value().compareTo(BigDecimal.valueOf(100)) > 0) {
			throw new IllegalArgumentException("Percentage discount cannot exceed 100%");
		}
		if (cmd.startDate() != null && cmd.endDate() != null && cmd.endDate().isBefore(cmd.startDate())) {
			throw new IllegalArgumentException("End date cannot be before the start date");
		}
		if (cmd.productIds() == null || cmd.productIds().isEmpty()) {
			throw new IllegalArgumentException("Select at least one product");
		}

		DiscountEntity d = id == null ? new DiscountEntity()
				: discounts.findById(id).orElseThrow(() -> new IllegalArgumentException("Discount not found"));
		d.setName(name);
		d.setType(cmd.type());
		d.setValue(cmd.value());
		d.setStartDate(cmd.startDate());
		d.setEndDate(cmd.endDate());
		d.setActive(cmd.active() == null || cmd.active());
		String branch = cmd.branchCode() == null || cmd.branchCode().isBlank() ? null : cmd.branchCode().trim();
		d.setBranchCode(branch);

		List<ProductEntity> targets = products.findAllById(cmd.productIds());
		if (targets.size() != new LinkedHashSet<>(cmd.productIds()).size()) {
			throw new IllegalArgumentException("One or more products were not found");
		}
		d.setProducts(new LinkedHashSet<>(targets));
		DiscountEntity saved = discounts.saveAndFlush(d);

		// Cost guard: warn (do not block) when the discount pushes a product below buying price.
		List<String> belowCost = new ArrayList<>();
		String branchScope = branch == null ? "MAIN" : branch;
		for (ProductEntity p : targets) {
			if (p.getBuyingPrice() == null || p.getSellingPrice() == null) continue;
			BigDecimal effective = effectivePrice(p, branchScope);
			if (effective.compareTo(p.getBuyingPrice()) < 0) {
				belowCost.add(p.getName());
			}
		}
		return new SaveResult(saved, belowCost);
	}

	@Transactional
	public boolean delete(long id) {
		if (!discounts.existsById(id)) {
			throw new IllegalArgumentException("Discount not found");
		}
		discounts.deleteById(id);
		return true;
	}

	public record SaveCommand(String name, DiscountEntity.Type type, BigDecimal value,
	                          LocalDate startDate, LocalDate endDate, Boolean active,
	                          String branchCode, List<Long> productIds) {}

	public record SaveResult(DiscountEntity discount, List<String> belowCostProducts) {}
}
