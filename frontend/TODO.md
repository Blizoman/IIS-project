# FE TODO / report log

Ako to funguje: po kazdom promptne sem pridam sekciu s tym, co som spravil,
aky assumption/rozhodnutie som spravil a co potrebujem od teba (napr. icony).
Ty sem napis feedback (co sedi / co prerobit) predtym nez mi dashes dalsi
prompt, nech nadvazujem presne na to.

---

## Rychla mapa - kde co upravit

Toto je trvala sekcia (aktualizujem ju, ked pribudnu nove subory), nie
changelog - pouzi ju ked chces nieco rucne prepisat sam.

| Chcem upravit... | Subor |
| --- | --- |
| Farby (pozadie, navbar, primary/gold, LIVE/RECENT/FUTURE farby, text) | `src/style.css` - blok `:root { ... }` na zaciatku suboru |
| Font | `src/style.css` - `--font-sans` v tom istom `:root` bloku |
| Zakladny reset (box-sizing, margin) | `src/style.css` (rovnaky subor, len nizsie pod `:root` blokom) |
| Vyska/farba horneho navbaru, sirka/padding tabov, ako vyzera "zamacknuta" zalozka | `src/components/NavBar.vue` - `<style scoped>` (triedy `.navbar`, `.navbar__tab--active`) |
| Zoznam tabov v navbare (Domov/Turnaje/...) | `src/data/nav.ts` |
| Sirka panelov, medzery medzi nimi, okraje od kraja obrazovky (teraz 100px z bokov) | `src/components/HomePage.vue` - `<style scoped>` trieda `.home__panels` |
| Ktore stlpce/data sa zobrazuju v ktorom paneli (Zapasy vs Turnaje) | `src/components/HomePage.vue` - `<template>`, sloty `#head` a `#row` pre kazdy `<ListPanel>` |
| Vyska LIVE/RECENT/FUTURE prepinacej listy, farba/padding riadkov tabulky, "see more" | `src/components/ListPanel.vue` - `<style scoped>` (spolocne pre oba panely, lebo je to jeden znovupouzity komponent) |
| Mock data zapasov (kolko live/recent/future, timy, casy) | `src/data/mockMatches.ts` |
| Mock data turnajov (sporty, ceny, datumy) | `src/data/mockTournaments.ts` |
| Nadpis panelu ("Hot Matches"/"Hot Tournaments"), kolko riadkov (teraz 20) | `src/components/HomePage.vue` - prop `title` na `<ListPanel>`; pocet riadkov je `MAX_ROWS` v `src/components/ListPanel.vue` |
| Ako sa raduju zapasy/turnaje v LIVE/RECENT/FUTURE | `src/data/filters.ts` - funkcia `compareByStartDate` (spolocna pre vsetky entity) |

---

## 2026-10-06 - AddButton zelena cez spolocnu premennu + Teams Status stlpec/filter

### Co bolo spravene
- `src/style.css` - pridana `--color-green` (+ `--color-green-text`) do `:root`
  theme configu. `--color-recent` uz len referencuje `--color-green` namiesto
  vlastnej duplicitnej hex hodnoty. `src/components/AddButton.vue` - "+"
  tlacidlo pouziva `--color-green`/`--color-green-text` namiesto
  `--color-primary`, takze je zelene vsade (Teams aj Tournaments pouzivaju ten
  isty komponent) a je to jedna zdielana premenna, nie zahardcodovana farba.
- `src/screens/TeamsPage.vue` - novy stlpec "Status" v tabulke (Active/
  Inactive; Active = normalna textova farba `--color-text` podla tvojho
  feedbacku, Inactive = `--color-live` cervena), + 2 `PillButton`
  ("Active"/"Inactive") vedla Date/Name sort tlacidiel na filtrovanie (rovnaky
  vzor ako Solo/Team toggle na TournamentsPage, aspon jeden musi zostat
  zapnuty). `src/data/teamFilter.ts` - prida `statuses: TeamStatus[]` do
  filter state. `src/data/teams.ts` - `TeamRow.isActive` mapovane z uz
  existujuceho `TeamResponse.isActive`.

