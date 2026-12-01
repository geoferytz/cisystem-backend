package com.cosmetics.inventory.user;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionGuard {
	private final PermissionsService permissionsService;
	private final UserRepository userRepository;

	public PermissionGuard(PermissionsService permissionsService, UserRepository userRepository) {
		this.permissionsService = permissionsService;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public void require(Authentication authentication, PermissionModule module, PermissionsService.PermissionAction action) {
		if (authentication == null || authentication.getPrincipal() == null) {
			throw new AccessDeniedException("Not authenticated");
		}
		if (hasRole(authentication, "ROLE_ADMIN")) {
			return;
		}
		String email = String.valueOf(authentication.getPrincipal());
		UserEntity user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
		boolean ok = permissionsService.hasPermission(user.getId(), module, action);
		if (!ok) {
			throw new AccessDeniedException("Forbidden");
		}
	}

	/** Non-throwing check — for "either/or" gates across modules. */
	@Transactional(readOnly = true)
	public boolean allows(Authentication authentication, PermissionModule module, PermissionsService.PermissionAction action) {
		if (authentication == null || authentication.getPrincipal() == null) {
			return false;
		}
		if (hasRole(authentication, "ROLE_ADMIN")) {
			return true;
		}
		UserEntity user = userRepository.findByEmailIgnoreCase(String.valueOf(authentication.getPrincipal())).orElse(null);
		return user != null && permissionsService.hasPermission(user.getId(), module, action);
	}

	@Transactional(readOnly = true)
	public void requireAny(Authentication authentication, PermissionsService.PermissionAction action, PermissionModule... modules) {
		if (authentication == null || authentication.getPrincipal() == null) {
			throw new AccessDeniedException("Not authenticated");
		}
		if (hasRole(authentication, "ROLE_ADMIN")) {
			return;
		}
		String email = String.valueOf(authentication.getPrincipal());
		UserEntity user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
		for (PermissionModule m : modules) {
			if (m != null && permissionsService.hasPermission(user.getId(), m, action)) {
				return;
			}
		}
		throw new AccessDeniedException("Forbidden");
	}

	/** Requires a fine-grained action (see PermissionCatalog). Admins always pass. */
	@Transactional(readOnly = true)
	public void requireExtra(Authentication authentication, PermissionModule module, String code) {
		if (authentication == null || authentication.getPrincipal() == null) {
			throw new AccessDeniedException("Not authenticated");
		}
		if (hasRole(authentication, "ROLE_ADMIN")) {
			return;
		}
		UserEntity user = userRepository.findByEmailIgnoreCase(String.valueOf(authentication.getPrincipal())).orElseThrow();
		if (!permissionsService.hasExtra(user.getId(), module, code)) {
			throw new AccessDeniedException("Forbidden");
		}
	}

	/** Soft gate: blocks only when the module was configured and this action was explicitly left off. */
	@Transactional(readOnly = true)
	public void rejectIfDenied(Authentication authentication, PermissionModule module, String code) {
		if (authentication == null || authentication.getPrincipal() == null || hasRole(authentication, "ROLE_ADMIN")) {
			return;
		}
		UserEntity user = userRepository.findByEmailIgnoreCase(String.valueOf(authentication.getPrincipal())).orElse(null);
		if (user != null && permissionsService.explicitlyDenied(user.getId(), module, code)) {
			throw new AccessDeniedException("Forbidden");
		}
	}

	private boolean hasRole(Authentication authentication, String role) {
		for (GrantedAuthority a : authentication.getAuthorities()) {
			if (a != null && role.equalsIgnoreCase(String.valueOf(a.getAuthority()))) {
				return true;
			}
		}
		return false;
	}
}
