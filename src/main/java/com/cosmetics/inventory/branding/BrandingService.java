package com.cosmetics.inventory.branding;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Resolves effective branding for a scope by layering: compiled-in defaults,
 * overridden by the global row, overridden by the branch row.
 */
@Service
public class BrandingService {
	/** Compiled-in fallbacks — match the original hardcoded branding. */
	public static final String DEFAULT_TITLE = "Gyla Cosmetics";
	public static final String DEFAULT_DESCRIPTION = "Your Beauty, Our Duty";
	public static final String DEFAULT_COLOR = "#5d4bbf";
	public static final String DEFAULT_EMAIL = "info@naboo.co.tz";
	public static final String DEFAULT_PHONE = "+255 684 455 740";

	private final BrandingSettingsRepository repo;

	public BrandingService(BrandingSettingsRepository repo) {
		this.repo = repo;
	}

	public record Resolved(String title, String description, String primaryColor,
						   String logoData, String contactEmail, String contactPhone) {}

	/** Effective branding for a branch (null/blank = global only). Every field always non-null except logoData. */
	@Transactional(readOnly = true)
	public Resolved resolve(String branch) {
		BrandingSettingsEntity global = repo.findByBranchIsNull().orElse(null);
		BrandingSettingsEntity own = (branch == null || branch.isBlank()) ? null : repo.findByBranch(branch).orElse(null);
		return new Resolved(
				pick(own == null ? null : own.getTitle(), global == null ? null : global.getTitle(), DEFAULT_TITLE),
				pick(own == null ? null : own.getDescription(), global == null ? null : global.getDescription(), DEFAULT_DESCRIPTION),
				pick(own == null ? null : own.getPrimaryColor(), global == null ? null : global.getPrimaryColor(), DEFAULT_COLOR),
				pick(own == null ? null : own.getLogoData(), global == null ? null : global.getLogoData(), null),
				pick(own == null ? null : own.getContactEmail(), global == null ? null : global.getContactEmail(), DEFAULT_EMAIL),
				pick(own == null ? null : own.getContactPhone(), global == null ? null : global.getContactPhone(), DEFAULT_PHONE));
	}

	private static String pick(String branchVal, String globalVal, String fallback) {
		if (branchVal != null && !branchVal.isBlank()) return branchVal;
		if (globalVal != null && !globalVal.isBlank()) return globalVal;
		return fallback;
	}

	/** Raw stored row for the editor — null fields mean "inherits". Null branch = global row. */
	@Transactional(readOnly = true)
	public BrandingSettingsEntity raw(String branch) {
		if (branch == null || branch.isBlank()) return repo.findByBranchIsNull().orElse(null);
		return repo.findByBranch(branch).orElse(null);
	}

	@Transactional
	public BrandingSettingsEntity save(String branch, String title, String description, String primaryColor,
									   String logoData, String contactEmail, String contactPhone) {
		BrandingSettingsEntity e = (branch == null || branch.isBlank())
				? repo.findByBranchIsNull().orElseGet(BrandingSettingsEntity::new)
				: repo.findByBranch(branch).orElseGet(BrandingSettingsEntity::new);
		e.setBranch(branch == null || branch.isBlank() ? null : branch);
		e.setTitle(trimToNull(title));
		e.setDescription(trimToNull(description));
		e.setPrimaryColor(trimToNull(primaryColor));
		e.setLogoData(trimToNull(logoData));
		e.setContactEmail(trimToNull(contactEmail));
		e.setContactPhone(trimToNull(contactPhone));
		e.setUpdatedAt(Instant.now());
		return repo.save(e);
	}

	private static String trimToNull(String s) {
		if (s == null) return null;
		String t = s.trim();
		return t.isEmpty() ? null : t;
	}
}
