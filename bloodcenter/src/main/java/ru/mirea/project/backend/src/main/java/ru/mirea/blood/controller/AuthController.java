package ru.mirea.blood.controller;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import ru.mirea.blood.dto.*;
import ru.mirea.blood.service.AuthService;
import java.util.Map;
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {
	private final AuthService auth;
	public AuthController(AuthService auth) {
		this.auth = auth;
	}
	@PostMapping("/register")
	@ResponseStatus(org.springframework.http.HttpStatus.CREATED)
	public UserDto register(@Valid @RequestBody RegisterRequest request) {
    	return auth.register(request);
	}
	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody LoginRequest r) {
		return auth.login(r);
	}
	@PostMapping("/refresh")
	public TokenResponse refresh(@RequestBody Map<String, String> b) {
		return auth.refresh(b.get("refreshToken"));
	}
	@PostMapping("/logout")
	public void logout(@RequestBody Map<String, String> b) {
		auth.logout(b.get("refreshToken"));
	}
	@GetMapping("/me")
	public UserDto me() {
		return auth.me();
	}
	@PostMapping("/password")
	public void password(@RequestBody Map<String, String> b) {
		auth.changePassword(b.get("oldPassword"), b.get("newPassword"));
	}
}
