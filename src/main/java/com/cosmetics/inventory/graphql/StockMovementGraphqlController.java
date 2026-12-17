package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.branch.BranchScope;
import com.cosmetics.inventory.stockmovement.StockMovementEntity;
import com.cosmetics.inventory.stockmovement.StockMovementRepository;
import com.cosmetics.inventory.stockmovement.StockMovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import com.cosmetics.inventory.user.PermissionGuard;
import com.cosmetics.inventory.user.PermissionModule;
import com.cosmetics.inventory.user.PermissionsService;

import java.util.List;

@Controller
public class StockMovementGraphqlController {
	private static final int MAX_PAGE_SIZE = 200;

	private final StockMovementRepository stockMovementRepository;
	private final PermissionGuard permissionGuard;
	private final BranchScope branchScope;

	public StockMovementGraphqlController(StockMovementRepository stockMovementRepository, PermissionGuard permissionGuard, BranchScope branchScope) {
		this.stockMovementRepository = stockMovementRepository;
		this.permissionGuard = permissionGuard;
		this.branchScope = branchScope;
	}

	/** Unpaginated, but now filtered in SQL rather than in memory — for bounded consumers like analytics. */
	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public List<StockMovementDto> stockMovements(@Argument StockMovementFilter filter, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.STOCK_MOVEMENTS, PermissionsService.PermissionAction.VIEW);
		String branch = branchScope.scopeFilter(authentication, filter != null ? filter.branch() : null);
		return stockMovementRepository.searchAll(parseType(filter), productId(filter), batchId(filter), normalize(branch))
				.stream()
				.map(StockMovementDto::from)
				.toList();
	}

	/** Paginated browse endpoint: only the requested page ever leaves the database. */
	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public StockMovementPage stockMovementsPage(@Argument StockMovementFilter filter, @Argument Integer page, @Argument Integer size,
												Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.STOCK_MOVEMENTS, PermissionsService.PermissionAction.VIEW);
		String branch = branchScope.scopeFilter(authentication, filter != null ? filter.branch() : null);
		int p = page == null || page < 0 ? 0 : page;
		int s = size == null || size < 1 ? 20 : Math.min(size, MAX_PAGE_SIZE);
		Page<StockMovementEntity> result = stockMovementRepository.search(parseType(filter), productId(filter), batchId(filter),
				normalize(branch), PageRequest.of(p, s));
		return new StockMovementPage(result.getContent().stream().map(StockMovementDto::from).toList(),
				result.getTotalElements(), p, s);
	}

	private static StockMovementType parseType(StockMovementFilter filter) {
		if (filter == null || filter.type() == null || filter.type().isBlank()) return null;
		try {
			return StockMovementType.valueOf(filter.type().trim().toUpperCase());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static Long productId(StockMovementFilter filter) {
		return filter != null ? filter.productId() : null;
	}

	private static Long batchId(StockMovementFilter filter) {
		return filter != null ? filter.batchId() : null;
	}

	/** Branch codes are stored uppercase; normalize so exact-match SQL filtering (and its index) applies. */
	private static String normalize(String branch) {
		return branch == null || branch.isBlank() ? null : branch.trim().toUpperCase();
	}

	public record StockMovementFilter(String type, Long productId, Long batchId, String branch) {
	}

	public record StockMovementPage(List<StockMovementDto> items, long totalCount, int page, int size) {
	}
}
