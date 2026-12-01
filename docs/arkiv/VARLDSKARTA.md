# Världskarta - Fairlight Castle

## 🗺️ Översiktskarta

### Castle Complete (castle_complete.json)

```
Y-axel (Norr)
  ↑
  |
60|                    [Chamber North]     (z: 0-3)
  |                    (30-50, 40-60)
  |
40|  [Great Hall]       [Courtyard]       [East Tower]
  |  (0-30, 40-60)     (0-40, 0-40)      Ground (40-50, 15-25)
  |  z: 0-5            z: 0-15           z: 0-3
  |  Wood floor        Stone floor       Stone floor
  |  ─────────────────────────────────────────────
  |
25|                    [Bridge]          [East Tower]
  |                    (0-40, 15-25)     Top (40-50, 15-25)
  |                    z: 6-8            z: 6-12
  |
15|  [West Tower]      [Courtyard]       [East Tower]
  |  Ground            (fortsätter)      Ground
  |  (-10-0, 15-25)                      (40-50, 15-25)
  |  z: 0-3            Well (20,20)      z: 0-3
  |
  |  [West Tower]      [Courtyard]
  |  Mid (-10-0, 15-25) (fortsätter)
  |  z: 3-6
  |
  |  [West Tower]      [Courtyard]
  |  Top (-10-0, 15-25) (fortsätter)
  |  z: 6-12
  |
 0|──────────────────────────────────────────────────→ X-axel (Öst)
   -10   0           20          40          50
```

---

## 📊 Detaljerad Layout

### Planvy (Top-Down, Z=0)

```
        -10    0         20         40         50
      ┌─────────────────────────────────────────────┐
  60  │                    │ Chamber North          │
      │                    │ (30-50, 40-60)         │
      │                    │ z: 0-3                 │
      │                    │ Chest                  │
      ├────────────────────┼────────────────────────┤
  40  │ Great Hall         │ Courtyard              │
      │ (0-30, 40-60)      │ (0-40, 0-40)           │
      │ z: 0-5             │ z: 0-15                │
      │ Wood floor         │ Stone floor            │
      │ Table, Chairs      │ Well (20,20)            │
      │                    │ Barrels                │
      │                    │                        │
  25  │                    │ Bridge                 │
      │                    │ (0-40, 15-25)          │
      │                    │ z: 6-8                │
      │                    │ Torches                │
      ├────────────────────┼────────────────────────┤
  15  │ West Tower         │ Courtyard              │ East Tower
      │ Ground             │ (fortsätter)           │ Ground
      │ (-10-0, 15-25)     │                        │ (40-50, 15-25)
      │ z: 0-3             │                        │ z: 0-3
      │ Stairs, Torch      │                        │ Stairs
      │                    │                        │
      │ West Tower         │                        │
      │ Mid                │                        │
      │ z: 3-6             │                        │
      │ Stairs, Chest      │                        │
      │                    │                        │
      │ West Tower         │                        │ East Tower
      │ Top                │                        │ Top
      │ z: 6-12            │                        │ z: 6-12
      │ Flag               │                        │ Flag
      └────────────────────┴────────────────────────┘
        -10    0         20         40         50
```

---

## 🏰 Rum-detaljer

### 1. Courtyard (Huvudgård)
- **Position**: (0-40, 0-40)
- **Höjd**: z: 0-15
- **Golv**: Stone
- **Objekt**:
  - Well (20, 20) - Interactive, fixed
  - Barrel 1 (10, 10) - Pushable
  - Barrel 2 (30, 10) - Pushable
- **Öppningar**: 
  - Väst-vägg: 2 öppningar (mot West Tower)
  - Nord-vägg: 2 öppningar (mot Great Hall)

### 2. West Tower - Ground Floor
- **Position**: (-10-0, 15-25)
- **Höjd**: z: 0-3
- **Golv**: Stone
- **Objekt**:
  - Stairs (trappa upp)
  - Torch (väggmonterad)
- **Öppning**: Öst-vägg (mot Courtyard)

### 3. West Tower - Middle Floor
- **Position**: (-10-0, 15-25)
- **Höjd**: z: 3-6
- **Golv**: Stone
- **Objekt**:
  - Stairs (trappa upp/ner)
  - Chest (interactive)
- **Öppningar**: 
  - Väst-vägg: Fönster
  - Öst-vägg: Mot Courtyard

### 4. West Tower - Top Floor
- **Position**: (-10-0, 15-25)
- **Höjd**: z: 6-12
- **Golv**: Stone
- **Objekt**:
  - Flag (på z=10)
