# Game Design Analysis - Nuvarande Status och Förslag

## 📊 Nuvarande Status

### 1. Resursfiler som Används

#### Level-filer
- **`/levels/castle.json`** ✅ Används (hårdkodad i `FairlightGame.java:312`)
- **`/levels/castle_complete.json`** ❌ Inte används (finns men laddas inte)

#### Player-filer
- **`/data/player_complete_3frames.json`** ✅ Används (hårdkodad i `FairlightGame.java:320`)
- **`/data/player_complete.json`** ❌ Inte används
- **`/data/player.json`** ❌ Inte används

#### Sprite-filer
- **`/sprites/tiles_player.png`** ✅ Används (via player definition)
- **`/sprites/tiles_floor.png`** ✅ Används (via FloorTextureRegistry)
- **`/sprites/tiles_objects.png`** ✅ Används (via ObjectSpriteRegistry)
- **`/sprites/tiles_wall01.png`, `tiles_wall02.png`** ✅ Används (via TextureManager)
- **`/sprites/tiles_01.png`, `tiles_02.png`** ⚠️ Legacy, används möjligen som fallback
- **`/sprites/tiles_*_template.png`** ❌ Templates, används inte i spelet

### 2. Startposition och Primärt Rum

#### Nuvarande Implementation
```java
// FairlightGame.java:312
world = new World("/levels/castle.json");

// World.java:82-84
// Set first room as current
if (!rooms.isEmpty()) {
    currentRoom = rooms.values().iterator().next();
}

// FairlightGame.java:324-330
// Set initial position
if (world.getCurrentRoom() != null) {
    var room = world.getCurrentRoom();
    player.setPosition(
        (room.getMinX() + room.getMaxX()) / 2,  // Centrum X
        (room.getMinY() + room.getMaxY()) / 2,  // Centrum Y
        0                                        // Z = 0 (golv)
    );
}
```

#### Problem
- ⚠️ **Hårdkodad level-fil**: `/levels/castle.json` är hårdkodad
- ⚠️ **Första rummet i JSON**: Primärt rum är alltid första rummet i JSON-filen (kan vara vilket som helst)
- ⚠️ **Ingen explicit start-rum**: Ingen `startRoom` eller `spawnRoom` property i level definition

#### Förslag
- ✅ Lägg till `startRoom` property i level definition JSON
- ✅ Lägg till `spawnPosition` i level definition (eller i startRoom)
- ✅ Stöd för att välja level från meny eller konfiguration

### 3. Liv-system och Game Over

#### Nuvarande Implementation
```java
// Player.java
private int health;
private int maxHealth;

public boolean isAlive() {
    return health > 0;
}

public void takeDamage(int damage) {
    health = Math.max(0, health - damage);
}

// FairlightGame.java:166-168
// Check game over
if (!player.isAlive()) {
    stateManager.setState(GameState.GAME_OVER);
}
```

#### Game Over Screen
```java
// GameUI.java:382
public void renderGameOver(Graphics2D g, int width, int height) {
    // Renderar "GAME OVER" text
}
```

#### Problem
- ⚠️ **Ingen game over-logik**: `updateGameOver()` är tom (FairlightGame.java:80-82)
- ⚠️ **Ingen återstart**: Ingen möjlighet att starta om spelet från game over
- ⚠️ **Ingen återgång till meny**: Ingen tangent för att gå tillbaka till menyn
- ⚠️ **Inga liv**: Endast health, inget "lives" system
- ⚠️ **Ingen skada-logik**: `takeDamage()` anropas aldrig i koden

#### Förslag
- ✅ Implementera `updateGameOver()` med tangent-hantering
- ✅ Lägg till "Press ENTER to restart" eller "Press ESC to return to menu"
- ✅ Välj mellan:
  - **Alternativ 1**: Endast health (när health = 0, game over, starta om)
  - **Alternativ 2**: Lives system (3 liv, när health = 0, förlora ett liv, respawn)
  - **Alternativ 3**: Checkpoint system (respawn vid checkpoint när health = 0)

### 4. Story och Quest-system

