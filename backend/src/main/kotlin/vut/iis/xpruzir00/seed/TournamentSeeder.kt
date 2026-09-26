package vut.iis.xpruzir00.seed

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.tournament.CreateTournamentRequest
import vut.iis.xpruzir00.sections.tournament.ParticipantType
import vut.iis.xpruzir00.sections.tournament.TournamentController
import vut.iis.xpruzir00.sections.tournament.TournamentResponse
import vut.iis.xpruzir00.sections.user.User
import java.time.LocalDateTime
import java.util.UUID

@Component
class TournamentSeeder(
	private val tournamentController: TournamentController,
) {
	fun create(
		creator: User,
		sport: String,
		participantType: ParticipantType,
		peopleInTeam: Int?,
		withDescription: Boolean,
		daysUntilStart: Long,
	): TournamentResponse {
		val start = LocalDateTime.now().plusDays(daysUntilStart)
		return tournamentController.create(
			authAs(creator.nickname),
			CreateTournamentRequest(
				title = SeedNames.tournamentTitles.random(seedRandom),
				sport = sport,
				description = if (withDescription) SeedNames.descriptions.random(seedRandom) else null,
				participantType = participantType,
				peopleInTeam = peopleInTeam,
				startDate = start,
				endDate = start.plusDays(3),
				prize = SeedNames.prizes.random(seedRandom),
			),
		)
	}

	fun approve(id: UUID) = tournamentController.approve(id)

	fun reject(id: UUID) = tournamentController.reject(id)

	fun start(
		creatorNickname: String,
		id: UUID,
	) = tournamentController.start(authAs(creatorNickname), id)
}
