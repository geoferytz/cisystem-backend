package com.cosmetics.inventory.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
	private final JwtService jwtService;
	private final SessionService sessionService;

	public JwtAuthenticationFilter(JwtService jwtService, SessionService sessionService) {
		this.jwtService = jwtService;
		this.sessionService = sessionService;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header != null && header.startsWith("Bearer ")) {
			String token = header.substring("Bearer ".length()).trim();
			try {
				JwtPrincipal principal = jwtService.parseAccessToken(token);
				// Tokens issued before session tracking have no sid and stay valid until they expire/refresh.
				if (principal.sessionId() != null && !sessionActive(principal)) {
					SecurityContextHolder.clearContext();
					filterChain.doFilter(request, response);
					return;
				}
				var authorities = principal.roles().stream()
						.map(r -> new SimpleGrantedAuthority("ROLE_" + r))
						.toList();

				var auth = new UsernamePasswordAuthenticationToken(principal.subject(), null, authorities);
				auth.setDetails(principal);
				SecurityContextHolder.getContext().setAuthentication(auth);
			} catch (Exception ignored) {
				SecurityContextHolder.clearContext();
			}
		}

		filterChain.doFilter(request, response);
	}

	private boolean sessionActive(JwtPrincipal principal) {
		try {
			return sessionService.isActive(principal.sessionId(), principal.subject());
		} catch (Exception e) {
			// Fail open on storage errors so a transient DB issue does not log everyone out.
			log.warn("Session check failed for {}: {}", principal.subject(), e.getMessage());
			return true;
		}
	}
}
