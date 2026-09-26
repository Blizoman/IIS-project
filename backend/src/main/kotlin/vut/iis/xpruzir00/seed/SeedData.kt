package vut.iis.xpruzir00.seed

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import kotlin.random.Random

fun authAs(nickname: String): Authentication = UsernamePasswordAuthenticationToken(nickname, null)

val seedRandom = Random(42)

const val SEED_PASSWORD = "Password123"

/** 1x1 red PNG, used as placeholder team logo */
const val SEED_LOGO =
	"iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR42mP4z8AAAAMBAQD3A0FDAAAAAElFTkSuQmCC"

object SeedNames {
	val nicknames = listOf(
		"adam", "boris", "cyril", "dusan", "erik", "filip", "gabriel", "hugo", "ivan", "jakub",
		"karol", "lukas", "marek", "martin", "milan", "oliver", "patrik", "peter", "radovan",
		"richard", "robert", "samuel", "stefan", "tomas", "viktor", "matej", "dominik", "andrej",
		"marian", "stanislav", "jana", "lucia", "zuzana", "katarina", "michaela", "veronika",
		"natalia", "simona", "monika", "barbora", "eva", "alena", "silvia", "daniela", "kristina",
	)
	
	val teamNameParts = listOf(
		"Sokoli", "Draci", "Tigri", "Vlci", "Orly", "Blesky", "Komety", "Rytieri", "Pirati",
		"Kobry", "Pumy", "Levi", "Medvede", "Jastrabi", "Srsne", "Kohuti", "Bizoni", "Rysovia",
		"Antilopy", "Krakeny", "Jaguare", "Vlkolaci", "Berserkri", "Gladiatori", "Titani",
		"Legenda", "Bojovnici", "Vikingovia", "Panteri", "Kondori",
	)
	
	val tournamentTitles = listOf(
		"Jarny pohar", "Mestska liga", "Vikendovy turnaj", "Otvorene majstrovstva",
		"Firemny turnaj", "Nocny turnaj", "Amaterska liga", "Profi liga 2026", "Studentsky cup",
		"Veteran cup", "Charitativny turnaj", "Klubovy turnaj", "Okresny pohar", "Krajsky pohar",
		"Slovensky pohar", "Letny turnaj", "Zimny pohar", "Turnaj priatelov", "Rodinny turnaj",
		"Turnaj legiend",
	)
	
	val descriptions = listOf(
		"Registracia na mieste aj online, vitane su vsetky vekove kategorie.",
		"Riadi sa systemom pavuk, viezt postupuje az do finale.",
		"Turnaj je sucastou celorocnej ligy, body sa pocitaju do celkoveho poradia.",
		"Prosime prist aspon 15 minut pred zaciatkom kvoli prezentacii.",
		"Startovne sa plati na mieste, presna suma bude upresnena organizatorom.",
		"Podujatie sa kona pri kazdom pocasi, sledujte prosim aktualizacie.",
	)
	
	val prizes = listOf(
		"50 EUR", "100 EUR", "200 EUR", "500 EUR", "1000 EUR", "Pohar a diplom", "Medaila",
		"Vecne ceny", "Sud piva", "Trofej",
	)
	
	val sports = listOf("šach", "šípky", "futbal", "hokej", "pitie piva")
}
