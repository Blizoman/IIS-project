package vut.iis.xpruzir00.sections.tournament

import org.springframework.web.bind.annotation.RestController

@RestController
class TournamentController(
	private val tournamentRepository: TournamentRepository,
) {
}
