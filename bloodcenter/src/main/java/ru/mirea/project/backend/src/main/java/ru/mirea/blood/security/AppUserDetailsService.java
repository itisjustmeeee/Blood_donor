package ru.mirea.blood.security;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import ru.mirea.blood.repository.UserRepository;
@Service
public class AppUserDetailsService implements UserDetailsService {
	private final UserRepository users;
	public AppUserDetailsService(UserRepository users) {
		this.users = users;
	}
	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		return new AppUserDetails(users.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден")));
	}
}
