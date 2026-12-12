package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.mysales.MySalesRepository;
import com.cosmetics.inventory.mysales.MySalesService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import com.cosmetics.inventory.branch.BranchScope;
import com.cosmetics.inventory.user.PermissionGuard;
import com.cosmetics.inventory.user.PermissionModule;
import com.cosmetics.inventory.user.PermissionsService;

import java.util.List;

@Controller
public class MySalesGraphqlController {
	private final MySalesService mySalesService;
	private final MySalesRepository mySalesRepository;
	private final PermissionGuard permissionGuard;
	private final BranchScope branchScope;

	public MySalesGraphqlController(MySalesService mySalesService, MySalesRepository mySalesRepository, PermissionGuard permissionGuard, BranchScope branchScope) {
		this.mySalesService = mySalesService;
		this.mySalesRepository = mySalesRepository;
		this.permissionGuard = permissionGuard;
		this.branchScope = branchScope;
	}

	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public List<MySaleDto> mySales(@Argument String branch, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.MY_SALES, PermissionsService.PermissionAction.VIEW);
		String scoped = branchScope.scopeFilter(authentication, branch);
		return mySalesService.findAll().stream()
				.filter(sl -> scoped == null || sl.getBranch().equalsIgnoreCase(scoped))
				.map(MySaleDto::from).toList();
	}

	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public MySaleDto mySale(@Argument long id, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.MY_SALES, PermissionsService.PermissionAction.VIEW);
		return mySalesRepository.findById(id).map(MySaleDto::from).orElse(null);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public MySaleDto createMySale(@Argument CreateMySaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.MY_SALES, PermissionsService.PermissionAction.CREATE);
		var sale = mySalesService.create(
				new MySalesService.CreateMySaleCommand(
						input.customer(),
						input.referenceNumber(),
						input.lines().stream().map(l -> new MySalesService.CreateMySaleLineCommand(
								l.productName(),
								l.quantity(),
								l.unitPrice()
						)).toList(),
						branchScope.resolveLocation(authentication, input.branch())
				),
			authentication
		);
		return MySaleDto.from(sale);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public MySaleDto updateMySale(@Argument UpdateMySaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.MY_SALES, PermissionsService.PermissionAction.EDIT);
		var sale = mySalesService.update(
				new MySalesService.UpdateMySaleCommand(
						input.id(),
						input.customer(),
						input.referenceNumber(),
						input.lines().stream().map(l -> new MySalesService.CreateMySaleLineCommand(
								l.productName(),
								l.quantity(),
								l.unitPrice()
						)).toList()
				)
		);
		return MySaleDto.from(sale);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public boolean deleteMySale(@Argument DeleteMySaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.MY_SALES, PermissionsService.PermissionAction.DELETE);
		return mySalesService.delete(input.id());
	}

	public record CreateMySaleInput(String customer, String referenceNumber, List<CreateMySaleLineInput> lines, String branch) {
	}

	public record UpdateMySaleInput(long id, String customer, String referenceNumber, List<CreateMySaleLineInput> lines) {
	}

	public record DeleteMySaleInput(long id) {
	}

	public record CreateMySaleLineInput(String productName, int quantity, double unitPrice) {
	}
}
