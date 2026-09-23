package vut.iis.xpruzir00.sections.teammember

import jakarta.persistence.Embeddable
import java.io.Serializable
import java.util.UUID

@Embeddable
data class TeamMemberId(
	var userId: UUID? = null,
	var teamId: UUID? = null,
) : Serializable
