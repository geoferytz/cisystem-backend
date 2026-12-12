package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.discount.DiscountEntity;
import com.cosmetics.inventory.discount.DiscountService;
import com.cosmetics.inventory.user.PermissionGuard;
import com.cosmetics.inventory.user.PermissionModule;
import com.cosmetics.inventory.user.PermissionsService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Controller
public class DiscountGraphqlController {
	private final DiscountService discountService;
	private final PermissionGuard permissionGuard;

	public DiscountGraphqlController(DiscountService discountService, PermissionGuard permissionGuard) {
		this.discountService = discountService;
		this.permissionGuard = permissionGuard;
	}

	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public List<DiscountDto> discounts(Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.DISCOUNTS, PermissionsService.PermissionAction.VIEW);
		return discountService.list().stream().map(DiscountDto::from).toList();
	}

	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public DiscountDto discount(@Argument long id, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.DISCOUNTS, PermissionsService.PermissionAction.VIEW);
		return discountService.list().stream().filter(d -> d.getId() == id).findFirst().map(DiscountDto::from).orElse(null);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public DiscountPayload saveDiscount(@Argument SaveDiscountInput input, Authentication authentication) {
		boolean create = input.id() == null;
		permissionGuard.require(authentication, PermissionModule.DISCOUNTS,
				create ? PermissionsService.PermissionAction.CREATE : PermissionsService.PermissionAction.EDIT);
		var result = discountService.save(input.id(), new DiscountService.SaveCommand(
				input.name(),
				input.type() == null ? null : DiscountEntity.Type.valueOf(input.type()),
				input.value() == null ? null : BigDecimal.valueOf(input.value()),
				parseDate(input.startDate()),
				parseDate(input.endDate()),
				input.active(),
				input.branchCode(),
				input.productIds() == null ? List.of() : input.productIds()
		));
		return new DiscountPayload(DiscountDto.from(result.discount()), result.belowCostProducts());
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public boolean deleteDiscount(@Argument long id, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.DISCOUNTS, PermissionsService.PermissionAction.DELETE);
		return discountService.delete(id);
	}

	private static LocalDate parseDate(String value) {
		if (value == null || value.isBlank()) return null;
		return LocalDate.parse(value.trim());
	}

	public record SaveDiscountInput(Long id, String name, String type, Double value,
	                                String startDate, String endDate, Boolean active,
	                                String branchCode, List<Long> productIds) {}

	public record DiscountPayload(DiscountDto discount, List<String> belowCostProducts) {}
}
