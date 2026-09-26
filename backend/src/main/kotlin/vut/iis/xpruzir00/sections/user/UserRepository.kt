package vut.iis.xpruzir00.sections.user

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserRepository : JpaRepository<User, UUID> {
	fun findByNickname(nickname: String): User?
}
