package ru.mirea.blood.filter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mirea.blood.security.*;
import java.io.IOException;
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
	private final JwtService jwt;
	private final AppUserDetailsService users;
	public JwtAuthenticationFilter(JwtService jwt, AppUserDetailsService users) {
		this.jwt = jwt;
		this.users = users;
	}
	@Override
	protected void doFilterInternal(HttpServletRequest r, HttpServletResponse s, FilterChain chain)
			throws ServletException, IOException {
		String h = r.getHeader("Authorization");
		if (h != null && h.startsWith("Bearer ")) {
			try {
				String subject = jwt.parse(h.substring(7)).getPayload().getSubject();
				var details = (AppUserDetails) users.loadUserByUsername(subject);
				var auth = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
				SecurityContextHolder.getContext().setAuthentication(auth);
			} catch (Exception ignored) {
				SecurityContextHolder.clearContext();
			}
		}
		chain.doFilter(r, s);
	}
}