#### Nuvarande Status
- ❌ **Inget story-system**: Ingen story eller quest-logik
- ❌ **Inga NPC:er**: Inga non-player characters
- ❌ **Ingen completion**: Ingen målsättning eller completion logic
- ❌ **Inga objectives**: Inga uppdrag eller mål

#### Förslag
Skapa ett **Story/Quest System**:

##### A. Story Definition (JSON)
```json
{
  "title": "The Lost Artifact",
  "description": "Find the ancient artifact hidden in the castle",
  "objectives": [
    {
      "id": "find_key",
      "description": "Find the key to the treasure room",
      "type": "collect",
      "targetObject": "key_golden",
      "completed": false
    },
    {
      "id": "open_treasure",
      "description": "Open the treasure chest",
      "type": "interact",
      "targetObject": "chest_treasure",
      "requires": ["find_key"],
      "completed": false
    },
    {
      "id": "escape_castle",
      "description": "Escape the castle with the artifact",
      "type": "reach",
      "targetRoom": "exit",
      "requires": ["open_treasure"],
      "completed": false
    }
  ],
  "completionMessage": "Congratulations! You have escaped with the artifact!"
}
```

##### B. Quest System (Java)
```java
public class QuestSystem {
    private List<Objective> objectives;
    private String currentObjectiveId;
    
    public void checkObjectiveCompletion(Player player, World world) {
        // Kolla om objectives är klara
    }
    
    public boolean isGameComplete() {
        return objectives.stream().allMatch(Objective::isCompleted);
    }
}
```

##### C. NPC System (Framtida)
```java
public class NPC extends WorldObject {
    private String dialogue;
    private List<String> dialogueOptions;
    private Quest quest; // NPC kan ge quests
}
```

### 5. Skada-system

#### Nuvarande Status
- ✅ **`takeDamage()` metod finns**: `Player.takeDamage(int damage)`
- ❌ **Används inte**: Ingen kod anropar `takeDamage()`
- ❌ **Inga skadekällor**: Inga fiender, fallskador, fällor, etc.

#### Förslag
Implementera skadekällor:

##### A. Fallskador
```java
// I Player.update() eller FairlightGame.updateGame()
if (player.getZ() < -10) { // Fallit för långt
    player.takeDamage(10);
    // Respawn vid senaste säkra position
}
```

##### B. Fällor (Trap Objects)
```json
{
  "id": "spike_trap",
  "type": "TRAP",
  "damage": 5,
  "triggerOnContact": true
}
```

##### C. Fiender (Framtida)
```java
public class Enemy extends Entity {
    private int damage;
    private double attackRange;
    
    public void attack(Player player) {
        if (distanceTo(player) < attackRange) {
            player.takeDamage(damage);
        }
    }
}
```

##### D. Miljöskador
- Giftiga områden
- Lava
- Fallande objekt

### 6. NPC-system (Framtida)

#### Förslag
```java
public class NPC extends WorldObject {
    private String name;
    private String dialogue;
    private List<DialogueOption> dialogueOptions;
    private Quest assignedQuest;
    private boolean hasInteracted;
    
    public void interact(Player player) {
        // Visa dialogue
        // Ge quest om tillgängligt
        // Uppdatera quest status
    }
}
```

## 🎯 Rekommenderad Implementation-ordning

### Prioritet 1: Fixa Nuvarande System
1. ✅ **Game Over-logik**: Implementera `updateGameOver()` med tangent-hantering
2. ✅ **Start-rum**: Lägg till `startRoom` i level definition
3. ✅ **Level-val**: Stöd för att välja level (eller minst konfigurera vilken level som ska laddas)

### Prioritet 2: Grundläggande Gameplay
4. ✅ **Skada-system**: Implementera fallskador och/eller fällor
5. ✅ **Lives eller Checkpoint**: Välj och implementera respawn-system
6. ✅ **Completion**: Grundläggande completion (nå ett mål, samla objekt, etc.)

### Prioritet 3: Story och Quests
7. ✅ **Quest System**: Grundläggande quest/objective system
8. ✅ **Story Definition**: JSON-baserad story definition
9. ✅ **Quest UI**: Visa objectives i HUD eller meny