- **Öppningar**: 
  - Väst-vägg: Stort fönster
  - Öst-vägg: Mot Bridge

### 5. East Tower - Ground Floor
- **Position**: (40-50, 15-25)
- **Höjd**: z: 0-3
- **Golv**: Stone
- **Objekt**:
  - Stairs (trappa upp)
- **Öppning**: Väst-vägg (mot Courtyard)

### 6. East Tower - Top Floor
- **Position**: (40-50, 15-25)
- **Höjd**: z: 6-12
- **Golv**: Stone
- **Objekt**:
  - Flag (på z=10)
- **Öppningar**: 
  - Öst-vägg: Stort fönster
  - Väst-vägg: Mot Bridge

### 7. Bridge Between Towers
- **Position**: (0-40, 15-25)
- **Höjd**: z: 6-8
- **Golv**: Stone
- **Objekt**:
  - Torch 1 (väggmonterad, södra väggen)
  - Torch 2 (väggmonterad, södra väggen)
- **Öppningar**: 
  - Väst-vägg: Mot West Tower Top
  - Öst-vägg: Mot East Tower Top
- **Synlig från**: Courtyard (låga väggar, högt läge)

### 8. Great Hall
- **Position**: (0-30, 40-60)
- **Höjd**: z: 0-5
- **Golv**: Wood
- **Objekt**:
  - Large Table (15, 50)
  - Chair 1 (12, 48) - Pushable
  - Chair 2 (18, 48) - Pushable
  - Torch 1 (väggmonterad, väst-vägg)
  - Torch 2 (väggmonterad, öst-vägg)
- **Öppningar**: 
  - Södra vägg: Mot Courtyard
  - Öst-vägg: Mot Chamber North

### 9. Chamber North
- **Position**: (30-50, 40-60)
- **Höjd**: z: 0-3
- **Golv**: Stone
- **Objekt**:
  - Chest (40, 50) - Interactive
- **Öppning**: Väst-vägg (mot Great Hall)

---

## 📐 Höjdprofil (Side View)

```
Z (Höjd)
 ↑
12│                    [West Tower Top]    [East Tower Top]
  │                    [East Tower Top]
  │
 8│                    [Bridge]
  │                    (synlig från gården)
  │
 6│  [West Tower Mid]  [Bridge]           [East Tower Top]
  │
 3│  [West Tower]      [Courtyard]        [East Tower]
  │  Ground           (högt maxZ=15)     Ground
  │                    [Great Hall]
  │                    [Chamber North]
  │
 0│──────────────────────────────────────────────────────→ X
   -10    0         20         40         50
```

---

## 🔗 Övergangar (Transitions)

**Notera**: I `castle_complete.json` finns inga explicita transitions definierade, men rummen är positionerade så att de är närliggande och systemet använder boundary-based transitions.

### Närliggande Rum

1. **Courtyard ↔ West Tower Ground**
   - Gräns: x = 0
   - Courtyard: minX = 0, maxX = 40
   - West Tower: minX = -10, maxX = 0

2. **Courtyard ↔ East Tower Ground**
   - Gräns: x = 40
   - Courtyard: minX = 0, maxX = 40
   - East Tower: minX = 40, maxX = 50

3. **Courtyard ↔ Great Hall**
   - Gräns: y = 40
   - Courtyard: minY = 0, maxY = 40
   - Great Hall: minY = 40, maxY = 60

4. **Great Hall ↔ Chamber North**
   - Gräns: x = 30
   - Great Hall: minX = 0, maxX = 30
   - Chamber North: minX = 30, maxX = 50

5. **West Tower Top ↔ Bridge**
   - Gräns: x = 0
   - West Tower Top: minX = -10, maxX = 0
   - Bridge: minX = 0, maxX = 40

6. **East Tower Top ↔ Bridge**
   - Gräns: x = 40
   - East Tower Top: minX = 40, maxX = 50
   - Bridge: minX = 0, maxX = 40

---

## 🎮 Spelar-start

Spelaren startar i **Courtyard** på position:
- X: 20 (mitten av gården)
- Y: 20 (mitten av gården)
- Z: 0 (golvnivå)

---

## 📝 Enklare Version (castle.json)

Om du använder `castle.json` istället, finns det 4 rum:

1. **Courtyard** (0-20, 0-20, z: 0-5)
2. **West Chamber** (-20-0, 0-20, z: 0-5)
3. **Great Hall** (20-40, 0-20, z: 0-5)
4. **Tower** (35-45, 15-25, z: 3-8)

---

**Karta skapad**: 2024  
**Baserad på**: `castle_complete.json` och `castle.json`

