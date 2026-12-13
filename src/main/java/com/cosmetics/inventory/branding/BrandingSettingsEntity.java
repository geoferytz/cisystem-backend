package com.cosmetics.inventory.branding;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Customizable branding for one scope: the global default (branch = null) or one branch.
 * Null fields mean "fall back" — branch rows fall back to the global row, which falls
 * back to the compiled-in defaults in BrandingService.
 */
@Entity
@Table(name = "branding_settings")
public class BrandingSettingsEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Owning branch code; null = the global default row. */
	@Column(length = 120, unique = true)
	private String branch;

	@Column(length = 160)
	private String title;

	@Column(length = 300)
	private String description;

	/** Hex color like #5d4bbf used as the primary/system color for this scope. */
	@Column(length = 10)
	private String primaryColor;

	/** Logo image as a data URI (base64), small files only. */
	@Lob
	@Column(columnDefinition = "TEXT")
	private String logoData;

	@Column(length = 160)
	private String contactEmail;

	@Column(length = 60)
	private String contactPhone;

	@Column(nullable = false)
	private Instant updatedAt = Instant.now();

	public Long getId() { return id; }
	public String getBranch() { return branch; }
	public void setBranch(String branch) { this.branch = branch; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getPrimaryColor() { return primaryColor; }
	public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }
	public String getLogoData() { return logoData; }
	public void setLogoData(String logoData) { this.logoData = logoData; }
	public String getContactEmail() { return contactEmail; }
	public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
	public String getContactPhone() { return contactPhone; }
	public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