### Prioritet 4: Avancerat
10. ⚠️ **NPC-system**: NPC:er med dialogue och quests
11. ⚠️ **Fiender**: Enemy entities med AI
12. ⚠️ **Avancerade skadekällor**: Fällor, miljöskador, etc.

## 📝 Exempel: Story Definition

### Minimal Story (Endast Completion)
```json
{
  "title": "Escape the Castle",
  "completionCondition": {
    "type": "reach_room",
    "targetRoom": "exit"
  }
}
```

### Komplett Story med Quests
```json
{
  "title": "The Lost Artifact",
  "description": "You must find the ancient artifact and escape the castle",
  "objectives": [
    {
      "id": "find_key",
      "description": "Find the golden key",
      "type": "collect",
      "targetObject": "key_golden"
    },
    {
      "id": "open_chest",
      "description": "Open the treasure chest",
      "type": "interact",
      "targetObject": "chest_treasure",
      "requires": ["find_key"]
    },
    {
      "id": "escape",
      "description": "Escape through the exit",
      "type": "reach_room",
      "targetRoom": "exit",
      "requires": ["open_chest"]
    }
  ]
}
```

## 🎮 Gameplay Flow

### Nuvarande Flow
1. Start Menu → Start Game
2. Load `/levels/castle.json`
3. Spawn i första rummet (centrum)
4. Spela tills health = 0
5. Game Over (ingen återstart)

### Önskad Flow
1. Start Menu → Start Game → Välj Level
2. Load vald level
3. Spawn i `startRoom` vid `spawnPosition`
4. Spela, samla objekt, lösa quests
5. Om health = 0:
   - **Alternativ A**: Respawn vid checkpoint (med lives)
   - **Alternativ B**: Game Over → Restart eller Return to Menu
6. När alla objectives klara → Completion Screen → Return to Menu

## 7. Ljud och Musik

### Nuvarande Status
- ❌ **Inget ljudsystem**: Ingen audio-implementation
- ❌ **Ingen bakgrundsmusik**: Ingen musik spelar
- ❌ **Inga ljudeffekter**: Inga ljud vid händelser (pickup, jump, damage, etc.)
- ❌ **Inga ljudfiler**: Inga `.wav`, `.mp3`, `.ogg` filer i resources

### Förslag
Implementera ett **Audio System**:

#### A. Audio Manager
```java
public class AudioManager {
    private Clip backgroundMusic;
    private Map<String, Clip> soundEffects;
    private float masterVolume = 1.0f;
    private float musicVolume = 0.7f;
    private float sfxVolume = 1.0f;
    
    public void playBackgroundMusic(String musicFile) {
        // Spela bakgrundsmusik i loop
    }
    
    public void playSoundEffect(String soundFile) {
        // Spela ljudeffekt (one-shot)
    }
    
    public void stopBackgroundMusic() {
        // Stoppa bakgrundsmusik
    }
}
```

#### B. Ljudfiler (Resources)
```
src/main/resources/audio/
├── music/
│   ├── menu_theme.wav
│   ├── game_theme.wav
│   └── game_over.wav
└── sfx/
    ├── jump.wav
    ├── pickup.wav
    ├── damage.wav
    ├── door_open.wav
    ├── door_close.wav
    ├── footstep.wav
    └── ui_select.wav
```

#### C. Integration
- **Start Menu**: Spela `menu_theme.wav`
- **Game Start**: Byt till `game_theme.wav`
- **Game Over**: Spela `game_over.wav`
- **Player Actions**: 
  - Jump → `jump.wav`
  - Pickup → `pickup.wav`
  - Take Damage → `damage.wav`
  - Footsteps → `footstep.wav` (loopad när player rör sig)
- **UI**: 
  - Menu selection → `ui_select.wav`
  - Menu confirm → `ui_confirm.wav`

