package vut.iis.xpruzir00.seed

import org.springframework.boot.CommandLineRunner
import org.springframework.stereotype.Component
import vut.iis.xpruzir00.sections.participant.ParticipantRepository
import vut.iis.xpruzir00.sections.participant.ParticipantResponse
import vut.iis.xpruzir00.sections.teammember.TeamMemberRepository
import vut.iis.xpruzir00.sections.tournament.ParticipantType
import vut.iis.xpruzir00.sections.tournament.TournamentRepository
import vut.iis.xpruzir00.sections.user.User
import vut.iis.xpruzir00.sections.user.UserRepository
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.log2

/** Every meaningful lifecycle stage seeded tournament can be left in */
private enum class Progress {
	STAYS_PENDING,
	REJECTED,
	APPROVED_NOT_STARTED,
	FRESHLY_STARTED,
	ONGOING_EARLY,
	ONGOING_LATE,
	FINISHED,
}

@Component
class SeedRunner(
	private val userSeeder: UserSeeder,
	private val teamSeeder: TeamSeeder,
	private val tournamentSeeder: TournamentSeeder,
	private val participantSeeder: ParticipantSeeder,
	private val matchSeeder: MatchSeeder,
	private val userRepository: UserRepository,
	private val tournamentRepository: TournamentRepository,
	private val teamMemberRepository: TeamMemberRepository,
	private val participantRepository: ParticipantRepository,
) : CommandLineRunner {
	/** Full 2..16 spread so bracket generation hits every bye pattern, not just powers of 2 */
	private val participantCounts = (2..16).toList()
	private val teamSizes = listOf(2, 3, 4, 5, 6, 8)
	private var teamsCreated = 0
	
	override fun run(vararg args: String) {
		val users = userSeeder.run()
		
		repeat(60) { i -> seedTournament(i, users) }
		
		repeat(15) { i ->
			val members = users.shuffled(seedRandom).take(teamSizes.random(seedRandom))
			teamSeeder.createTeam(members, isActive = i % 6 != 0)
			teamsCreated++
		}
		
		println("\n\tSeed done: ${users.size} users, $teamsCreated teams, 60 tournaments")
		printExampleLogins()
	}
	
	/** Prints one admin, tournament creator, team leader and user without team or tournament */
	private fun printExampleLogins() {
		val admin = userRepository.findAll().first { it.isAdmin }
		val creator = tournamentRepository.findAll().first().creator
		val leader = teamMemberRepository.findAll().first { it.isLeader }.user
		val teamUserIds = teamMemberRepository.findAll().map { it.user.id }.toSet()
		val unregistered = userRepository.findAll().first {
			it.id !in teamUserIds && participantRepository.findByUserId(it.id!!).isEmpty()
		}
		
		println()
		println("\tLogin with password `$SEED_PASSWORD` as:")
		println("\t- admin: ${admin.nickname}")
		println("\t- tournament creator: ${creator.nickname}")
		println("\t- team leader: ${leader.nickname}")
		println("\t- no team or tournament: ${unregistered.nickname}")
	}
	
	private fun seedTournament(
		i: Int,
		users: List<User>,
	) {
		val progress = Progress.entries[i % Progress.entries.size]
		val participantType = if (i % 2 == 0) ParticipantType.SOLO else ParticipantType.TEAM
		val sport = SeedNames.sports[i % SeedNames.sports.size]
		val creator = users.random(seedRandom)
		
		val needsStart = progress == Progress.FRESHLY_STARTED ||
			progress == Progress.ONGOING_EARLY ||
			progress == Progress.ONGOING_LATE ||
			progress == Progress.FINISHED
		val minCount =
			if (progress == Progress.ONGOING_EARLY || progress == Progress.ONGOING_LATE) 4 else 2
		val peopleInTeam =
			if (participantType == ParticipantType.TEAM) teamSizes[i % teamSizes.size] else null
		val extraParticipants = if (i % 3 == 0) 2 else 0
		val possibleCounts = participantCounts.filter {
			it >= minCount &&
				(!needsStart || it % 2 == 0) &&
				(it + extraParticipants) * (peopleInTeam ?: 1) <= users.size
		}
		val approvedCount = possibleCounts[i % possibleCounts.size]
		
		val tournament = tournamentSeeder.create(
			creator = creator,
			sport = sport,
			participantType = participantType,
			peopleInTeam = peopleInTeam,
			withDescription = i % 2 == 0,
			daysUntilStart = seedRandom.nextLong(2, 10),
		)
		
		when (progress) {
			Progress.STAYS_PENDING -> Unit
			Progress.REJECTED -> tournamentSeeder.reject(tournament.id)
			else -> tournamentSeeder.approve(tournament.id)
		}
		
		val participants = registerParticipants(
			tournamentId = tournament.id,
			participantType = participantType,
			peopleInTeam = peopleInTeam,
			totalCount = approvedCount + extraParticipants,
			users = users,
		)
		
		participants.take(approvedCount)
			.forEach { participantSeeder.approve(creator.nickname, it.id) }
		participants.drop(approvedCount).forEachIndexed { idx, p ->
			if (idx == 0) participantSeeder.reject(creator.nickname, p.id)
			// any further extra is left PENDING on purpose
		}
		
		val approved = participants.take(approvedCount)
		when (progress) {
			Progress.FRESHLY_STARTED -> tournamentSeeder.start(creator.nickname, tournament.id)
			
			Progress.ONGOING_EARLY -> {
				tournamentSeeder.start(creator.nickname, tournament.id)
				matchSeeder.playPartially(tournament.id, creator.nickname, wavesToFinish = 1)
			}
			
			Progress.ONGOING_LATE -> {
				tournamentSeeder.start(creator.nickname, tournament.id)
				val rounds = ceil(log2(approvedCount.toDouble())).toInt()
				matchSeeder.playPartially(
					tournament.id,
					creator.nickname,
					wavesToFinish = (rounds - 1).coerceAtLeast(1),
				)
			}
			
			Progress.FINISHED -> {
				tournamentSeeder.start(creator.nickname, tournament.id)
				val disqualifyTarget =
					if (i % 4 == 0 && approved.size > 2) {
						matchSeeder.findDisqualifiable(approved.map { it.id })
					} else null
				
				if (disqualifyTarget != null)
					participantSeeder.disqualify(creator.nickname, disqualifyTarget)
				
				matchSeeder.playToCompletion(tournament.id, creator.nickname)
			}
			
			else -> Unit
		}
	}
	
	private fun registerParticipants(
		tournamentId: UUID,
		participantType: ParticipantType,
		peopleInTeam: Int?,
		totalCount: Int,
		users: List<User>,
	): List<ParticipantResponse> = if (participantType == ParticipantType.SOLO) {
		users.shuffled(seedRandom).take(totalCount)
			.map { participantSeeder.registerSolo(tournamentId, it) }
	} else {
		users.shuffled(seedRandom).chunked(peopleInTeam!!).take(totalCount).map { members ->
			val team = teamSeeder.createTeam(members)
			teamsCreated++
			participantSeeder.registerTeam(tournamentId, team, members.first())
		}
	}
}
