package vut.iis.xpruzir00.sections.user

import org.springframework.web.bind.annotation.RestController

@RestController
class UserController(
	private val userRepository: UserRepository,
) {
}
