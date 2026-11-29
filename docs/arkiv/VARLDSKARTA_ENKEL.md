# Världskarta - Enkel Version

## 🗺️ Snabböversikt

### Castle Complete - Planvy

```
                    N (Norr)
                     ↑
                     |
    ┌───────────────┼───────────────┐
    │               │               │
 60 │               │ Chamber North │
    │               │   (z: 0-3)    │
    ├───────────────┼───────────────┤
    │               │               │
 40 │ Great Hall    │  COURTYARD   │ East Tower
    │ (z: 0-5)      │  (z: 0-15)   │ Ground
    │ Wood floor    │  Stone       │ (z: 0-3)
    │               │  Well        │
    │               │  Barrels     │
    │               │              │
 25 │               │   BRIDGE     │ East Tower
    │               │   (z: 6-8)   │ Top
    │               │              │ (z: 6-12)
    ├───────────────┼───────────────┤
    │               │               │
 15 │ West Tower    │  COURTYARD   │ East Tower
    │ Ground        │  (fortsätter)│ Ground
    │ (z: 0-3)      │              │ (z: 0-3)
    │               │              │
    │ West Tower    │              │
    │ Mid (z: 3-6)  │              │
    │               │              │
    │ West Tower    │              │ East Tower
    │ Top (z: 6-12) │              │ Top
    │               │              │ (z: 6-12)
    └───────────────┴───────────────┘
    -10    0        20        40    50
                     |
                     → Ö (Öst)
```

---

## 📋 Rum-lista

### Bottenvåning (z: 0-5)

1. **COURTYARD** (Huvudgård)
   - Störst rum: 40x40
   - Höjd: z: 0-15 (högsta!)
   - Objekt: Well, 2 Barrels
   - Centralt placerat

2. **Great Hall** (Stor sal)
   - Norr om gården
   - Golv: Wood
   - Objekt: Table, Chairs, Torches

3. **Chamber North** (Nord kammare)
   - Öster om Great Hall
   - Objekt: Chest

4. **West Tower Ground** (Väst torn - botten)
   - Väst om gården
   - Objekt: Stairs, Torch

5. **East Tower Ground** (Öst torn - botten)
   - Öst om gården
   - Objekt: Stairs

### Övre våningar

6. **West Tower Mid** (z: 3-6)
   - Objekt: Stairs, Chest

7. **West Tower Top** (z: 6-12)
   - Objekt: Flag

8. **East Tower Top** (z: 6-12)
   - Objekt: Flag

9. **BRIDGE** (z: 6-8)
   - Mellan tornen
   - Synlig från gården
   - Objekt: 2 Torches

---

## 🔗 Övergangar

```
Courtyard ←→ West Tower Ground  (x = 0)
Courtyard ←→ East Tower Ground  (x = 40)
Courtyard ←→ Great Hall         (y = 40)
Great Hall ←→ Chamber North     (x = 30)
West Tower Top ←→ Bridge        (x = 0)
East Tower Top ←→ Bridge        (x = 40)
```

---

## 🎯 Spelar-start

**Position**: Courtyard, (20, 20, 0)

---

## 💡 Tips

- **Courtyard** är det största rummet och centralt
- **Bridge** är synlig från gården (högt läge, låga väggar)
- **Tornen** har 3 våningar vardera
- **Great Hall** har trägolv (annorlunda texture)

