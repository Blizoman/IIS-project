package vut.iis.xpruzir00.sections.user

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import vut.iis.xpruzir00.config.getHashFrom
import java.util.UUID

@RestController
class UserController(
	private val userRepository: UserRepository,
	private val passwordEncoder: PasswordEncoder,
	private val authController: AuthController,
	private val userAuther: UserAuther,
	private val securityContextRepository: SecurityContextRepository,
) {
	@PostMapping(ApiUrls.User.REGISTER)
	fun register(
		@RequestBody request: RegisterUserRequest,
		httpRequest: HttpServletRequest,
		httpResponse: HttpServletResponse,
	): ResponseEntity<Unit> {
		val user = User(
			nickname = request.nickname,
			dateOfBirth = request.dateOfBirth,
			password = passwordEncoder.getHashFrom(request.password),
		)
		
		return try {
			userRepository.save(user)
			authController.login(
				request = LoginRequest(request.nickname, request.password),
				httpRequest = httpRequest,
				httpResponse = httpResponse,
			)
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}
	
	@GetMapping(ApiUrls.User.ME)
	fun me(auth: Authentication): UserResponse =
		userRepository.findByNickname(auth.name)!!.toResponse()
	
	@GetMapping(ApiUrls.User.GET_BY_ID)
	fun getById(@PathVariable id: UUID): ResponseEntity<UserResponse> {
		val user = userRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()
		
		return ResponseEntity.ok(user.toResponse())
	}
	
	@PutMapping(ApiUrls.User.NICKNAME)
	fun updateNickname(
		auth: Authentication,
		@RequestBody request: UpdateNicknameRequest,
		httpRequest: HttpServletRequest,
		httpResponse: HttpServletResponse,
	): ResponseEntity<Unit> {
		val user = userRepository.findByNickname(auth.name)!!
		user.nickname = request.nickname
		
		return try {
			userRepository.save(user)
			
			val newAuth = UsernamePasswordAuthenticationToken(
				userAuther.loadUserByUsername(user.nickname), null, auth.authorities,
			)
			val context = SecurityContextHolder.createEmptyContext()
			context.authentication = newAuth
			SecurityContextHolder.setContext(context)
			securityContextRepository.saveContext(context, httpRequest, httpResponse)

			ResponseEntity.ok().build()
		} catch (_: DataIntegrityViolationException) {
			ResponseEntity.status(HttpStatus.CONFLICT).build()
		}
	}
	
	@PutMapping(ApiUrls.User.PASSWORD)
	fun updatePassword(
		auth: Authentication,
		@RequestBody request: UpdatePasswordRequest,
	): ResponseEntity<Unit> {
		val user = userRepository.findByNickname(auth.name)!!
		if (!passwordEncoder.matches(request.oldPassword, user.password))
			throw AccessDeniedException("Incorrect current password")
		
		user.password = passwordEncoder.getHashFrom(request.password)
		userRepository.save(user)
		
		return ResponseEntity.ok().build()
	}
}
