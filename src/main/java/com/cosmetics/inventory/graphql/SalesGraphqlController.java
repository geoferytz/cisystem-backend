package com.cosmetics.inventory.graphql;

import com.cosmetics.inventory.sales.SalesOrderRepository;
import com.cosmetics.inventory.sales.SalesService;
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
import com.cosmetics.inventory.user.UserRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Controller
public class SalesGraphqlController {
	private final SalesService salesService;
	private final SalesOrderRepository salesOrderRepository;
	private final PermissionGuard permissionGuard;
	private final BranchScope branchScope;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final com.cosmetics.inventory.returns.SalesReturnRepository salesReturnRepository;
	private final com.cosmetics.inventory.returns.SalesReturnLineRepository salesReturnLineRepository;
	private final com.cosmetics.inventory.whatsapp.WhatsAppReceiptDispatcher whatsappReceipts;
	private final com.cosmetics.inventory.sales.SalesStatsService salesStatsService;

	public SalesGraphqlController(SalesService salesService, SalesOrderRepository salesOrderRepository, PermissionGuard permissionGuard, BranchScope branchScope, UserRepository userRepository, PasswordEncoder passwordEncoder,
			com.cosmetics.inventory.returns.SalesReturnRepository salesReturnRepository, com.cosmetics.inventory.returns.SalesReturnLineRepository salesReturnLineRepository,
			com.cosmetics.inventory.whatsapp.WhatsAppReceiptDispatcher whatsappReceipts,
			com.cosmetics.inventory.sales.SalesStatsService salesStatsService) {
		this.whatsappReceipts = whatsappReceipts;
		this.salesService = salesService;
		this.salesOrderRepository = salesOrderRepository;
		this.permissionGuard = permissionGuard;
		this.branchScope = branchScope;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.salesReturnRepository = salesReturnRepository;
		this.salesReturnLineRepository = salesReturnLineRepository;
		this.salesStatsService = salesStatsService;
	}

	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public List<SalesOrderDto> salesOrders(@Argument String branch, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.VIEW);
		String scoped = branchScope.scopeFilter(authentication, branch);

		// Return info for status badges: qty returned per sale line, value returned per order, orders created by exchange.
		java.util.Map<Long, Integer> returnedByLine = new java.util.HashMap<>();
		for (Object[] row : salesReturnLineRepository.sumReturnedQuantityByLine()) {
			returnedByLine.put((Long) row[0], ((Number) row[1]).intValue());
		}
		java.util.Map<Long, java.math.BigDecimal> returnedValueByOrder = new java.util.HashMap<>();
		java.util.Set<Long> exchangeOrderIds = new java.util.HashSet<>();
		java.util.Map<Long, com.cosmetics.inventory.returns.SalesReturnEntity> returnByExchangeOrder = new java.util.HashMap<>();
		for (var r : salesReturnRepository.findAllWithLines()) {
			returnedValueByOrder.merge(r.getOriginalSalesOrder().getId(), r.getReturnValue(), java.math.BigDecimal::add);
			if (r.getExchangeSalesOrder() != null) {
				exchangeOrderIds.add(r.getExchangeSalesOrder().getId());
				returnByExchangeOrder.put(r.getExchangeSalesOrder().getId(), r);
			}
		}

