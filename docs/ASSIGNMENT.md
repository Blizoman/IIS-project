## Studentske turnaje

Úkolem zadání je vytvořit jednoduchý informační systém pro pořádání sportovních turnajů ve studentském klubu (šachy, šipky, PC hry, konzumace piva, apod…) mezi jednotlivci nebo týmy vyřazovacím herním stylem pavouk. Každý turnaj má nějaké označení, pomocí kterého ho uživatelé systému budou moci vhodně odlišit a další atributy (např. datum, popis, výherní cena, apod.). Dále stanovuje podmínky, za jakých podmínek se mohou turnajů účastnit jednotlivci nebo týmy - např. počet týmů, počet hráčů týmu apod. Každý tým má vlastní název a volitelně logo (např. vlajku). Uživatelé budou moci informační systém použít jak pro registraci na turnaj, tak tvorbu a správu turnajů nových, správu týmů a účastníků turnaje - a to následujícím způsobem:

- administrátor:
- - spravuje uživatele
- - schvaluje turnaje
- registrovaný uživatel:
- - edituje svůj profil
- - zakládá týmy - stává se správcem týmu
- - - přidává uživatele do týmu, kteří stávají se členy týmu
- - - registruje svůj tým na turnaj
- - zakládá turnaj - stává se správcem turnaje
- - - zadává parametry turnaje
- - - schvaluje hráče turnaje (jednotlivce/týmy dle typu turnaje)
- - - spouští turnaj, generuje harmonogram turnaje (ručně nebo automaticky - rozlosování)
- - - zadává výsledky zápasů (výsledek zápasu uvažujte jako dvojici (počet bodů týmu/hráče 1, počet bodů týmu/hráče 2))
- - účastní se turnaje (registruje se jako jednotlivec nebo je členem registrovaného týmu) - stává se hráčem turnaje
- - - vidí svůj program (harmonogram zápasů)
- - - přednostně vidí výsledky svých zápasů
- neregistrovaný:
- - prochází profily a statistiky hráčů, týmů a turnajů s výsledky

---

## General zadanie

### Rozsah implementace

Implementovaný systém by měl být prakticky použitelný pro účel daný zadáním. Mimo jiné to znamená:

- Musí umožňovat vložení odpovídajících vstupů.
- Musí poskytovat výstupy ve formě, která je v dané oblasti využitelná. Tedy nezobrazovat obsah tabulek databáze, ale prezentovat uložená data tak, aby byla pro danou roli uživatele a danou činnost užitečná (např. spojit data z více tabulek, je-li to vhodné, poskytnout odkazy na související data, apod).
- Uživatelské rozhraní musí umožňovat snadno realizovat operace pro každou roli vyplývající z diagramu případů použití (use-case). Je-li cílem např. prodej zboží, musí systém implementovat odpovídající operaci, aby uživatel nemusel při každém prodeji ručně upravovat počty zboží na skladě, pamatovat si identifikátory položek a přepisovat je do objednávky a podobně.

Kromě vlastní funkcionality musí být implementovány následující funkce:

- Správa uživatelů a jejich rolí (podle povahy aplikace, např. obchodník, zákazník, administrátor). Tím se rozumí přidávání nových uživatelů u jednotlivých rolí, stejně tak možnost editace a mazání nebo deaktivace účtů. Musí být k dispozici alespoň dvě různé role uživatelů.
- Ošetření všech uživatelských vstupů tak, aby nebylo možno zadat nesmyslná nebo nekonzistentní data.
- - Povinná pole formulářů musí být odlišena od nepovinných.
- - Hodnoty ve formulářích, které nejsou pro fungování aplikace nezbytné, neoznačujte jako povinné (např. adresy, telefonní čísla apod.). Nenuťte uživatele (opravujícího) vyplňovat desítky zbytečných řádků.
- - Při odeslání formuláře s chybou by správně vyplněná pole měla zůstat zachována (uživatel by neměl být nucen vyplňovat vše znovu).
- - Pokud je vyžadován konkrétní formát vstupu (např. datum), měl by být u daného pole naznačen.
- - Pokud to v daném případě dává smysl, pole obsahující datum by měla být předvyplněna aktuálním datem.
- - Nemělo by být vyžadováno zapamatování a zadávání generovaných identifikátorů (cizích klíčů), jako např. ID položky na skladě. To je lépe nahradit výběrem ze seznamu. Výjimku tvoří případy, kdy se zadáním ID simuluje např. čtečka čipových karet v knihovně. V takovém případě prosím ušetřete opravujícímu práci nápovědou několika ID, která lze použít pro testování.
- - Žádné zadání nesmí způsobit nekonzistentní stav databáze (např. přiřazení objednávky neexistujícímu uživateli).
- Přihlašování a odhlašování uživatelů přes uživatelské jméno (případně e-mail) a heslo. Automatické odhlášení po určité době nečinnosti.

