package vut.iis.xpruzir00

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class PingController {
	//TODO: add to ApiUrls?
	@GetMapping("/ping")
	fun ping() = "pong"
}