		return salesOrderRepository.findAllByOrderBySoldAtDescIdDesc().stream()
				.filter(o -> scoped == null || o.getLines().stream()
						.anyMatch(l -> l.getLocation() != null && l.getLocation().equalsIgnoreCase(scoped)))
				.map(o -> SalesOrderDto.from(o, returnedByLine,
						returnedValueByOrder.getOrDefault(o.getId(), java.math.BigDecimal.ZERO), exchangeOrderIds.contains(o.getId()),
						returnByExchangeOrder.get(o.getId())))
				.toList();
	}

	/**
	 * Paginated branch-scoped browse: filtering, search and sorting happen in SQL,
	 * only the requested page crosses the wire. This is what /sales uses — the
	 * unpaginated variant above stays for small bounded consumers.
	 */
	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public SalesOrderPage salesOrdersPage(@Argument String branch, @Argument String from, @Argument String to,
										  @Argument String query, @Argument Integer page, @Argument Integer size,
										  Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.VIEW);
		String scoped = branchScope.scopeFilter(authentication, branch);
		String normalizedBranch = scoped == null || scoped.isBlank() ? null : scoped.trim().toUpperCase();
		java.time.Instant fromInstant = parseInstant(from);
		java.time.Instant toInstant = parseInstant(to);
		String q = query == null || query.isBlank() ? null : "%" + query.trim().toLowerCase() + "%";
		int p = page == null || page < 0 ? 0 : page;
		int sz = size == null || size < 1 ? 20 : Math.min(size, 200);

		org.springframework.data.domain.Page<com.cosmetics.inventory.sales.SalesOrderEntity> result =
				salesOrderRepository.searchPage(normalizedBranch, fromInstant, toInstant, q, org.springframework.data.domain.PageRequest.of(p, sz));

		java.util.Map<Long, Integer> returnedByLine = new java.util.HashMap<>();
		for (Object[] row : salesReturnLineRepository.sumReturnedQuantityByLine()) {
			returnedByLine.put((Long) row[0], ((Number) row[1]).intValue());
		}
		java.util.Map<Long, java.math.BigDecimal> returnedValueByOrder = new java.util.HashMap<>();
		java.util.Set<Long> exchangeOrderIds = new java.util.HashSet<>();
		java.util.Map<Long, com.cosmetics.inventory.returns.SalesReturnEntity> returnByExchangeOrder = new java.util.HashMap<>();
		for (var r : salesReturnRepository.findAllWithLines()) {
			returnedValueByOrder.merge(r.getOriginalSalesOrder().getId(), r.getReturnValue(), java.math.BigDecimal::add);
			if (r.getExchangeSalesOrder() != null) {
				exchangeOrderIds.add(r.getExchangeSalesOrder().getId());
				returnByExchangeOrder.put(r.getExchangeSalesOrder().getId(), r);
			}
		}

		java.util.List<SalesOrderDto> items = result.getContent().stream()
				.map(o -> SalesOrderDto.from(o, returnedByLine,
						returnedValueByOrder.getOrDefault(o.getId(), java.math.BigDecimal.ZERO), exchangeOrderIds.contains(o.getId()),
						returnByExchangeOrder.get(o.getId())))
				.toList();
		return new SalesOrderPage(items, result.getTotalElements(), p, sz);
	}

	private static java.time.Instant parseInstant(String raw) {
		if (raw == null || raw.isBlank()) return null;
		try {
			return java.time.Instant.parse(raw.trim());
		} catch (Exception e) {
			return null;
		}
	}

	/** Summary-card totals computed in SQL — never requires loading orders. */
	@QueryMapping
	@PreAuthorize("isAuthenticated()")
	@Transactional(readOnly = true)
	public SalesStatsDto salesStats(@Argument String branch, @Argument String todayStart, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.VIEW);
		String scoped = branchScope.scopeFilter(authentication, branch);
		String normalizedBranch = scoped == null || scoped.isBlank() ? null : scoped.trim().toUpperCase();
		java.time.Instant start = parseInstant(todayStart);
		if (start == null) {
			start = java.time.Instant.now().minus(java.time.Duration.ofDays(1));
		}
		var stats = salesStatsService.stats(normalizedBranch, start);
		return new SalesStatsDto(stats.totalSalesValue().doubleValue(), stats.todayCollectionValue().doubleValue(), stats.orderCount());
	}

	public record SalesOrderPage(java.util.List<SalesOrderDto> items, long totalCount, int page, int size) {
	}

	public record SalesStatsDto(double totalSalesValue, double todayCollectionValue, long orderCount) {
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public SalesOrderDto createSale(@Argument CreateSaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.CREATE);
		var so = salesService.createSale(
				new SalesService.CreateSaleCommand(
						input.customer(),
						input.customerId(),
						input.referenceNumber(),
						input.discount() == null ? null : java.math.BigDecimal.valueOf(input.discount()),
						input.paymentMethod(),
						input.amountReceived() == null ? null : java.math.BigDecimal.valueOf(input.amountReceived()),
						input.lines().stream().map(l -> new SalesService.CreateSaleLineCommand(
								l.productId(),
								l.quantity(),
								l.unitPrice(),
								branchScope.resolveLocation(authentication, l.location())
						)).toList()
				),
			authentication
		);
		whatsappReceipts.dispatch(so.getId(), authentication.getName());
		return SalesOrderDto.from(so);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public SalesOrderDto updateSale(@Argument UpdateSaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.EDIT);
		var existing = salesOrderRepository.findWithLinesById(input.id()).orElseThrow();
		for (var line : existing.getLines()) {
			branchScope.assertBranch(authentication, line.getLocation());
		}
		var so = salesService.updateSale(
				new SalesService.UpdateSaleCommand(
						input.id(),
						input.customer(),
						input.customerId(),
						input.referenceNumber(),
						input.discount() == null ? null : java.math.BigDecimal.valueOf(input.discount()),
						input.paymentMethod(),
						input.amountReceived() == null ? null : java.math.BigDecimal.valueOf(input.amountReceived()),
						input.lines().stream().map(l -> new SalesService.CreateSaleLineCommand(
								l.productId(),
								l.quantity(),
								l.unitPrice(),
								branchScope.resolveLocation(authentication, l.location())
						)).toList()
				),
			authentication
		);
		return SalesOrderDto.from(so);
	}

	@MutationMapping
	@PreAuthorize("isAuthenticated()")
	public boolean deleteSale(@Argument DeleteSaleInput input, Authentication authentication) {
		permissionGuard.require(authentication, PermissionModule.SALES, PermissionsService.PermissionAction.DELETE);
		var existing = salesOrderRepository.findWithLinesById(input.id()).orElseThrow();
		for (var line : existing.getLines()) {
			branchScope.assertBranch(authentication, line.getLocation());
		}
		requireAdminApproval(authentication, input.adminCode());
		return salesService.deleteSale(input.id(), authentication);
	}

	private void requireAdminApproval(Authentication authentication, String adminCode) {
		boolean isAdmin = false;
		for (GrantedAuthority a : authentication.getAuthorities()) {
			if (a != null && "ROLE_ADMIN".equalsIgnoreCase(String.valueOf(a.getAuthority()))) {
				isAdmin = true;
				break;
			}
		}
		if (isAdmin) {
			return;
		}
		if (adminCode == null || adminCode.isBlank()) {
			throw new IllegalArgumentException("Admin approval code is required to delete a sale");
		}
		String code = adminCode.trim();
		boolean approved = userRepository.findAll().stream()
				.filter(u -> u.isActive() && u.getRoles().stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r.getName())))
				.anyMatch(u -> passwordEncoder.matches(code, u.getPasswordHash()));
		if (!approved) {
			throw new IllegalArgumentException("Invalid admin approval code");
		}
	}

	public record CreateSaleInput(String customer, Long customerId, String referenceNumber, Double discount, String paymentMethod, Double amountReceived, List<CreateSaleLineInput> lines) {
	}

	public record CreateSaleLineInput(long productId, int quantity, double unitPrice, String location) {
	}

	public record UpdateSaleInput(long id, String customer, Long customerId, String referenceNumber, Double discount, String paymentMethod, Double amountReceived, List<CreateSaleLineInput> lines) {
	}

	public record DeleteSaleInput(long id, String adminCode) {
	}
}