#### D. Java Sound API
Java har inbyggt stöd via `javax.sound.sampled`:
```java
import javax.sound.sampled.*;
import java.io.File;
import java.io.InputStream;

public class AudioManager {
    public void playSound(String resourcePath) {
        try {
            InputStream audioStream = getClass().getResourceAsStream(resourcePath);
            AudioInputStream audioInput = AudioSystem.getAudioInputStream(audioStream);
            Clip clip = AudioSystem.getClip();
            clip.open(audioInput);
            clip.start();
        } catch (Exception e) {
            // Fallback: no sound
        }
    }
}
```

## 8. Ljus, Effekter och Väder

### Nuvarande Status
- ❌ **Inget ljussystem**: Ingen dynamisk belysning
- ❌ **Inga ljuskällor**: Inga facklor, lampor, eller dynamiska ljuskällor
- ❌ **Ingen dag/natt-cykel**: Ingen tidsbaserad belysning
- ❌ **Inget väder**: Inget regn, snö, eller väder-effekter
- ❌ **Inga partikeleffekter**: Inga visuella effekter (rök, gnistor, etc.)
- ❌ **Ingen skugga**: Inga dynamiska skuggor

### Förslag

#### A. Ljussystem
```java
public class LightingSystem {
    private float ambientLight = 0.5f; // Global belysning (0.0 = mörkt, 1.0 = ljust)
    private List<LightSource> lightSources; // Facklor, lampor, etc.
    
    public Color applyLighting(Color baseColor, double x, double y, double z) {
        // Beräkna total ljusintensitet vid position
        float lightIntensity = ambientLight;
        
        for (LightSource light : lightSources) {
            double distance = Math.sqrt(
                Math.pow(x - light.x, 2) + 
                Math.pow(y - light.y, 2) + 
                Math.pow(z - light.z, 2)
            );
            if (distance < light.range) {
                float attenuation = 1.0f - (float)(distance / light.range);
                lightIntensity += light.intensity * attenuation;
            }
        }
        
        lightIntensity = Math.min(1.0f, lightIntensity);
        
        // Applicera ljus på färg
        return new Color(
            (int)(baseColor.getRed() * lightIntensity),
            (int)(baseColor.getGreen() * lightIntensity),
            (int)(baseColor.getBlue() * lightIntensity)
        );
    }
}

public class LightSource {
    double x, y, z;
    float intensity; // 0.0 - 1.0
    double range; // Ljusets räckvidd
    Color color; // Ljusets färg (t.ex. varmt för fackla, kallt för lampa)
}
```

#### B. Dag/Natt-cykel
```java
public class DayNightCycle {
    private double timeOfDay = 0.5; // 0.0 = midnatt, 0.5 = middag, 1.0 = midnatt
    private double cycleSpeed = 0.0001; // Hur snabbt tiden går
    
    public void update(double deltaTime) {
        timeOfDay += cycleSpeed * deltaTime;
        if (timeOfDay >= 1.0) timeOfDay = 0.0;
    }
    
    public float getAmbientLight() {
        // Sinus-kurva för dag/natt
        // 0.0 (midnatt) = 0.1 (mörkt)
        // 0.5 (middag) = 1.0 (ljust)
        return 0.1f + 0.9f * (float)(Math.sin(timeOfDay * Math.PI * 2) * 0.5 + 0.5);
    }
    
    public Color getSkyColor() {
        // Blå på dagen, mörk på natten
        float brightness = getAmbientLight();
        return new Color(
            (int)(50 * brightness),
            (int)(100 * brightness),
            (int)(200 * brightness)
        );
    }
}
```

#### C. Väder-effekter
```java
public class WeatherSystem {
    public enum WeatherType {
        CLEAR, RAIN, SNOW, FOG
    }
    
    private WeatherType currentWeather = WeatherType.CLEAR;
    private List<Particle> particles; // Regndroppar, snöflingor
    
    public void render(Graphics2D g, Viewport viewport) {
        if (currentWeather == WeatherType.RAIN) {
            renderRain(g, viewport);
        } else if (currentWeather == WeatherType.SNOW) {
            renderSnow(g, viewport);
        } else if (currentWeather == WeatherType.FOG) {
            renderFog(g, viewport);
        }
    }
    
    private void renderRain(Graphics2D g, Viewport viewport) {
        // Rendera regndroppar som faller
        for (Particle drop : particles) {
            Point screenPos = viewport.worldToScreen(drop.x, drop.y, drop.z);
            g.setColor(new Color(100, 150, 200, 150));
            g.drawLine(screenPos.x, screenPos.y, screenPos.x, screenPos.y + 10);
        }
    }
    
    private void renderSnow(Graphics2D g, Viewport viewport) {
        // Rendera snöflingor som faller
        for (Particle flake : particles) {
            Point screenPos = viewport.worldToScreen(flake.x, flake.y, flake.z);
            g.setColor(Color.WHITE);
            g.fillOval(screenPos.x - 2, screenPos.y - 2, 4, 4);
        }
    }
}
```

