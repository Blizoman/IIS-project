package vut.iis.xpruzir00.sections.teammember

import org.springframework.web.bind.annotation.RestController

@RestController
class TeamMemberController(
	private val teamMemberRepository: TeamMemberRepository,
) {
}
