package com.cosmetics.inventory.sales;

import com.cosmetics.inventory.product.ProductEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales_order_lines", indexes = {
		@Index(name = "idx_sol_location", columnList = "location"),
		@Index(name = "idx_sol_order", columnList = "sales_order_id")
})
public class SalesOrderLineEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "sales_order_id", nullable = false)
	private SalesOrderEntity salesOrder;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "product_id", nullable = false)
	private ProductEntity product;

	@Column(nullable = false)
	private int quantity;

	@Column(length = 120)
	private String location = "MAIN";

	@Column(nullable = false, precision = 19, scale = 4)
	private BigDecimal unitPrice;

	/** Catalog selling price before product discounts; null = no discount applied. */
	@Column(precision = 19, scale = 4)
	private BigDecimal originalPrice;

	/** Total product-discount amount on this line (original - unit price) x quantity. */
	@Column(precision = 19, scale = 4)
	private BigDecimal lineDiscount;

	@OneToMany(mappedBy = "salesOrderLine", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<SalesDeductionEntity> deductions = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public SalesOrderEntity getSalesOrder() {
		return salesOrder;
	}

	public void setSalesOrder(SalesOrderEntity salesOrder) {
		this.salesOrder = salesOrder;
	}

	public ProductEntity getProduct() {
		return product;
	}

	public void setProduct(ProductEntity product) {
		this.product = product;
	}

	public int getQuantity() {
		return quantity;
	}

	public void setQuantity(int quantity) {
		this.quantity = quantity;
	}

	public String getLocation() {
		return location;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public BigDecimal getUnitPrice() {
		return unitPrice;
	}

	public void setUnitPrice(BigDecimal unitPrice) {
		this.unitPrice = unitPrice;
	}

	public BigDecimal getOriginalPrice() {
		return originalPrice;
	}

	public void setOriginalPrice(BigDecimal originalPrice) {
		this.originalPrice = originalPrice;
	}

	public BigDecimal getLineDiscount() {
		return lineDiscount;
	}

	public void setLineDiscount(BigDecimal lineDiscount) {
		this.lineDiscount = lineDiscount;
	}

	public List<SalesDeductionEntity> getDeductions() {
		return deductions;
	}

	public void addDeduction(SalesDeductionEntity d) {
		deductions.add(d);
		d.setSalesOrderLine(this);
	}
}
