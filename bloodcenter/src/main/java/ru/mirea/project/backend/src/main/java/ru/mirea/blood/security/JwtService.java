package ru.mirea.blood.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
@Service
public class JwtService {
	private final SecretKey key;
	private final long accessMs;
	public JwtService(@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.access-expiration-ms:900000}") long accessMs) {
		this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
		this.accessMs = accessMs;
	}
	public String accessToken(UUID id, String username, Set<String> roles) {
		Instant now = Instant.now();
		return Jwts.builder().subject(username).claim("uid", id.toString()).claim("roles", roles)
				.issuedAt(Date.from(now)).expiration(Date.from(now.plusMillis(accessMs))).signWith(key).compact();
	}
	public Jws<Claims> parse(String token) {
		return Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
	}
	public Instant accessExpiration() {
		return Instant.now().plusMillis(accessMs);
	}
}
