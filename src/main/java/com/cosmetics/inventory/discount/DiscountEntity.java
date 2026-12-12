package com.cosmetics.inventory.discount;

import com.cosmetics.inventory.product.ProductEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "discounts")
public class DiscountEntity {
	public enum Type { PERCENT, FIXED }

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(nullable = false, length = 10)
	@Enumerated(EnumType.STRING)
	private Type type = Type.PERCENT;

	/** Percent (1-100) when type=PERCENT, amount off each unit when type=FIXED. */
	@Column(nullable = false, precision = 19, scale = 4)
	private BigDecimal value;

	/** Inclusive validity window; null = unbounded on that side. */
	private LocalDate startDate;
	private LocalDate endDate;

	@Column(nullable = false)
	private boolean active = true;

	/** Null = applies in every branch. */
	@Column(length = 120)
	private String branchCode;

	@Column(nullable = false)
	private Instant createdAt = Instant.now();

	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "discount_products",
			joinColumns = @JoinColumn(name = "discount_id"),
			inverseJoinColumns = @JoinColumn(name = "product_id"))
	private Set<ProductEntity> products = new LinkedHashSet<>();

	public Long getId() { return id; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public Type getType() { return type; }
	public void setType(Type type) { this.type = type; }
	public BigDecimal getValue() { return value; }
	public void setValue(BigDecimal value) { this.value = value; }
	public LocalDate getStartDate() { return startDate; }
	public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
	public LocalDate getEndDate() { return endDate; }
	public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public String getBranchCode() { return branchCode; }
	public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
	public Instant getCreatedAt() { return createdAt; }
	public Set<ProductEntity> getProducts() { return products; }
	public void setProducts(Set<ProductEntity> products) { this.products = products; }
}