### Dokumentace

Součástí projektu je stručná dokumentace k implementaci, která popisuje, které PHP skripty (případně kontrolery, presentery apod. podle zvoleného frameworku) implementují jednotlivé případy použití. Tato dokumentace je součástí dokumentu doc.html, viz níže.

### Odevzdání

Odevzdání probíhá přes IS FIT. Od okamžiku odevzdání nejméně do  13. 12. 2026 musí být dále funkční aplikace přístupná přes síť Internet na některém fakultním nebo jiném serveru. Tato aplikace musí umožňovat přihlášení pod všemi rolemi uživatelů a musí být naplněna ukázkovými daty, na kterých lze vyzkoušet všechny funkce. Pokud je to technicky možné, použijte umístění http://www.stud.fit.vutbr.cz/~xlogin00/IIS. V opačném případě zde nahrajte pouze dokumentaci (pozn. dokument), v které bude odkaz směřující na Vámi zvolený hosting. (pozn. myslí se tím opravdu jen stránka, která bude obsahovat odkaz na hosting, případně klidně redirect, nic jiného!)

Přes IS se odevzdává jeden archiv pojmenovaný vas_login.zip obsahující:

- Všechny zdrojové kódy a datové soubory aplikace. Vzhledem k limitu velikosti odevzdaného souboru (5 MB) odevzdávejte pouze vlastní kód a data. Neodevzdávejte prosím kódy použitých knihoven a frameworků třetích stran. Místo toho uveďte pouze jejich verze v dokumentaci.
- SQL skript nebo jiný prostředek pro vytvoření a inicializaci schématu databáze.
- Soubor doc.html obsahující dokumentaci. Stáhněte si šablonu dokumentace, editujte a přiložte k odevzdanému projektu. Respektujte prosím pokyny obsažené v tomto souboru. Některé pokyny mají formu komentářů v HTML kódu šablony.
- Po zkušenostech z minulých let je nutné vytvořit krátké komentované video (~5min) demonstrující použití aplikace (základní případy užití definované zadáním). Odkaz na video přidejte do dokumentace.

Za každý tým odevzdává pouze vedoucí týmu.

Termín pro odevzdání do IS je v neděle 22. 11. 2026 v 23:59. Po tomto termínu již nelze projekt akceptovat.

### AI 

- Při řešení projektu je povoleno používat nástroje generativní umělé inteligence (např. ChatGPT, Claude, GitHub Copilot a další).
- Využití AI vás nezbavuje zodpovědnosti za výsledné řešení. Veškerý odevzdaný kód musíte plně chápat a garantovat jeho funkčnost, čistotu a bezpečnost.
- Musíte být schopni do detailu vysvětlit principy použitých algoritmů, architekturu i konkrétní řádky kódu, které byly pomocí AI vygenerovány.
- Cvičící zvolí některé projekty k osobní obhajobě.
- Pokud student při obhajobě nedokáže vysvětlit funkčnost nebo logiku svého kódu, bude projekt hodnocen 0 body (případně považován za nesplněný), bez ohledu na to, zda kód funguje.