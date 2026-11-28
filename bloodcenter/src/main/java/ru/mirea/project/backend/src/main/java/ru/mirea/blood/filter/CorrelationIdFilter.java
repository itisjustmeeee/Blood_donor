package ru.mirea.blood.filter;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.UUID;
@Component
@Order(1)
public class CorrelationIdFilter implements Filter {
	public void doFilter(ServletRequest q, ServletResponse s, FilterChain c) throws IOException, ServletException {
		HttpServletRequest r = (HttpServletRequest) q;
		HttpServletResponse w = (HttpServletResponse) s;
		String id = r.getHeader("X-Correlation-ID");
		if (id == null || id.isBlank())
			id = UUID.randomUUID().toString();
		w.setHeader("X-Correlation-ID", id);
		c.doFilter(q, s);
	}
}
