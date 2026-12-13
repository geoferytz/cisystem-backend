package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.branding.BrandingService;
import com.cosmetics.inventory.branding.BrandingSettingsEntity;
import com.cosmetics.inventory.user.PermissionGuard;
import com.cosmetics.inventory.user.PermissionModule;
import com.cosmetics.inventory.user.PermissionsService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class BrandingGraphqlController {
	private final BrandingService brandingService;
	private final PermissionGuard permissionGuard;

	public BrandingGraphqlController(BrandingService brandingService, PermissionGuard permissionGuard) {
		this.brandingService = brandingService;
		this.permissionGuard = permissionGuard;
	}

	public record BrandingDto(String title, String description, String primaryColor,
							  String logoData, String contactEmail, String contactPhone) {}

	public record SaveBrandingInput(String branch, String title, String description, String primaryColor,
									String logoData, String contactEmail, String contactPhone) {}

	private static BrandingDto toDto(BrandingService.Resolved r) {
		return new BrandingDto(r.title(), r.description(), r.primaryColor(), r.logoData(), r.contactEmail(), r.contactPhone());
	}

	/**
	 * Public on purpose: the login page needs branding before authentication.
	 * Contains no sensitive data — marketing text, a color, and public contact info.
	 */
	@QueryMapping
	public BrandingDto branding(@Argument String branch) {
		return toDto(brandingService.resolve(branch));
	}

	/** Raw stored row for the settings editor; null fields mean "inherits from global/default". */
	@QueryMapping
	public BrandingDto brandingOverride(@Argument String branch, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SETTINGS, PermissionsService.PermissionAction.VIEW);
		BrandingSettingsEntity e = brandingService.raw(branch);
		if (e == null) return new BrandingDto(null, null, null, null, null, null);
		return new BrandingDto(e.getTitle(), e.getDescription(), e.getPrimaryColor(), e.getLogoData(), e.getContactEmail(), e.getContactPhone());
	}

	@MutationMapping
	public BrandingDto saveBranding(@Argument SaveBrandingInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SETTINGS, PermissionsService.PermissionAction.EDIT);
		brandingService.save(input.branch(), input.title(), input.description(), input.primaryColor(),
				input.logoData(), input.contactEmail(), input.contactPhone());
		return toDto(brandingService.resolve(input.branch()));
	}
}
