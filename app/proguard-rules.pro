# Karsinnan (R8) omat säännöt. Kirjastot (Room, OkHttp, Compose, Jsoup) tuovat omansa
# mukanaan, joten tähän tulee vain se mitä tämän sovelluksen koodi tarvitsee.
# Perustelu ja todennus: docs/RAKENNUS.md › Karsinta.

# Yhteyskatkon syy kirjataan poikkeuksen luokan nimenä (`DgClient`, `Raw.Offline`), ja nimi
# näkyy jonon rivillä ja ongelmaraportissa. Ilman tätä OkHttpin omat poikkeukset näkyisivät
# lyhennettyinä nimillä (a, b), joista syytä ei voi lukea ilman purkutiedostoa.
-keepnames class * extends java.io.IOException
