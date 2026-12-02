> **Archive.** The documents in this folder describe the earlier engine, "Fairlight Clone V2", which the current code
> replaced from the ground up. They are kept as they were, largely in Swedish, as a record of where the project started.
> None of it describes Askvinge as it is now: see the [README](../../README.md) and the documents in [docs/](../).

# Fairlight Clone V2 - Dokumentation

## 📖 Snabbstart

**Börja här**: [`DOCUMENTATION_INDEX.md`](DOCUMENTATION_INDEX.md) - Komplett index över all dokumentation

## 🎯 Översikt

Fairlight Clone V2 är en 2D isometrisk action-adventure spel med:
- Multi-room system med zoom-baserad visibility
- Isometrisk rendering med clean architecture
- JSON-baserad level definition
- Sprite-baserad grafik med animationer
- Inventory system och interaktiva objekt

## 📚 Dokumentationsstruktur

```
docs/
├── DOCUMENTATION_INDEX.md            # Master index - börja här!
├── README.md                          # Denna fil
│
├── architecture/                      # Arkitektur-dokumentation
│   ├── ARCHITECTURE.md                # Huvudarkitektur
│   ├── DEEP_ARCHITECTURE_ANALYSIS.md # Djupgående analys
│   ├── PLAYFIELD_ARCHITECTURE.md     # Spelplan system
│   ├── IMPLEMENTATION_COMPLETE.md    # Implementation komplett
│   └── ...
│
├── guides/                            # Guider
│   ├── COMPLETE_GUIDE.md              # Komplett guide
│   └── ...
│
├── sprites/                           # Sprite-dokumentation
│   ├── SPRITE_SYSTEM.md               # Sprite system
│   └── ...
│
├── RESOURCE_ANALYSIS.md               # Resource-filer analys
├── INTEGRATION_SUMMARY.md             # Integration sammanfattning
└── JSON_UPDATE_SUMMARY.md             # JSON uppdateringar
```

## 🚀 Kom igång

1. **Läs**: [`DOCUMENTATION_INDEX.md`](DOCUMENTATION_INDEX.md)
2. **Följ**: [`guides/COMPLETE_GUIDE.md`](guides/COMPLETE_GUIDE.md)
3. **Bygg**: `mvn compile`
4. **Kör**: `java -jar target/fairlight-v2-1.0-SNAPSHOT-jar-with-dependencies.jar`

## 🎮 Features

- ✅ Zoom-baserad multi-room visibility
- ✅ Clean architecture med abstraktioner
- ✅ JSON-baserad level definition
- ✅ Sprite-baserad rendering
- ✅ Inventory system
- ✅ Interaktiva objekt

## 📖 Mer Information

Se [`DOCUMENTATION_INDEX.md`](DOCUMENTATION_INDEX.md) för komplett översikt.
