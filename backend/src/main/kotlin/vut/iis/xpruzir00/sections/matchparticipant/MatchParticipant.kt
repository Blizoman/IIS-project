package vut.iis.xpruzir00.sections.matchparticipant

import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.MapsId
import jakarta.persistence.Table
import vut.iis.xpruzir00.sections.match.Match
import vut.iis.xpruzir00.sections.participant.Participant

@Entity
@Table(name = "match_participant")
class MatchParticipant(
	@EmbeddedId
	val id: MatchParticipantId = MatchParticipantId(),
	
	@ManyToOne(optional = false)
	@MapsId("matchId")
	@JoinColumn(name = "id_match")
	val match: Match,
	
	@ManyToOne(optional = false)
	@MapsId("participantId")
	@JoinColumn(name = "id_participant")
	val participant: Participant,
)
