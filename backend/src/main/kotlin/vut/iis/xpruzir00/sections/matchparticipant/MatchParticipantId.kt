package vut.iis.xpruzir00.sections.matchparticipant

import jakarta.persistence.Embeddable
import java.io.Serializable
import java.util.UUID

@Embeddable
data class MatchParticipantId(
	var matchId: UUID? = null,
	var participantId: UUID? = null,
) : Serializable
