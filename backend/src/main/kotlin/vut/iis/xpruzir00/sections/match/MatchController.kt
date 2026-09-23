package vut.iis.xpruzir00.sections.match

import org.springframework.web.bind.annotation.RestController

@RestController
class MatchController(
	private val matchRepository: MatchRepository,
) {
}
