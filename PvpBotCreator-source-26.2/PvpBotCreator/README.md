# PvP Bot Creator (Paper)

Een eerste MVP van de plugin voor Paper 26.2 en Java 25. De plugin gebruikt Citizens om speler-NPC's te maken en skins toe te wijzen.

## Benodigd
- Paper 26.2 (build 135 stable)
- Java 25
- Citizens 2 geïnstalleerd op de server
- Maven om de plugin te bouwen

## Bouwen
Open een terminal in deze map en voer uit:

```bash
mvn clean package
```

De plugin-JAR komt in `target/PvpBotCreator-1.0.0.jar`.

## Installeren
1. Start de Paper-server één keer met Citizens geïnstalleerd.
2. Stop de server.
3. Kopieer `PvpBotCreator-1.0.0.jar` naar `plugins/`.
4. Start de server opnieuw.
5. Gebruik `/pvpbot`.

## Commands
- `/pvpbot` - skinnaam invoeren, difficulty kiezen en kit kiezen.
- `/start bot duel` - start het duel met jouw actieve bot.
- `/restart last duel` - maakt jouw laatst opgeslagen bot opnieuw.

## Compatibiliteit
- Deze broncode is ingesteld op Paper API `26.2.build.135-stable` en Java 25.
- Paper 26.2 bevat Adventure 5; controleer eventuele API-wijzigingen wanneer je de plugin verder uitbreidt.

## MVP-beperkingen
- De skin wordt via Citizens opgehaald; de server moet internettoegang hebben en Citizens moet correct werken.
- De AI is een eerste eenvoudige achtervolg-/aanval-AI, geen volledige menselijke PvP-simulatie.
- De inventory GUI voor de skin gebruikt een anvil-achtig scherm als startpunt, maar de naam wordt in chat ingevoerd. Dit voorkomt afhankelijkheid van versiegevoelige anvil-rename API's.
- Kit 2/3 bevatten de gevraagde items. In deze eerste versie worden pearls, potion throws en actief shield-blocken nog niet als volwaardige tactieken uitgevoerd.
- Test dit eerst op een testserver; dit is een eerste broncodeversie, geen vooraf gecompileerde en op jouw server geteste release.
