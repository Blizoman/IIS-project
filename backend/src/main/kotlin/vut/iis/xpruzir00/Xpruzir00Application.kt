package vut.iis.xpruzir00

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class Xpruzir00Application

fun main(args: Array<String>) {
	runApplication<Xpruzir00Application>(*args)
	println("\n\tREADY :)\n")
	//TODO: Generovanie pavúka - chýba úplne. TournamentController.generateMatches (TournamentController.kt:62-67) je len TODO, vracia 501 NOT_IMPLEMENTED. Toto je jadro zadania ("spouští turnaj, generuje harmonogram turnaje") - treba naimplementovať žrebovanie 1. kola zo schválených participantov a generovanie ďalších kôl z víťazov.
	//TODO: Podmienky účasti na turnaji - chýbajú v modeli. Tournament.kt nemá polia typu max počet tímov/hráčov, min/max veľkosť tímu. Zadanie explicitne žiada "stanovuje podmínky, za jakých podmínek se mohou turnajů účastnit... počet týmů, počet hráčů týmu apod." - treba pridať a validovať pri registrácii participanta.
	//TODO: Určenie víťaza zápasu - nedotiahnuté. MatchController.updateState len nastaví stav zápasu, nič nepočíta z Point záznamov. Chýba logika, ktorá z bodov určí víťaza a posunie ho do ďalšieho kola (nadväzuje na bod 1).
	//TODO: Diskvalifikácia participanta - TODO. ParticipantController.kt:110 - komentár "disqualify -> change last match's points to be 3-0" nie je implementovaný.
	//TODO: Žiadna vstupná validácia. V celom sections/ nie je ani jedna @NotBlank/@Size/@Valid anotácia (overené grepom). Zadanie striktne vyžaduje ošetrenie vstupov ("Ošetření všech uživatelských vstupů tak, aby nebylo možno zadat nesmyslná nebo nekonzistentní data") - napr. startDate/endDate poradie, sport/nickname prázdny reťazec, dĺžky reťazcov nad rámec DB constraintu atď. Momentálne to padne až na DB constraint alebo vôbec.
	//TODO: Menšie TODO v kóde - TournamentController.kt:170 - getAllOngoing (filter podľa stavu, spomínané aj v ENDPOINTS ako "browse/filter state/date", momentálne getAll nič nefiltruje)
}
