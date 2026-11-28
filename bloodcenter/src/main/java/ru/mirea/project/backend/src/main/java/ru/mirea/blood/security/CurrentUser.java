package ru.mirea.blood.security;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;
public final class CurrentUser {
	private CurrentUser() {
	}
	public static AppUserDetails details() {
		Object p = SecurityContextHolder.getContext().getAuthentication() == null
				? null
				: SecurityContextHolder.getContext().getAuthentication().getPrincipal();
		return p instanceof AppUserDetails d ? d : null;
	}
	public static UUID id() {
		return details() == null ? null : details().getId();
	}
	public static boolean has(String role) {
		return details() != null && details().getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(role));
	}
}