#### D. Partikeleffekter
```java
public class ParticleSystem {
    private List<Particle> particles;
    
    public void emit(int count, double x, double y, double z, ParticleType type) {
        for (int i = 0; i < count; i++) {
            particles.add(new Particle(x, y, z, type));
        }
    }
    
    public enum ParticleType {
        SMOKE,      // Rök från fackla
        SPARK,      // Gnistor
        DUST,       // Damm
        BLOOD,      // Blod (vid skada)
        MAGIC       // Magiska effekter
    }
}

public class Particle {
    double x, y, z;
    double velocityX, velocityY, velocityZ;
    Color color;
    float alpha;
    float size;
    float lifetime;
    float maxLifetime;
    
    public void update(double deltaTime) {
        x += velocityX * deltaTime;
        y += velocityY * deltaTime;
        z += velocityZ * deltaTime;
        lifetime += deltaTime;
        alpha = 1.0f - (lifetime / maxLifetime);
    }
}
```

#### E. Integration i Rendering
```java
// IsometricRenderer.java
public void render(Graphics2D g, Room currentRoom, Player player, List<WorldObject> objects) {
    // 1. Render background (sky) med dag/natt-färg
    Color skyColor = dayNightCycle.getSkyColor();
    g.setColor(skyColor);
    g.fillRect(0, 0, screenWidth, screenHeight);
    
    // 2. Render floors med lighting
    for (var visibleRoom : visibleRooms) {
        renderFloorWithLighting(visibleRoom, g);
    }
    
    // 3. Render objects med lighting
    for (var obj : objects) {
        Color litColor = lightingSystem.applyLighting(obj.getColor(), obj.getX(), obj.getY(), obj.getZ());
        renderObjectWithColor(obj, litColor, g);
    }
    
    // 4. Render particles (rök, gnistor, etc.)
    particleSystem.render(g, viewport);
    
    // 5. Render weather (regn, snö)
    weatherSystem.render(g, viewport);
    
    // 6. Render dark overlay för natt
    if (dayNightCycle.getAmbientLight() < 0.3) {
        renderDarkOverlay(g, 1.0f - dayNightCycle.getAmbientLight());
    }
}
```

#### F. JSON Definition
```json
{
  "lighting": {
    "ambientLight": 0.5,
    "dayNightCycle": {
      "enabled": true,
      "cycleDuration": 300.0,
      "startTime": 0.5
    },
    "lightSources": [
      {
        "id": "torch1",
        "x": 10, "y": 10, "z": 2,
        "intensity": 0.8,
        "range": 5.0,
        "color": [255, 200, 100]
      }
    ]
  },
  "weather": {
    "type": "RAIN",
    "intensity": 0.5
  }
}
```

## ✅ Nästa Steg

1. **Analysera och dokumentera** nuvarande status (denna fil) ✅
2. **Implementera game over-logik** (tangent-hantering, restart)
3. **Lägg till startRoom** i level definition
4. **Implementera grundläggande skada** (fallskador)
5. **Skapa story/quest system** (JSON definition + Java implementation)
6. **Implementera audio system** (bakgrundsmusik och ljudeffekter)
7. **Implementera ljussystem** (dynamisk belysning, ljuskällor)
8. **Implementera dag/natt-cykel** (tidsbaserad belysning)
9. **Implementera väder-effekter** (regn, snö, dimma)
10. **Implementera partikeleffekter** (rök, gnistor, etc.)

