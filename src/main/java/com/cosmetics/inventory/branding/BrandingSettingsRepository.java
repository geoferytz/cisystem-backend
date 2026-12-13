package com.cosmetics.inventory.branding;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BrandingSettingsRepository extends JpaRepository<BrandingSettingsEntity, Long> {
	Optional<BrandingSettingsEntity> findByBranch(String branch);
	Optional<BrandingSettingsEntity> findByBranchIsNull();
}
