package vut.iis.xpruzir00.sections.user

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.getHashFrom

@RestController
class UserController(
	private val userRepository: UserRepository,
	private val passwordEncoder: PasswordEncoder,
) {
	@PostMapping(ApiUrls.User.REGISTER)
	fun register(
		@RequestBody request: RegisterRequest,
	): ResponseEntity<Unit> {
		val user = User(
			nickname = request.nickname,
			dateOfBirth = request.dateOfBirth,
			password = passwordEncoder.getHashFrom(request.password),
		)
		
		return try {
			userRepository.save(user)
			ResponseEntity.ok().build()
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}
}
