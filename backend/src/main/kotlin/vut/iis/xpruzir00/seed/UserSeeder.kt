package vut.iis.xpruzir00.seed

import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.sections.user.UserRepository
import vut.iis.xpruzir00.security.getHashFrom
import java.time.LocalDateTime

@Component
class UserSeeder(
	private val userRepository: UserRepository,
	private val passwordEncoder: PasswordEncoder,
) {
	/** Saves seeded users and returns only those used in teams and tournaments, [LONER_COUNT] more are left out */
	fun run(): List<User> {
		val hashedPassword = passwordEncoder.getHashFrom(SEED_PASSWORD)
		val shuffledNicknames = SeedNames.nicknames.shuffled(seedRandom)
		val nicknames = shuffledNicknames.take(35)
		
		userRepository.saveAll(
			shuffledNicknames.drop(35).take(LONER_COUNT).map { nickname ->
				User(nickname = nickname, password = hashedPassword, dateOfBirth = randomBirthDate())
			},
		)
		val adminNicknames = nicknames.take(5).toSet()
		val inactiveNicknames = nicknames.shuffled(seedRandom).take(3).toSet()
		
		val users = nicknames.map { nickname ->
			User(
				nickname = nickname,
				password = hashedPassword,
				dateOfBirth = randomBirthDate(),
				isAdmin = nickname in adminNicknames,
				isActive = nickname !in inactiveNicknames,
			)
		}
		
		return userRepository.saveAll(users)
	}
	
	private fun randomBirthDate(): LocalDateTime = LocalDateTime.of(
		/* year = */
		seedRandom.nextInt(1956, 2008),
		/* month = */
		seedRandom.nextInt(1, 13),
		/* dayOfMonth = */
		seedRandom.nextInt(1, 28),
		/* hour = */
		0,
		/* minute = */
		0,
	)
	
	private companion object {
		const val LONER_COUNT = 20
	}
}
