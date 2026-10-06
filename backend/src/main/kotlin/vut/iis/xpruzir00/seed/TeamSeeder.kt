package vut.iis.xpruzir00.seed

import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.team.Team
import vut.iis.xpruzir00.sections.team.TeamController
import vut.iis.xpruzir00.sections.team.TeamRepository
import vut.iis.xpruzir00.sections.team.UpdateNameRequest
import vut.iis.xpruzir00.sections.teammember.AddTeamMemberRequest
import vut.iis.xpruzir00.sections.teammember.TeamMemberController
import vut.iis.xpruzir00.sections.user.User

@Component
class TeamSeeder(
	private val teamController: TeamController,
	private val teamMemberController: TeamMemberController,
	private val teamRepository: TeamRepository,
) {
	private val names = teamNameSequence()

	/** Creates team lead by [members] first entry, rest joining as regular members */
	fun createTeam(
		members: List<User>,
		isActive: Boolean = true,
	): Team {
		val leader = members.first()
		val created = teamController.create(auth = authAs(leader.nickname))
		if (seedRandom.nextDouble() < RENAMED_RATIO) {
			teamController.updateName(
				auth = authAs(leader.nickname),
				id = created.id,
				request = UpdateNameRequest(name = names.next()),
			)
		}

		members.drop(1).forEach { member ->
			teamMemberController.add(
				auth = authAs(leader.nickname),
				teamId = created.id,
				request = AddTeamMemberRequest(userId = member.id!!),
			)
		}

		val team = teamRepository.findById(created.id).get()
		if (!isActive) {
			team.isActive = false
			teamRepository.save(team)
		}
		return team
	}

	private fun teamNameSequence(): Iterator<String> = iterator {
		var suffix = 1
		while (true) {
			for (part in SeedNames.teamNameParts) yield("$part$suffix")
			suffix++
		}
	}

	private companion object {
		const val RENAMED_RATIO = 0.9
	}
}
