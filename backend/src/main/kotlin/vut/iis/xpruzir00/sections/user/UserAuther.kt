package vut.iis.xpruzir00.sections.user

import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service
import org.springframework.security.core.userdetails.User as SpringUser

@Service
class UserAuther(
	private val userRepository: UserRepository,
) : UserDetailsService {
	override fun loadUserByUsername(username: String): UserDetails {
		val user = userRepository.findByNickname(username)
			?: throw UsernameNotFoundException("No user with nick '$username'")

		return SpringUser.builder()
			.username(user.nickname)
			.password(user.password)
			.disabled(!user.isActive)
			.roles(if (user.isAdmin) "ADMIN" else "USER")
			.build()
	}
}
