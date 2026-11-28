package ru.mirea.blood.security;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import ru.mirea.blood.domain.AppUser;
import java.util.*;
public class AppUserDetails implements UserDetails {
	private final AppUser u;
	public AppUserDetails(AppUser u) {
		this.u = u;
	}
	public UUID getId() {
		return u.getId();
	}
	public AppUser getUser() {
		return u;
	}
	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return u.getRoles().stream().map(r -> new SimpleGrantedAuthority(r.getName())).toList();
	}
	@Override
	public String getPassword() {
		return u.getPasswordHash();
	}
	@Override
	public String getUsername() {
		return u.getUsername();
	}
	@Override
	public boolean isEnabled() {
		return u.isActive() && u.getLockedUntil() == null;
	}
	@Override
	public boolean isAccountNonLocked() {
		return u.getLockedUntil() == null || u.getLockedUntil().isBefore(java.time.Instant.now());
	}
	@Override
	public boolean isAccountNonExpired() {
		return true;
	}
	@Override
	public boolean isCredentialsNonExpired() {
		return !u.isTemporaryPassword();
	}
}