### Dolezite - BACKEND SOM NEMENIL (ani teraz nic nemenim)
- Skusal som si pri oprave dvoch bugov (Inactive hned po loade nic nezobrazil;
  pager sa dal preklikavat cez vsetky stranky, aj ked by filtrovanych teamov
  malo byt len par) najprv pridat/zmenit `TeamController.getAll` (parameter
  `getOnlyActive` -> `isActive` s tromi stavmi all/active/inactive), aby
  filter fungoval poriadne cez API. Na tvoju poziadavku som to **vratil spat**
  (`git checkout` na `TeamController.kt`) - BE je teraz presne v stave ako
  pred touto session, bez diffu (over: `git status`/`git diff -- backend`).
- Oba bugy su teraz opravene **len na FE**, bez volania nijakeho "len
  inactive" endpointu (ten na BE neexistuje): `TeamsPage.vue` pri mounte
  nacita **vsetky** teamy (loopuje existujuce `getTeamsPage(page)` - ten istý
  `getAll` bez filter parametrov ako predtym - kym `hasMore` nie je `false`),
  a filtrovanie podla statusu aj podla search robi uz len nad kompletne
  nacitanym zoznamom v pamati (`filteredTeams` v `TeamsPage.vue`). Teda nic
  volane navyse na BE, len "stiahni vsetko, filtruj v JS".
- **Toto je docasny hack, nie cielovy stav** - nacitat celu tabulku do
  prehliadaca nie je riesenie na produkciu/vacsi dataset, len obislo to, ze
  BE nema ako filtrovat "len inactive". Poriadny postup (BE prida
  `isActive`/ekvivalent tristate parameter na `Team/getAll`, FE sa vrati na
  lazy paging per-status) je rozpisany v `PLAN.md` v korenovom adresari
  projektu, bod 1.
- Over: `npx vue-tsc --noEmit` bez chyb (FE), `./gradlew compileKotlin`
  bez chyb (BE, nezmenene). Ziadny commit, ziadny push - commitujes si to ty.

### Tvoj feedback (vyplň pred dalsim promptom)
- [ ]

---

## 2026-09-27 - vyssi panel (20 riadkov), nadpis nad prepinacom, see-more dole

### Co bolo zle a co som opravil
- **"see more" bolo v strede panelu** - dovod: `.home__panels` je grid a
  jediny riadok sa natiahne (`align-content` default) na celu vysku
  `<main>`, takze panel bol vyssi ako jeho obsah a "see more" viselo
  hned pod tabulkou, nie na spodku boxu. Oprava: `.panel__see-more` ma
  teraz `margin-top: auto` (panel je uz `display:flex; flex-direction:
  column`), takze sa vzdy pritlaci uplne dole, nech je panel akokolvek
  vysoky - subor `src/components/ListPanel.vue`.
- **15 riadkov -> 20** - `MAX_ROWS` v `ListPanel.vue` zmenene na 20, aby to
  sedelo s paging po 20 na backende. S vacsim poctom riadkov aj ta
  "prazdna diera" nad see-more prirodzene zmizla, plus je tam este ten
  `margin-top: auto` fix pre istotu.
- **Nadpis nad LIVE/RECENT/FUTURE prepinacom** - pridany `title` prop do
  `ListPanel.vue` (nadpis `<h2 class="panel__title">`), na homepage
  nastaveny na "Hot Matches" a "Hot Tournaments" (nazov je len navrh -
  je to len string prop, prepis v `HomePage.vue` ak chces ine meno).
  "Hot" som pouzil zamerne - homepage ukazuje len top 20 najcerstvejsich,
  zatial co buduca samostatna stranka Matches/Tournaments (viz nizsie)
  bude ukazovat uplny zoznam so strankovanim, tak by nemala byt "Hot".
- **Zjednotene radenie** - LIVE aj RECENT aj FUTURE sa teraz radia vzdy
  podla `startDate` (LIVE/FUTURE vzostupne = najblizsi zaciatok prvy,
  RECENT zostupne = najnovsie zacaty prvy), presne ako si popisal. Predtym
  RECENT radilo podla `endDate`, co uz nikde nepouzivam na radenie (len
  na zobrazenie datumu turnaja). Spolocna funkcia `compareByStartDate` je
  v `src/data/filters.ts`, pouzivaju ju oba panely - odpadli
  `compareMatch`/`compareTournament` z `HomePage.vue`.

