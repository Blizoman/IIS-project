package vut.iis.xpruzir00.sections.participant

import org.springframework.web.bind.annotation.RestController

@RestController
class ParticipantController(
	private val participantRepository: ParticipantRepository,
) {
}
