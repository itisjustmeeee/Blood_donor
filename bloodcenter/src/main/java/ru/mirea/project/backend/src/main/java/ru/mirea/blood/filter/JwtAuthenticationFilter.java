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
	protected void doFilterInternal(
    	HttpServletRequest request,
        HttpServletResponse response,
        FilterChain chain
	) throws ServletException, IOException {

    	String header = request.getHeader("Authorization");

    	if (header != null && header.startsWith("Bearer ")) {
        	try {
            	var claims = jwt.parse(header.substring(7)).getPayload();

            	String username = claims.getSubject();
            	String userId = claims.get("uid", String.class);

            	if (username == null || userId == null) {
                	throw new IllegalArgumentException("JWT не содержит идентификатор пользователя");
            	}

            	var details = (AppUserDetails) users.loadUserByUsername(username);

            	if (!details.getId().toString().equals(userId)) {
                	throw new IllegalArgumentException("Идентификатор пользователя не совпадает");
            	}

            	if (!details.isEnabled() || !details.isAccountNonLocked()) {
                	throw new IllegalArgumentException("Учётная запись отключена или заблокирована");
            	}

            	var authentication = new UsernamePasswordAuthenticationToken(
                	details,
                    null,
                    details.getAuthorities()
            	);

            	SecurityContextHolder.getContext().setAuthentication(authentication);

        	} catch (Exception ex) {
            	SecurityContextHolder.clearContext();
        	}
    	}

    	chain.doFilter(request, response);
	}
}
