package vut.iis.xpruzir00.sections.user

import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls
import vut.iis.xpruzir00.security.orNotFound
import java.util.UUID

@RestController
class UserAsAdminController(
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.UserAsAdmin.GET_ALL)
	fun getAll(): List<UserResponse> = userRepository.findAll().map { it.toResponse() }
	
	@PutMapping(ApiUrls.UserAsAdmin.ACTIVATE)
	fun activate(@PathVariable id: UUID) = setUserActive(id, true)

	@PutMapping(ApiUrls.UserAsAdmin.DEACTIVATE)
	fun deactivate(@PathVariable id: UUID) = setUserActive(id, false)

	@PutMapping(ApiUrls.UserAsAdmin.MAKE_ADMIN)
	fun makeAdmin(
		auth: Authentication,
		@PathVariable id: UUID,
	) = setAdmin(auth, id, true)

	@PutMapping(ApiUrls.UserAsAdmin.REMOVE_ADMIN)
	fun removeAdmin(
		auth: Authentication,
		@PathVariable id: UUID,
	) = setAdmin(auth, id, false)
	
	private fun setUserActive(
		id: UUID,
		isActive: Boolean,
	) {
		val user = userRepository.findById(id).orNotFound()

		user.isActive = isActive
		userRepository.save(user)
	}

	private fun setAdmin(
		auth: Authentication,
		id: UUID,
		isAdmin: Boolean,
	) {
		val user = userRepository.findById(id).orNotFound()
		if (user.nickname == auth.name) throw AccessDeniedException("Cannot change own admin status")

		user.isAdmin = isAdmin
		userRepository.save(user)
	}
}