### Poznamka - nevymazal som, len upozornujem
- V `src/data/nav.ts` mas label `'Turnaments'` (asi preklep, myslel si
  "Tournaments"?) - nechavam ako je, powedz ci to prepisat.

### Zapisujem si na neskor (nerobil som teraz, len poznamka k tvojmu planu)
- Ked sa klikne v navbare rovno na "Tournaments"/"Matches", ma sa otvorit
  **cela nova stranka** (nie homepage), tiez s `NavBar.vue` hore, ale uz
  **len jedna tabulka** (Tournaments alebo Matches), rozdelenie stranky
  cca 20-30 % zlava filter (spravime neskor, este nie teraz) + 60-70 %
  sprava detailnejsia tabulka s viac informaciami ako na homepage.
  Potrebuje to routing (Vue Router este nie je v projekte) - ozvi sa ked
  na to bude cas, zatial nav taby okrem "profile" nic nerobia
  (`console.log` v `handleSeeMore`/`@navigate`).
- Overene: `vue-tsc -b --noEmit` bez chyb, `npm run dev` renderuje.

### Tvoj feedback
- [ ]

---

## 2026-09-26 (2) - oprava podla feedbacku: 2 rozne panely, medzery, mapa suborov

### Co bolo zle a co som opravil
- **Vratene ikonky** - `hero.png`, `vite.svg`, `vue.svg`, `public/icons.svg`
  su spat (`git checkout`), nemazal som ich uz znova. `HelloWorld.vue`
  ostava zmazany, kedze to bol len demo komponent co ich pouzival, nie
  samotna ikonka - ak ho chces tiez vratit, povedz.
- **Panely uz nie su 2x to iste** - teraz je lavy panel **Zapasy** a pravy
  **Turnaje**, kazdy so svojim vlastnym LIVE/RECENT/FUTURE prepinacom a
  inymi stlpcami (zapasy: Time/Date/Match/Tournament, turnaje:
  Sport/Name/Dates/Prize).
  - Aby sa kod nezdvojoval, spolocna logika (prepinac, orezanie na 15
    riadkov, padding prazdnymi riadkami, "see more") je teraz v jednom
    znovupouzitelnom `src/components/ListPanel.vue`, ktory berie data +
    2 funkcie (`classify`, `compare`) a HomePage mu cez sloty povie, ake
    stlpce ma vykreslit. Pribudol `src/data/mockTournaments.ts` a
    `src/data/filters.ts` (spolocny typ `ListFilter`).
- **Medzery po stranach** - `.home__panels` v `HomePage.vue` ma teraz
  `padding: 32px 100px` (~100px z bokov, na mobile/uzsich oknach sa zuzi na
  24px), panely uz nie su natiahnute od kraja po kraj.
- Pridana **"Rychla mapa"** sekcia vyssie v tomto subore.
- Overene znova: `vue-tsc -b --noEmit` bez chyb, `npm run dev` renderuje.

### Rozhodnutia / predpoklady
- Turnaje nemaju v ENDPOINTS.md ziadny LIVE/RECENT/FUTURE stav (len
  `startDate`/`endDate`/`approvedState`), takze v mocku je zatial
  natvrdo priradeny filter ku kazdemu riadku (rovnaky trik ako pri
  zapasoch). Ked napojime API, bude sa to musiet odvodit z datumov voci
  aktualnemu casu - poznamenane priamo v `mockTournaments.ts`.

### Potrebujem od teba
- Icony (search, profil) - pises ze idu, super, dovtedy su tam emoji
  placeholdery v `NavBar.vue`.

### Tvoj feedback (vyplň pred dalsim promptom)
- [ ]

---

## 2026-09-26 - Homepage + farebny theme config

### Co je hotove
- `src/App.vue` - obsahuje THEME CONFIG blok (`:root` CSS premenne): farby
  (`--color-bg`, `--color-surface`, `--color-nav-*`, `--color-primary`,
  `--color-live/recent/future`, `--color-text*`, `--color-border`) a fonty
  (`--font-sans`). Menit farby = menit len tieto premenne, nic ine sa
  prepisovat nemusi. Kludne si tam daj/preprav svoje hodnoty.
