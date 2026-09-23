package vut.iis.xpruzir00.sections.user

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.DisabledException
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.AuthenticationException
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.web.context.SecurityContextRepository
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls

@RestController
class AuthController(
	private val authenticationManager: AuthenticationManager,
	private val securityContextRepository: SecurityContextRepository,
) {
	@PostMapping(ApiUrls.User.LOGIN)
	fun login(
		@RequestBody request: LoginRequest,
		httpRequest: HttpServletRequest,
		httpResponse: HttpServletResponse,
	): ResponseEntity<Unit> {
		val authResult =
			try {
				authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken(request.nickname, request.password),
				)
			} catch (_: DisabledException) {
				return ResponseEntity.status(HttpStatus.FORBIDDEN).build()
			} catch (_: AuthenticationException) {
				return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
			}
		
		val context = SecurityContextHolder.createEmptyContext()
		context.authentication = authResult
		SecurityContextHolder.setContext(context)
		securityContextRepository.saveContext(context, httpRequest, httpResponse)
		
		return ResponseEntity.ok().build()
	}
}

data class LoginRequest(
	val nickname: String,
	val password: String,
)
