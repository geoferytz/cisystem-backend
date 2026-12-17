package com.cosmetics.inventory.category;

import jakarta.persistence.*;

@Entity
@Table(name = "categories", indexes = {
		@Index(name = "idx_categories_branch", columnList = "branch")
})
public class CategoryEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 200)
	private String name;

	@Column(length = 500)
	private String description;

	/** Null = global (all branches); otherwise the owning branch code. */
	@Column(length = 40)
	private String branch;

	@Column(nullable = false)
	private boolean active = true;

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getBranch() {
		return branch != null ? branch : "MAIN";
	}

	public void setBranch(String branch) {
		this.branch = branch;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