- `src/style.css` - orezane len na reset (box-sizing, margin), ziadne farby
  tam uz nie su (tie su v App.vue).
- `src/components/HomePage.vue` - hlavna obrazovka: navbar hore + 2 panely
  so zapasmi vedla seba (grid, na mobile pod sebou).
- `src/components/NavBar.vue` - horny panel (Domov/Turnaje/Matche/Teams +
  search a profil vpravo), **znovupouzitelny** - berie prop `active`, takze
  ho vies vraziť aj do buducich stranok (TournamentPage, MatchPage...) a
  oznaci sa spravna zalozka ako "zamacknuta" (`navbar__tab--active`).
- `src/components/MatchListPanel.vue` - jeden panel zapasov so
  LIVE/RECENT/FUTURE prepinacom nad tabulkou, vzdy renderuje presne 15
  riadkov (prazdne ak nie je dost zapasov), "see more" pod tabulkou.
  Kazdy panel ma vlastny prepinac, takze lavy aj pravy panel moze mat inu
  kategoriu zvolenu naraz (presne ako na obrazku - LIVE / RECENT).
  _(pozn: tento subor uz neexistuje, v dalsom prompte nahradeny
  znovupouzitelnym `ListPanel.vue` - viz zaznam vyssie)_
- `src/data/mockMatches.ts` - mock data (4 live, 20 finished, 2 future -
  schvalne nerovnomerne, aby sa dalo overit orezavanie na 15 aj padding
  prazdnymi riadkami). Tvar objektu je blizky `MatchResponse` z
  `docs/ENDPOINTS.md`, takze pripojenie na realne API neskor by malo byt
  len o nahradeni `mockMatches` za axios call.
- `src/data/nav.ts` - zoznam nav tabov na jednom mieste (zdielane medzi
  NavBar a buducimi strankami).
- Vymazane nepouzivane veci zo scaffoldu: `HelloWorld.vue`, `hero.png`,
  `vite.svg`, `vue.svg`, `public/icons.svg` (nic ine na ne neodkazovalo).
- Overene: `npx vue-tsc -b --noEmit` prejde bez chyb, `npm run dev` naozaj
  vyrenderuje homepage.

### Rozhodnutia / predpoklady (oprav ma, ak nesedia)
- Zapasy su len 2 panely vedla seba (nie 3), kazdy s vlastnym
  LIVE/RECENT/FUTURE prepinacom - podla tvojho popisu aj obrazku spolu.
- "see more" a klik na nav taby zatial nic nerobia okrem `console.log`
  (staci `handleSeeMore` v `HomePage.vue` a `@navigate` emit v `NavBar.vue`) -
  cakam kym padne rozhodnutie o routingu (Vue Router nie je este v projekte).
- Ziadny dark mode - povodny scaffold ho mal, ale pre skolsky projekt sa mi
  zdalo zbytocne komplikovat, kludne poviem ako pridat neskor ak chcete.
- Farby su len moj docasny odhad z tvojho obrazku (tmavo-navy navbar +
  zlta/horcicova ako primary), nech mame na com testovat - preprav podla
  chuti v `App.vue`.

### Potrebujem od teba (Figma icons)
- search icon (momentalne 🔍 emoji placeholder v `NavBar.vue`)
- profil/user icon (momentalne 👤 emoji placeholder)
- volitelne: home/tournament/match/team icons, ak chcete ikonky vedla textu
  v navbare namiesto ciste textovych tabov

### Tvoj feedback
- [x] vrat povodne ikony v assets - hotovo, viz novsi zaznam vyssie
- [x] dva panely nemaju byt obe zapasy, ale zapasy + turnaje - hotovo, viz novsi zaznam vyssie
- [x] panely su prilis natiahnute, chcem medzery z bokov (~100px) - hotovo, viz novsi zaznam vyssie
- [x] pridat do .md mapu kde co upravit - hotovo, sekcia "Rychla mapa" uplne hore
