package vut.iis.xpruzir00.sections.user

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.config.ApiUrls
import java.util.UUID

@RestController
class UserAsAdminController(
	private val userRepository: UserRepository,
) {
	@GetMapping(ApiUrls.UserAsAdmin.GET_ALL)
	fun getAll(): List<UserResponse> = userRepository.findAll().map { it.toResponse() }

	@PutMapping(ApiUrls.UserAsAdmin.ACTIVATE)
	fun activate(@PathVariable id: UUID): ResponseEntity<Unit> = setActive(id, true)

	@PutMapping(ApiUrls.UserAsAdmin.DEACTIVATE)
	fun deactivate(@PathVariable id: UUID): ResponseEntity<Unit> = setActive(id, false)

	@PutMapping(ApiUrls.UserAsAdmin.MAKE_ADMIN)
	fun makeAdmin(@PathVariable id: UUID): ResponseEntity<Unit> = setAdmin(id, true)

	@PutMapping(ApiUrls.UserAsAdmin.REMOVE_ADMIN)
	fun removeAdmin(@PathVariable id: UUID): ResponseEntity<Unit> = setAdmin(id, false)

	private fun setActive(
		id: UUID,
		isActive: Boolean,
	): ResponseEntity<Unit> {
		val user = userRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()

		user.isActive = isActive
		userRepository.save(user)

		return ResponseEntity.ok().build()
	}

	private fun setAdmin(
		id: UUID,
		isAdmin: Boolean,
	): ResponseEntity<Unit> {
		val user = userRepository.findById(id).orElse(null)
			?: return ResponseEntity.notFound().build()

		user.isAdmin = isAdmin
		userRepository.save(user)

		return ResponseEntity.ok().build()
	}
}
