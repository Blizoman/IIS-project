package vut.iis.xpruzir00.sections.matchparticipant

import org.springframework.web.bind.annotation.RestController

@RestController
class MatchParticipantController(
	private val matchParticipantRepository: MatchParticipantRepository,
) {
}
