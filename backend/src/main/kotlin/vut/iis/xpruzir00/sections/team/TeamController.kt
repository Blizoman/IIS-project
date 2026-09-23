package vut.iis.xpruzir00.sections.team

import org.springframework.web.bind.annotation.RestController

@RestController
class TeamController(
	private val teamRepository: TeamRepository,
) {
}
