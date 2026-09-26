package vut.iis.xpruzir00.sections.ping

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import vut.iis.xpruzir00.endpointsConfig.ApiUrls

@RestController
class PingController {
	@GetMapping(ApiUrls.Miscs.PING)
	fun ping() = "pong"
}
