package ru.mirea.blood.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.blood.domain.*;
import ru.mirea.blood.dto.*;
import ru.mirea.blood.error.ApiException;
import ru.mirea.blood.repository.*;
import ru.mirea.blood.security.JwtService;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
@Service
@Transactional
public class AuthService {
	private final UserRepository users;
	private final RefreshSessionRepository sessions;
	private final PasswordEncoder encoder;
	private final JwtService jwt;
	private final long refreshMs;
	private final AuditRepository audit;
	private final DonorRepository donors;
	private final RoleRepository roles;
	private final DoctorRepository doctors;
	private final BloodGroupRepository bloodGroups;
	public AuthService(
        UserRepository u,
        RefreshSessionRepository s,
        PasswordEncoder e,
        JwtService j,
        @Value("${app.jwt.refresh-expiration-ms:604800000}") long ms,
        AuditRepository a,
        DonorRepository d,
        RoleRepository r,
        DoctorRepository doctors,
        BloodGroupRepository bloodGroups
	) {
    	users = u;
    	sessions = s;
    	encoder = e;
    	jwt = j;
    	refreshMs = ms;
    	audit = a;
    	donors = d;
    	roles = r;
		this.doctors = doctors;
		this.bloodGroups = bloodGroups;
	}
	public UserDto register(RegisterRequest in) {

    	String username = in.username().trim().toLowerCase();
    	String fullName = in.fullName().trim();

    	if (users.existsByUsername(username)) {
        	throw new ApiException(
            	HttpStatus.CONFLICT,
            	"Пользователь с таким email уже существует"
        	);
    	}

    	validatePassword(in.password());

		String roleName = in.role() == null || in.role().isBlank()
				? "ROLE_DONOR"
				: in.role().trim().toUpperCase(Locale.ROOT);
		if (!Set.of("ROLE_DONOR", "ROLE_ADMIN").contains(roleName)) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"Для самостоятельной регистрации доступна роль донора или врача"
			);
		}
		BloodGroup donorBloodGroup = null;
        if ("ROLE_DONOR".equals(roleName)) {
            if (in.age() == null || in.weight() == null
                    || in.gender() == null || in.gender().isBlank()) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Для регистрации донора укажите возраст, пол и вес"
                );
            }
            if (in.bloodGroupId() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Выберите группу крови");
            }
            donorBloodGroup = bloodGroups.findById(in.bloodGroupId())
                    .filter(BloodGroup::isEnabled)
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.BAD_REQUEST, "Выбранная группа крови недоступна"));
        }
		Role role = roles.findByName(roleName)
				.orElseThrow(() -> new IllegalStateException(
						"В базе данных отсутствует роль " + roleName
				));

    	AppUser user = new AppUser();
    	user.setUsername(username);
    	user.setFullName(fullName);
    	user.setPasswordHash(encoder.encode(in.password()));
    	user.setActive(true);
    	user.setTemporaryPassword(false);
    	user.setFailedAttempts(0);
		user.setRoles(Set.of(role));
    	user.setUpdatedAt(Instant.now());

    	user = users.save(user);

        if ("ROLE_DONOR".equals(roleName)) {
			Donor donor = new Donor();
			donor.setUser(user);
			donor.setFullName(fullName);
			donor.setEmail(username);
			donor.setAge(in.age());
			donor.setGender(in.gender().trim());
			donor.setWeight(in.weight());
			donor.setBloodGroup(donorBloodGroup);
			donor.setActive(true);
			donor.setUpdatedAt(Instant.now());
			donors.save(donor);
		} else {
			Doctor doctor = new Doctor();
			doctor.setUser(user);
			doctor.setFullName(fullName);
			doctor.setEmail(username);
			doctors.save(doctor);
		}

    	AuditRecord record = new AuditRecord();
    	record.setUserId(user.getId());
    	record.setEventType("REGISTER");
    	record.setEntityType("USER");
    	record.setEntityUuid(user.getId());
    	record.setDescription("Регистрация нового пользователя");

    	audit.save(record);

    	return new UserDto(
        	user.getId(),
        	user.getUsername(),
        	user.getFullName(),
        	user.isActive(),
        	user.isTemporaryPassword(),
        	user.getRoles().stream()
            	.map(Role::getName)
            	.collect(java.util.stream.Collectors.toSet())
    	);
	}
	@Transactional(noRollbackFor = ApiException.class)
	public TokenResponse login(LoginRequest in) {
		AppUser u = users.findByUsername(in.username())
				.orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль"));
		if (!u.isActive())
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Учётная запись отключена");
		if (u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now()))
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Учётная запись временно заблокирована");
		if (!encoder.matches(in.password(), u.getPasswordHash())) {
			u.setFailedAttempts(u.getFailedAttempts() + 1);
			if (u.getFailedAttempts() >= 5) {
				u.setLockedUntil(Instant.now().plusSeconds(900));
				u.setFailedAttempts(0);
			}
			users.save(u);
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль");
		}
		u.setFailedAttempts(0);
		u.setLockedUntil(null);
		users.save(u);
		return issue(u);
	}
	private TokenResponse issue(AppUser u) {
		Set<String> roles = u.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toSet());
		String raw = UUID.randomUUID() + "." + UUID.randomUUID();
		RefreshSession s = new RefreshSession();
		s.setUser(u);
		s.setTokenHash(hash(raw));
		s.setExpiresAt(Instant.now().plusMillis(refreshMs));
		sessions.save(s);
		auditLogin(u);
		return new TokenResponse(jwt.accessToken(u.getId(), u.getUsername(), roles), raw, "Bearer",
				u.isTemporaryPassword(), roles);
	}
	@Transactional(noRollbackFor = ApiException.class)
	public TokenResponse refresh(String raw) {
    	if (raw == null || raw.isBlank()) {
        	throw new ApiException(
            	HttpStatus.UNAUTHORIZED,
                "Refresh-токен не указан"
        	);
    	}

    	RefreshSession session = sessions
        	.findByTokenHashAndRevokedFalse(hash(raw))
            .orElseThrow(() -> new ApiException(
            	HttpStatus.UNAUTHORIZED,
                "Refresh-токен недействителен"
            ));

    	Instant now = Instant.now();

    	if (!session.getExpiresAt().isAfter(now)) {
        	session.setRevoked(true);
        	sessions.save(session);

        	throw new ApiException(
            	HttpStatus.UNAUTHORIZED,
                "Refresh-токен истёк"
        	);
    	}

    	AppUser user = session.getUser();

    	if (!user.isActive()
        	|| (user.getLockedUntil() != null
            	&& user.getLockedUntil().isAfter(now))) {

        	session.setRevoked(true);
        	sessions.save(session);

        	throw new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Учётная запись отключена или заблокирована"
        	);
    	}

    	if (user.getRoles() == null || user.getRoles().isEmpty()) {
        	session.setRevoked(true);
        	sessions.save(session);

        	throw new ApiException(
                HttpStatus.FORBIDDEN,
                "У пользователя не назначена роль"
        	);
    	}
    	session.setRevoked(true);
    	sessions.save(session);

    	return issue(user);
	}

	public void logout(String raw) {
		if (raw == null || raw.isBlank()) {
    		return;
		}
		sessions.findByTokenHashAndRevokedFalse(hash(raw)).ifPresent(s -> {
			s.setRevoked(true);
			sessions.save(s);
		});
	}
	public UserDto me() {
		var d = ru.mirea.blood.security.CurrentUser.details();
		if (d == null)
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация");
		AppUser u = d.getUser();
		return new UserDto(u.getId(), u.getUsername(), u.getFullName(), u.isActive(), u.isTemporaryPassword(),
				u.getRoles().stream().map(Role::getName).collect(java.util.stream.Collectors.toSet()));
	}
	public void changePassword(String oldPassword, String newPassword) {
		var d = ru.mirea.blood.security.CurrentUser.details();
		if (d == null)
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация");
		if (oldPassword == null || oldPassword.isBlank()
				|| newPassword == null || newPassword.isBlank()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Введите текущий и новый пароль");
		}
		AppUser u = d.getUser();
		if (!encoder.matches(oldPassword, u.getPasswordHash()))
			throw new ApiException(HttpStatus.BAD_REQUEST, "Неверный текущий пароль");
		validateChangedPassword(newPassword);
		if (encoder.matches(newPassword, u.getPasswordHash())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Новый пароль должен отличаться от текущего");
		}
		u.setPasswordHash(encoder.encode(newPassword));
		u.setTemporaryPassword(false);
		users.save(u);
	}
	private void validateChangedPassword(String password) {
		if (password.length() < 10 || password.length() > 200
				|| !password.matches(".*[A-Z].*")
				|| !password.matches(".*[a-z].*")
				|| !password.matches(".*\\d.*")
				|| !password.matches(".*[^A-Za-z0-9\\s].*")) {
			throw new ApiException(
					HttpStatus.BAD_REQUEST,
					"Пароль должен содержать 10–200 символов, заглавную и строчную буквы, цифру и специальный символ");
		}
	}
	private void validatePassword(String p) {
		if (p == null || p.length() < 10 || p.length() > 200 || !p.matches(".*[A-Z].*") || !p.matches(".*[a-z].*")
				|| !p.matches(".*\\d.*"))
			throw new ApiException(HttpStatus.BAD_REQUEST,
					"Пароль должен содержать от 10 символов, буквы разного регистра и цифру");
	}
	private String hash(String v) {
		try {
			byte[] b = MessageDigest.getInstance("SHA-256").digest(v.getBytes(StandardCharsets.UTF_8));
			StringBuilder s = new StringBuilder();
			for (byte x : b)
				s.append(String.format("%02x", x));
			return s.toString();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}
	private void auditLogin(AppUser u) {
		AuditRecord r = new AuditRecord();
		r.setUserId(u.getId());
		r.setEventType("LOGIN");
		r.setEntityType("USER");
		r.setEntityUuid(u.getId());
		r.setDescription("Успешный вход");
		audit.save(r);
	}
}
