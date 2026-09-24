package vut.iis.xpruzir00.sections.teammember

import jakarta.persistence.Column
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.MapsId
import jakarta.persistence.Table
import vut.iis.xpruzir00.sections.team.Team
import vut.iis.xpruzir00.sections.user.User
import java.time.LocalDateTime

@Entity
@Table(name = "team_member")
class TeamMember(
	@EmbeddedId
	val id: TeamMemberId = TeamMemberId(),
	
	@ManyToOne(optional = false)
	@MapsId("userId")
	@JoinColumn(name = "id_user")
	val user: User,
	
	@ManyToOne(optional = false)
	@MapsId("teamId")
	@JoinColumn(name = "id_team")
	val team: Team,
	
	@Column(nullable = false)
	var isLeader: Boolean = false,
	
	@Column(nullable = false)
	val joinedDate: LocalDateTime = LocalDateTime.now(),
	
	@Column(nullable = false)
	var isActive: Boolean = true,
)
