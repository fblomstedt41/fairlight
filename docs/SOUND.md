# Sound

Every sound in the game is computed in code when the game starts, in `audio/SoundBank`, using the building blocks in `audio/dsp/Dsp`. There are no recordings and no libraries. A sound comes out the same every time.

Listen to all the sounds, before and after, at `target/sounds/index.html`, which every test run writes (`audio/SoundPageTest`).

## How a sound is made

Each sound is built from what makes that sound in reality.

| What makes the sound | How it is made |
|---|---|
| Something struck | **Modal synthesis.** A struck object rings with its own resonances, the partials, and they die away at different rates. Iron has many uneven partials that ring for a long time. Wood has a few that die fast, and glass has high, thin ones. The blow itself is a short burst of noise, and its brightness tells how hard it hits |
| Crackle, gravel, chains, rustle | **Granular synthesis:** many small sounds scattered in time |
| Voices and roars | A rough tone and noise through the resonances of the throat, the **formants** |
| Whooshes | Noise through a band that follows the speed of the blade |
| Music | A plucked string (Karplus–Strong), a drone and bells |

The building blocks are:
- biquad filters (low-pass, high-pass, band-pass, peak and notch),
- white, pink and brown noise,
- exponential decay,
- soft saturation,
- oscillators that do not alias, so no false tones fold down (polyBLEP).

Steps, blows and whooshes come in two to six variants that take turns. The pitch also varies by up to ±4% each time the sound plays.

## Playback

- Sounds are made in mono at 44 100 Hz. The mixer plays in stereo, with 32 voices. When all are busy, the quietest sound gives way.
- A sound is panned between the speakers by where on screen it happens. It gets quieter with distance, and quieter if it happens in a different space from Tyra's.
- The reverb (a small Schroeder reverb) follows the kind of space and glides over in half a second when Tyra changes space.
- The ambience crossfades in 0.6 s. In the forest and the courtyard it sounds different at night, before 05:00 and after 20:30.
- A soft limiter keeps the mix below full scale. Below 0.7 of full scale it touches nothing, and above that it bends softly towards 1.

| Space | Reverb (time to −60 dB) | Damping | Wet mix |
|---|---|---|---|
| Room | 0.9 s | 0.35 | 0.22 |
| Corridor | 1.0 s | 0.30 | 0.25 |
| Hall | 1.6 s | 0.40 | 0.28 |
| Cellar | 0.8 s | 0.70 | 0.20 |
| Tower | 1.4 s | 0.30 | 0.30 |
| Tall tower | 2.0 s | 0.30 | 0.34 |
| Courtyard and wall walk | 0.9 s | 0.50 | 0.10 |
| Outdoors | 0.6 s | 0.60 | 0.06 |

## Materials

**Creatures.** What the sword hits decides the sound.

| Target | Sound |
|---|---|
| Ash soldier or ash captain | `hit_armour` |
| Ash hound | `hit_hound` |
| The dragon's head | `hit_dragon` |
| The dragon's body | `hit_scale` |
| Tyra | `hurt` |

**Things and walls.** If the sword hits no creature but something solid, the `Struck` event is sent. It changes nothing in the game.

| Target | Material | Sound |
|---|---|---|
| Crates, barrels, tables, pews, stools, carts, logs, stumps, baskets and wooden doors | Wood | `strike_wood` |
| Anvils, iron weights, iron ingots, bells, braziers, hooks, lanterns and grilles | Metal | `strike_metal` |
| Stone blocks, standing stones, walls and everything else | Stone | `strike_stone` |

Things sound like what they are when you pick them up, drop them or push them. Tyra's steps sound like the ground under her. The ash soldiers' steps clink with armour, and the hounds' paws can be heard.

## How the sounds are measured

`SoundAnalysis` in the tests measures every sound:

| Measure | What it is |
|---|---|
| Loudness | The loudest 50 ms, in dB below full scale |
| Brightness | Spectral centroid: the mean of the frequencies, weighted by strength |
| Time to peak (attack) | In steps of 5 ms |
| Decay | The time from the peak until the sound has fallen 20 dB |
| Bass | The share of the energy below 250 Hz |

## Categories and limits

`SoundAnalysisTest` checks every variant of every sound against the limits for its category. The limits rest on the physics behind the sounds and on how such sounds usually sound. They are not measured against recordings.

| Category | Brightness | Decay | Other | Why |
|---|---|---|---|---|
| Step | 200–3 500 Hz | at most 80 ms | 40–250 ms long, peak within 20 ms | A step is a short knock that starts at once |
| Steel on steel | 1 800–6 500 Hz | at least 120 ms | | Many high partials that ring |
| Heavy iron | 400–3 200 Hz | at least 60 ms | | Duller than a blade, but rings a little |
| Wood | 400–1 800 Hz | 15–150 ms | | A few low resonances that die fast |
| Stone | 600–3 500 Hz | at most 120 ms | | Stone does not ring |
| Flesh and fur | at most 800 Hz | at most 100 ms | at least 50% bass | Soft and dull |
| Scales | 500–2 500 Hz | | | |
| Glass | 2 000–6 000 Hz | at least 80 ms | | High, thin partials that ring |
| Soft | 300–3 200 Hz | at most 80 ms | | Cloth, bread, breath: nothing rings and nothing cuts |
| Paper | 2 500–6 000 Hz | at most 40 ms | | Dry paper rustles high and never rings |
| Scrape | 500–4 500 Hz | | at least 300 ms | Dragging something takes time |
| Whoosh | 800–2 600 Hz | | 150–400 ms, peak after at least 40 ms, at most 10% bass | A blade through the air swells and fades out, without a click |
| Voice | 300–2 600 Hz | | | |
| Roar | at most 1 400 Hz | | at least 500 ms | A huge throat |
| Fire | 800–2 800 Hz | | at least 500 ms | |
| Mechanism | 300–4 500 Hz | | at least 150 ms | |
| Water | 500–2 500 Hz | | | |
| Heavy | at most 1 200 Hz | | at least 45% bass | Something heavy against the ground |
| Music | | | at least 500 ms | |
| Ambience | | | at least 8 s | |

The test also checks that:
- every sound is as loud as intended, within 1 dB;
- the variants differ but are equally loud, within 1.5 dB;
- steel on steel rings for at least a quarter of a second, at least three times as long as wood and longer than stone, and is brighter than wood;
- a blow into fur is duller than one into wood;
- dropped iron rings longer than wood;
- earth is dullest, then wood, then stone, and grass rustles brighter than stone;
- all of Tyra's steps are within 2 dB of each other;
- the steps are at least 3 dB quieter than the blows, the dragon is loudest, and the ambience sits at least 3 dB below the steps;
- the ambience loops without a seam.

`DspTest` checks the building blocks:
- the filters cut what they should;
- a partial above half the sample rate gives silence instead of a false tone;
- the decay follows the time;
- the reverb dies away as the room says and differs between left and right;
- the limiter never clips.

`AudioTest` checks that:
- every event has a sound or an explicit none;
- the sword sounds like what it hits;
- sounds land on the right side and get quieter with distance;
- every sound comes out the same every time, does not clip and does not click.

## Faults the measurements found

The measurements exposed several faults that would otherwise have been heard.

- **Noise through a band-pass let through too much treble.** A second-order band-pass falls only 6 dB per octave, so the steps, whooshes and rustles came out too bright. Now a low-pass removes the highs above the band.
- **Partials above half the sample rate (22 050 Hz) folded down as false tones (aliasing),** so the chain mail sounded squeaky. Such partials are now removed, and partials above 8 kHz are damped, as they are in air.
- **The decay in the modal synthesis was applied twice,** so metal rang too briefly.
- **The partials started at a random phase.** That gave a jump in the first sample. The fade-in removed the jump but also the edge of the blow, and some steps came out 2 dB too quiet. Now each partial starts from rest, as a real resonance does, and the fade-in is 0.4 ms.

## The sounds one by one

For each sound, this section says what it represents, what makes that sound in reality, what was wrong before, and how it is made now.

- The **measured values** apply to the first variant.
- **Before** means the sounds before the `feature/ljud` branch. They were made at 22 050 Hz and measured the same way.
- Where a sound is **new** or has been **split**, it is compared with the sound that played before.

## Steps and landings

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `step_stone` | Step | 115 ms | 4 626 → 1 331 Hz | 30 → 25 ms | 98% |
| `step_cobble` | Step | 65 ms | 4 626 → 1 124 Hz | 30 → 20 ms | 100% |
| `step_wood` | Step | 110 ms | 2 987 → 936 Hz | 40 → 35 ms | 98% |
| `step_grass` | Step | 160 ms | 3 641 → 2 982 Hz | 45 → 45 ms | 13% |
| `step_dirt` | Step | 90 ms | 3 995 → 1 377 Hz | 35 → 20 ms | 90% |
| `step_earth` | Step | 110 ms | 3 104 → 306 Hz | 60 → 30 ms | 93% |
| `step_ash` | Step | 140 ms | 4 352 → 2 434 Hz | 75 → 55 ms | 37% |
| `step_armour` | Step | 122 ms | new: 2 354 Hz | new: 25 ms | 57% |
| `step_paw` | Step | 50 ms | new: 1 886 Hz | new: 25 ms | 94% |
| `land_stone` | Step | 105 ms | 3 318 → 694 Hz | 55 → 45 ms | 99% |
| `land_wood` | Step | 145 ms | 3 318 → 553 Hz | 55 → 45 ms | 91% |
| `land_soft` | Step | 145 ms | 3 318 → 283 Hz | 55 → 55 ms | 94% |
| `land_hard` | Heavy | 260 ms | 3 778 → 722 Hz | 110 → 65 ms | 99% |

**`step_stone`: Leather boot on stone**

- In reality: The heel gives a short, fairly bright click, and the body's weight a dull thud. The stone itself does not ring.
- Before: White noise for 45 ms and a faint tone. It sounded like a hiss, with the spectral centroid high up.
- Now: A click in a band around 1.5 kHz, a thud around 105 Hz and a faint scuff of the toe. Six variants.

**`step_cobble`: Boot on cobbles**

- In reality: Like stone, but more uneven: the round stones move a little, and there is gravel between them.
- Before: The same sound as stone.
- Now: Click, thud and a few grains of gravel. Six variants.

**`step_wood`: Boot on floor planks**

- In reality: The planks lie loose across joists and give a hollow knock with a few low resonances. Sometimes a plank creaks.
- Before: A sine tone that fell from 150 to 90 Hz, and a little noise. It sounded more like a drum than like wood.
- Now: Modal synthesis with the partials of wood (1 : 1.48 : 2.32 : 3.61 : 4.4) and a thud. One of six variants creaks.

**`step_grass`: Foot through grass**

- In reality: The blades brush against the shoe with a soft rustle, and the ground beneath muffles the thud.
- Before: White noise for 70 ms.
- Now: A sweep of pink noise whose band glides from 900 to 2 400 Hz, a muffled thud and a few grains.

**`step_dirt`: Boot on packed dirt**

- In reality: The dirt muffles: a dull thud and a little gravel.
- Before: White noise, with the spectral centroid around 4 000 Hz. It sounded like gravel everywhere.
- Now: Brown noise below 650 Hz, a thud and a few grains of gravel.

**`step_earth`: Foot on damp earth in the Cellar**

- In reality: Almost only a soft, low thud.
- Before: White noise with the spectral centroid around 3 100 Hz.
- Now: Brown noise below 380 Hz and a thud.

**`step_ash`: Foot in ash and burnt crust**

- In reality: The ash puffs softly, and burnt crusts crackle.
- Before: White noise with the spectral centroid around 4 350 Hz.
- Now: Short crackles between 1.2 and 2.6 kHz over a soft puff.

**`step_armour`: An ash soldier's step**

- In reality: A heel against stone and the small rings of the chain mail striking each other.
- Before: Did not exist. The enemies' steps were not heard at all.
- Now: Click, thud and four small metal clinks with few, closely spaced partials. Heard quieter with distance.

**`step_paw`: A hound's paw**

- In reality: A soft pad and the claws clicking.
- Before: Did not exist.
- Now: Dull noise below 500 Hz and a very short click.

**`land_stone`: Landing on stone**

- In reality: Two feet hit just after each other. It is heavier than a step but just as dry.
- Before: One shared landing sound for all surfaces, with the spectral centroid around 3 300 Hz.
- Now: Two hits 25 ms apart: click and thud.

**`land_wood`: Landing on wood**

- In reality: As on stone, but the planks resonate.
- Before: The same landing sound for all surfaces.
- Now: Two hits with the partials of wood and a thud.

**`land_soft`: Landing on earth, grass or ash**

- In reality: Two dull thuds.
- Before: The same landing sound for all surfaces.
- Now: Two hits of brown noise and a thud.

**`land_hard`: A hard fall**

- In reality: The whole body hits the ground, the gear rattles, and a groan follows.
- Before: Noise and a sine tone close to full scale, with the spectral centroid around 3 800 Hz. It sounded like a bang.
- Now: A deep thud, a short rattle and a groan shaped by the formants of a vowel.

## Movement

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `jump` | Soft | 160 ms | 314 → 2 642 Hz | 85 → 45 ms | 9% |
| `climb` | Soft | 360 ms | 4 394 → 1 766 Hz | 45 → 10 ms | 3% |
| `scrape_wood` | Scrape | 420 ms | 3 382 → 1 635 Hz | 165 → 120 ms | 45% |
| `scrape_stone` | Scrape | 450 ms | 3 382 → 1 149 Hz | 165 → 95 ms | 84% |
| `scrape_metal` | Scrape | 380 ms | 3 382 → 3 999 Hz | 165 → 115 ms | 0% |

**`jump`: A jump**

- In reality: The clothes swish upwards, and you breathe out briefly.
- Before: A sine tone that rose from 240 to 420 Hz. It sounded like a signal in an old game, not like something in the world.
- Now: A cloth swish whose band rises, and an almost toneless breath out.

**`climb`: Pulling up over a ledge**

- In reality: The hands slap against the stone, the cloth rustles, and you breathe with effort.
- Before: Two bursts of noise with the spectral centroid around 4 400 Hz.
- Now: Two dull hand slaps, cloth rustle and a strained breath.

**`scrape_wood`: A wooden crate or barrel dragged over stone**

- In reality: Dragged wood catches and slips in quick succession. That gives a creak, with grit beneath.
- Before: One shared scrape sound for everything: white noise for 260 ms.
- Now: A creak of dense pulses through the formants of wood, grit and a dull rumble.

**`scrape_stone`: A stone block pushed over stone**

- In reality: Stone on stone grinds low and unevenly, and it crumbles.
- Before: The same scrape sound for everything.
- Now: Brown noise below 420 Hz that varies in strength, and crumbs.

**`scrape_metal`: Iron dragged over stone**

- In reality: A hard, bright scrape and a faint squeal.
- Before: The same scrape sound for everything.
- Now: A narrow band of noise around 3.4 kHz that varies, and a faint tone that wavers.

## Things

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `pickup` | Soft | 167 ms | 1 536 → 3 062 Hz | 55 → 20 ms | 5% |
| `pickup_key` | Steel on steel | 375 ms | 1 536 → 5 124 Hz | 55 → 155 ms | 0% |
| `pickup_bread` | Soft | 160 ms | 1 536 → 2 667 Hz | 55 → 40 ms | 38% |
| `pickup_flask` | Glass | 420 ms | 1 536 → 2 881 Hz | 55 → 125 ms | 2% |
| `pickup_scroll` | Paper | 260 ms | 1 536 → 4 781 Hz | 55 → 10 ms | 0% |
| `pickup_sword` | Steel on steel | 1 190 ms | 1 536 → 3 997 Hz | 55 → 275 ms | 0% |
| `pickup_metal` | Heavy iron | 437 ms | 1 536 → 650 Hz | 55 → 110 ms | 1% |
| `pickup_wood` | Wood | 147 ms | 1 536 → 998 Hz | 55 → 40 ms | 35% |
| `drop_metal` | Heavy iron | 598 ms | 2 398 → 811 Hz | 40 → 155 ms | 0% |
| `drop_wood` | Wood | 185 ms | 2 398 → 580 Hz | 40 → 40 ms | 80% |
| `drop_glass` | Glass | 380 ms | 2 398 → 3 999 Hz | 40 → 105 ms | 0% |
| `drop_soft` | Soft | 135 ms | 2 398 → 2 675 Hz | 40 → 35 ms | 31% |
| `eat` | Soft | 810 ms | 4 648 → 2 643 Hz | 50 → 45 ms | 48% |
| `drink` | Water | 680 ms | 4 648 → 865 Hz | 50 → 35 ms | 21% |
| `well` | Water | 1 290 ms | 2 633 → 2 251 Hz | 300 → 130 ms | 6% |
| `scroll` | Paper | 450 ms | 4 818 → 4 370 Hz | 185 → 25 ms | 1% |
| `refuse` | Voice | 300 ms | 2 802 → 1 342 Hz | 80 → 45 ms | 58% |

**`pickup`: Picking something up**

- In reality: The cloth rustles, and the thing lands in the hand.
- Before: A triangle tone that rose from 520 to 780 Hz. It was a signal, not a sound from the world.
- Now: Rustle between 1.1 and 2.6 kHz and a dull knock.

**`pickup_key`: Picking up a key**

- In reality: Small pieces of iron clink against each other. The partials are high and ring for a while.
- Before: The same signal as everything else you picked up.
- Now: Three clinks with the partials of a small iron bar.

**`pickup_bread`: Picking up bread**

- In reality: The crust crackles and the cloth rustles.
- Before: The same signal.
- Now: Crackle and rustle.

**`pickup_flask`: Picking up a flask**

- In reality: The glass rings high and thin, and whatever is in the flask sloshes.
- Before: The same signal.
- Now: The partials of glass (1 : 2.32 : 4.25 : 6.63) and a slosh.

**`pickup_scroll`: Picking up a scroll**

- In reality: Dry paper rustles high and does not ring at all.
- Before: The same signal.
- Now: Dense rustle between 2.2 and 4.6 kHz.

**`pickup_sword`: Taking the sword**

- In reality: The blade slides against something and then rings freely.
- Before: The same signal.
- Now: A sliding draw, then the partials of the blade. The blade is treated as a free bar: 1 : 2.76 : 5.40 : 8.93.

**`pickup_metal`: Lifting an iron weight or an iron ingot**

- In reality: A heavy, dull thud that rings a little.
- Before: The same signal.
- Now: The partials of an iron plate with a low fundamental, and a thud.

**`pickup_wood`: Lifting a stool**

- In reality: Wood knocks against wood.
- Before: The same signal.
- Now: The partials of wood and a little rustle.

**`drop_metal`: Iron dropped on the floor**

- In reality: A clang and a small bounce.
- Before: One shared sound for everything dropped: a sine tone and noise.
- Now: The partials of iron, a thud and a second, weaker hit 130 ms later.

**`drop_wood`: Wood dropped**

- In reality: A knock, and a clatter as the thing settles.
- Before: The same sound for everything.
- Now: Two wooden knocks.

**`drop_glass`: A flask set down**

- In reality: The glass rings and knocks softly.
- Before: The same sound for everything.
- Now: The partials of glass and a soft knock.

**`drop_soft`: Something soft dropped**

- In reality: A muffled thud and cloth.
- Before: The same sound for everything.
- Now: Brown noise below 500 Hz and rustle.

**`eat`: Eating bread**

- In reality: Three crunchy bites and chewing.
- Before: Three bursts of noise with the spectral centroid around 4 650 Hz.
- Now: Three bites of crackle, each followed by a dull, pulsing chewing.

**`drink`: Drinking from the flask**

- In reality: Three gulps: a dull, short sound with a falling pitch.
- Before: The same sound as eating.
- Now: Three gulps in narrow, dull bands with falling pitch, and a small click after each.

**`well`: Drawing water from the well**

- In reality: The bucket splashes, drops fall, then gulps.
- Before: Noise and a rising tone.
- Now: A splash, drops as small rising tones, then two gulps.

**`scroll`: Unrolling and reading a scroll**

- In reality: The paper rustles open, and the scroll's wooden rod knocks.
- Before: White noise with the spectral centroid around 4 800 Hz.
- Now: Rustle and a knock of wood.

**`refuse`: Too heavy to lift**

- In reality: A strained breath, and something heavy that does not move.
- Before: Two square tones, like an error sound in an old game.
- Now: A strained breath and a dull thud.

## Doors and mechanisms

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `door_open` | Mechanism | 720 ms | 2 724 → 971 Hz | 210 → 45 ms | 54% |
| `hatch_open` | Mechanism | 580 ms | 2 724 → 467 Hz | 210 → 55 ms | 94% |
| `door_locked` | Mechanism | 185 ms | 2 484 → 1 598 Hz | 40 → 35 ms | 43% |
| `unlock` | Mechanism | 600 ms | 2 841 → 2 272 Hz | 35 → 50 ms | 12% |
| `bolt` | Mechanism | 539 ms | 4 002 → 1 328 Hz | 35 → 75 ms | 7% |
| `chain_up` | Mechanism | 1 250 ms | 4 236 → 4 018 Hz | 485 → 25 ms | 0% |
| `chain_down` | Mechanism | 2 060 ms | 3 721 → 2 391 Hz | 90 → 265 ms | 82% |
| `plate` | Mechanism | 238 ms | 4 842 → 723 Hz | 60 → 30 ms | 64% |

**`door_open`: A heavy wooden door opens**

- In reality: The iron latch clicks, the hinge creaks, and the door swings with a waft of air.
- Before: A sawtooth that rose from 90 to 140 Hz.
- Now: Click, creak, air, and a thud when the door stops.

**`hatch_open`: A trapdoor in the floor**

- In reality: A short creak, and a heavy thud when the trapdoor falls back.
- Before: The same sound as a door.
- Now: Creak, then wood and a thud.

**`door_locked`: A locked door**

- In reality: The handle rattles twice, and the door knocks in its frame.
- Before: Two square tones.
- Now: Two rattles of latch and wood, and a knock.

**`unlock`: Unlocking**

- In reality: The key scrapes in, the parts of the lock click, the lock turns with a thud, and the bolt slides back.
- Before: Square tones.
- Now: Scrape, three clicks, a hit of iron and wood, and a slide.

**`bolt`: Drawing a heavy bolt**

- In reality: Iron that scrapes along a sleeve and stops with a thud.
- Before: Noise and a square tone.
- Now: A sliding scrape and a hit of iron and wood.

**`chain_up`: The grille is winched up**

- In reality: The chain rattles link by link, the pawl clicks, and the winch creaks.
- Before: A square tone that rose, and noise.
- Now: 38 links that ring one by one, 15 clicks from the pawl and a slow creak.

**`chain_down`: The grille falls**

- In reality: The chain runs out, and the iron grille hits the ground with a long clang.
- Before: A square tone that fell, and noise.
- Now: A fast run of links and the clang of the grille with many uneven partials, and a thud.

**`plate`: A pressure plate sinks**

- In reality: Stone grinds a little, and something beneath strikes.
- Before: A square tone and noise.
- Now: A dull grinding, and a hit of wood and iron.

## Combat

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `swing` | Whoosh | 230 ms | 5 052 → 2 107 Hz | 105 → 85 ms | 1% |
| `swing_heavy` | Whoosh | 320 ms | 5 052 → 1 549 Hz | 105 → 165 ms | 1% |
| `swing_hound` | Voice | 235 ms | new: 2 212 Hz | new: 45 ms | 6% |
| `hit_armour` | Steel on steel | 1 265 ms | 3 887 → 1 985 Hz | 60 → 295 ms | 0% |
| `hit_hound` | Flesh and fur | 140 ms | 3 978 → 337 Hz | 65 → 35 ms | 99% |
| `hit_dragon` | Scales | 440 ms | 3 706 → 769 Hz | 95 → 90 ms | 72% |
| `hit_scale` | Steel on steel | 462 ms | 4 721 → 3 267 Hz | 110 → 130 ms | 0% |
| `hurt` | Voice | 225 ms | 3 113 → 1 615 Hz | 100 → 25 ms | 57% |
| `strike_wood` | Wood | 140 ms | new: 776 Hz | new: 45 ms | 43% |
| `strike_stone` | Stone | 330 ms | new: 3 032 Hz | new: 95 ms | 0% |
| `strike_metal` | Steel on steel | 1 800 ms | new: 2 043 Hz | new: 500 ms | 0% |
| `notice` | Voice | 280 ms | 3 447 → 2 283 Hz | 40 → 90 ms | 4% |
| `notice_hound` | Voice | 520 ms | 3 447 → 1 412 Hz | 40 → 55 ms | 12% |
| `guard_fall` | Heavy iron | 950 ms | 4 381 → 2 903 Hz | 160 → 190 ms | 4% |
| `yelp` | Voice | 450 ms | 3 657 → 1 733 Hz | 160 → 85 ms | 5% |

**`swing`: Tyra's sword through the air**

- In reality: A blade cutting through the air gives noise whose band rises and falls with the speed. It swells and dies away, without a click.
- Before: Noise for 120 ms with the peak at once, and the spectral centroid around 5 050 Hz. It sounded like a hiss.
- Now: Pink noise through a band that follows the speed of the swing, from 420 to 2 100 Hz and back. Four variants.

**`swing_heavy`: An ash soldier's heavier blow**

- In reality: A bigger blade with more force: deeper and longer, and the armour moves.
- Before: The same sound as Tyra's blow.
- Now: A deeper and longer whoosh, and the mail clinking.

**`swing_hound`: The hound lunges**

- In reality: A snarl and the jaws snapping shut.
- Before: No sound.
- Now: A snarl shaped by formants that wavers, and a hard click.

**`hit_armour`: Steel against an iron breastplate**

- In reality: First a sharp contact. Then the plate rings with uneven partials, and the blade rings, for several tenths of a second.
- Before: A square tone that fell from 900 to 500 Hz and rang for 60 ms.
- Now: The contact, the partials of the plate, the partials of the blade and a few sparks. Rings for about 300 ms.

**`hit_hound`: A blow on a hound**

- In reality: A dull thud in fur and flesh. Almost everything is low.
- Before: Noise and a sawtooth, with the spectral centroid around 4 000 Hz.
- Now: A sine thud that falls from 135 to 90 Hz, and dull noise.

**`hit_dragon`: A blow on the dragon's lowered head**

- In reality: The scales crack, the skull thuds, and the dragon grunts.
- Before: Noise and a sawtooth.
- Now: Crack, a deep thud and a short, low roar.

**`hit_scale`: The sword glances off the dragon's body**

- In reality: A sharp click, a scrape, and the blade rings.
- Before: A square tone.
- Now: Click, the partials of the blade and a scrape that glides downwards.

**`hurt`: Tyra is hit or falls**

- In reality: A blow through cloth and leather and a short breath of pain.
- Before: A sawtooth that fell from 320 to 180 Hz.
- Now: A dull thud and a groaning breath out shaped by the vowel "uh".

**`strike_wood`: The sword chops into wood**

- In reality: A solid knock, the resonance of the wood and splinters. Rings briefly.
- Before: Did not exist. A blow against a crate was not heard.
- Now: Knock, the partials of wood, a few splinters and a faint ring from the blade.

**`strike_stone`: The sword strikes stone**

- In reality: A hard clack, grit and a spark. The stone does not ring, but steel on stone is sharp.
- Before: Did not exist.
- Now: A hard clack, grit, a short ring from the blade and a thud.

**`strike_metal`: The sword strikes the anvil**

- In reality: Steel on steel: a long, bright clang. The anvil rings with its own partials for almost a second.
- Before: Did not exist.
- Now: The contact, the partials of the anvil (1 : 2 : 2.41 : 3 : 4.18 : 5.43) and the ring of the blade. Rings for about 500 ms.

**`notice`: An ash soldier spots Tyra**

- In reality: The armour rattles as it turns, and it grunts low.
- Before: Two square tones, like an alarm.
- Now: The mail clinks and a low grunt.

**`notice_hound`: A hound spots Tyra**

- In reality: A low, rumbling growl.
- Before: The same alarm as for the soldiers.
- Now: A growl around 85 Hz with formants and a fast tremble.

**`guard_fall`: An ash soldier falls apart**

- In reality: The plates crash to the ground, one after another, and the ash hisses.
- Before: Noise and a square tone that fell.
- Now: Six iron hits in a row, a thud and a hiss of ash.

**`yelp`: A hound dies**

- In reality: A high whine that falls, and the body falling.
- Before: A sawtooth that fell from 700 to 300 Hz.
- Now: A whine shaped by formants that falls, and a dull thud.

## The dragon

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `dragon_wake` | Roar | 1 300 ms | 2 626 → 957 Hz | 420 → 240 ms | 29% |
| `dragon_rage` | Roar | 1 500 ms | 2 921 → 978 Hz | 340 → 295 ms | 25% |
| `dragon_crouch` | Roar | 700 ms | 2 338 → 1 069 Hz | 180 → 35 ms | 28% |
| `dragon_inhale` | Fire | 620 ms | 4 117 → 2 576 Hz | 80 → 80 ms | 9% |
| `dragon_fire` | Fire | 1 600 ms | 3 595 → 1 790 Hz | 1 130 → 275 ms | 74% |
| `dragon_charge` | Heavy | 920 ms | 3 376 → 533 Hz | 80 → 60 ms | 97% |
| `dragon_thud` | Heavy | 760 ms | 3 003 → 380 Hz | 160 → 160 ms | 100% |
| `dragon_stunned` | Heavy | 1 200 ms | 3 361 → 771 Hz | 160 → 110 ms | 68% |
| `dragon_claw_raise` | Roar | 600 ms | 3 247 → 1 046 Hz | 300 → 65 ms | 30% |
| `dragon_claw` | Heavy | 390 ms | 2 765 → 716 Hz | 130 → 60 ms | 52% |
| `dragon_tail_coil` | Scales | 720 ms | 4 237 → 1 936 Hz | 145 → 10 ms | 17% |
| `dragon_tail` | Heavy | 530 ms | 4 831 → 551 Hz | 195 → 60 ms | 55% |
| `dragon_death` | Roar | 2 800 ms | 2 930 → 1 029 Hz | 710 → 295 ms | 29% |
| `dragon_takeoff` | Heavy | 1 350 ms | new: 1 113 Hz | new: 165 ms | 85% |
| `dragon_wings` | Heavy | 360 ms | new: 391 Hz | new: 100 ms | 87% |
| `dragon_strafe` | Fire | 1 700 ms | new: 1 539 Hz | new: 240 ms | 39% |
| `dragon_land` | Heavy | 680 ms | new: 499 Hz | new: 90 ms | 99% |

**`dragon_wake`: The dragon wakes**

- In reality: A deep growl that rises into a roar, and the ground shaking.
- Before: Two sawtooths.
- Now: A roar from a large throat: a rough, trembling fundamental with a subharmonic, four formants that glide, and a rumble.

**`dragon_rage`: The dragon's fury**

- In reality: A longer, rougher roar, louder than when it wakes.
- Before: Two sawtooths.
- Now: The same roar, louder and rougher, and a rumble.

**`dragon_crouch`: The dragon readies a charge**

- In reality: A low growl and scales rustling.
- Before: A sawtooth.
- Now: A low growl and scale rustle.

**`dragon_inhale`: The dragon draws breath**

- In reality: A rising rush of air sucked in, and a crackle deep in the throat.
- Before: Noise that swept.
- Now: Noise whose band rises from 300 to 1 400 Hz and cuts off abruptly, crackle and a rumble.

**`dragon_fire`: Dragon fire**

- In reality: First a deep "whoomph", then a roaring torrent of flames that rumbles and crackles.
- Before: White noise for 1.4 s, with the spectral centroid around 3 600 Hz. It sounded like a hiss, not like fire.
- Now: Brown and pink noise with varying turbulence, spitting crackle and a deep opening burst.

**`dragon_charge`: The dragon charges**

- In reality: Four huge steps that shake the ground, and scales rattling.
- Before: Three bursts of noise.
- Now: Four deep thuds with gravel, and a growl.

**`dragon_thud`: The dragon crashes into the edge of the field**

- In reality: A huge bang and falling debris.
- Before: Noise and a sine tone.
- Now: A deep thud that falls from 45 to 30 Hz, a bang and debris.

**`dragon_stunned`: The dragon runs into a stone**

- In reality: A crash and then a dazed, falling groan.
- Before: Noise and a sawtooth.
- Now: Crash, gravel and a roar that sinks.

**`dragon_claw_raise`: The dragon draws back its claw**

- In reality: A rising growl and a rustle of scales and leathery wings.
- Before: A sawtooth and noise.
- Now: A rising roar and rustle.

**`dragon_claw`: The claw rakes down**

- In reality: A heavy swish, tearing scrapes and the paw hitting the ground.
- Before: Noise and a sawtooth.
- Now: A deep swish, three tearing scrapes and a thud.

**`dragon_tail_coil`: The dragon coils its tail**

- In reality: The scales rustle faster and faster, and the dragon growls low.
- Before: Noise that swept and a sawtooth.
- Now: Rustle that grows denser and a low growl.

**`dragon_tail`: The tail sweeps**

- In reality: A huge swish that ends in a bang and a thud.
- Before: Noise, with the spectral centroid around 4 800 Hz.
- Now: A deep swish, a bang and a thud.

**`dragon_death`: The dragon dies**

- In reality: A long roar that sinks away, the body collapsing, and embers crackling.
- Before: A sawtooth that fell, and noise.
- Now: A roar that sinks from 95 to 30 Hz, a rumble and crackle.

**`dragon_takeoff`: The dragon takes off**

- In reality: Three huge wing beats that press the air down, and dust swirling.
- Before: Did not exist.
- Now: Three wing beats of dull noise and thud, and a swirling noise.

**`dragon_wings`: A wing beat in flight**

- In reality: A deep, dull beat of air.
- Before: Did not exist.
- Now: Dull noise below 420 Hz and a thud.

**`dragon_strafe`: The dragon breathes fire in flight**

- In reality: A roar over a torrent of flames.
- Before: Did not exist.
- Now: The noise and crackle of the fire, a roar, and soft saturation so that the peaks of the roar are rounded off.

**`dragon_land`: The dragon lands**

- In reality: The feet hit the ground, the wings fold, and debris falls.
- Before: Did not exist.
- Now: Two deep thuds, a wing beat and gravel.

## Music

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `music_title` | Music | 8 000 ms | 632 → 1 965 Hz | 250 → 615 ms | 74% |
| `music_win` | Music | 2 810 ms | 3 969 → 2 600 Hz | 145 → 460 ms | 0% |
| `music_gameover` | Music | 2 880 ms | 571 → 1 803 Hz | 670 → 755 ms | 87% |
| `music_key` | Music | 680 ms | 3 942 → 1 613 Hz | 75 → 240 ms | 0% |

**`music_title`: The title tune**

- In reality: A plucked lute over a soft drone.
- Before: A triangle wave.
- Now: A plucked string (Karplus–Strong: a burst of noise that circulates in a short, damped delay) over a drone.

**`music_win`: Victory**

- In reality: A bright fanfare on the lute, where the last notes ring like bells.
- Before: A square wave.
- Now: Plucked string, and bells with the partials of a bell.

**`music_gameover`: Defeat**

- In reality: Slow, low notes on the lute over a drone that fades away.
- Before: A triangle wave.
- Now: Plucked string and drone.

**`music_key`: A key fits**

- In reality: Three small bells.
- Before: A square wave.
- Now: Three bells.

## Ambience

| Sound | Category | Length | Brightness before → now | Decay before → now | Bass now |
|---|---|---|---|---|---|
| `amb_forest` | Ambience | 8 500 ms | 2 702 → 3 322 Hz | 3 620 → 7 630 ms | 22% |
| `amb_forest_night` | Ambience | 8 500 ms | 2 702 → 2 110 Hz | 3 620 → 1 805 ms | 30% |
| `amb_burnt` | Ambience | 8 500 ms | 2 886 → 2 181 Hz | 2 575 → 1 440 ms | 26% |
| `amb_field` | Ambience | 8 500 ms | 2 414 → 1 908 Hz | 1 450 → 3 235 ms | 37% |
| `amb_yard` | Ambience | 8 500 ms | 2 903 → 2 352 Hz | 3 470 → 485 ms | 20% |
| `amb_yard_night` | Ambience | 8 500 ms | 2 903 → 2 246 Hz | 3 470 → 1 365 ms | 23% |
| `amb_room` | Ambience | 8 500 ms | 2 295 → 279 Hz | 2 225 → 10 ms | 95% |
| `amb_cellar` | Ambience | 8 500 ms | 2 169 → 254 Hz | 2 805 → 140 ms | 98% |
| `amb_tower` | Ambience | 8 500 ms | 3 164 → 2 294 Hz | 115 → 5 505 ms | 16% |

**`amb_forest`: The forest by day**

- In reality: Wind in the spruces, leaves rustling, birds now and then.
- Before: 4 s of noise.
- Now: 8.5 s: wind with gusts, leaves and seven birdsongs.

**`amb_forest_night`: The forest at night**

- In reality: A faint wind, crickets and an owl far away.
- Before: The same as by day.
- Now: Wind, two crickets chirping in time, and an owl.

**`amb_burnt`: The Burnt Forest**

- In reality: Wind through dead trunks and embers crackling.
- Before: 4 s of noise.
- Now: Wind, crackle and a low rumble.

**`amb_field`: The Ash Field**

- In reality: Gusts of wind over open ground, embers ticking.
- Before: 4 s of noise.
- Now: Gusty wind and sparse crackles.

**`amb_yard`: The courtyard by day**

- In reality: Wind over the walls and crows far away.
- Before: 4 s of noise.
- Now: Wind and three crows.

**`amb_yard_night`: The courtyard at night**

- In reality: Wind over the walls and an owl.
- Before: The same as by day.
- Now: Wind and an owl.

**`amb_room`: A stone room**

- In reality: Still air with a low murmur, a drop now and then.
- Before: 4 s of noise with the spectral centroid around 2 300 Hz, too bright for a quiet room.
- Now: Brown noise below 220 Hz and two drops.

**`amb_cellar`: The Cellar**

- In reality: A deep, damp murmur, water dripping, a board creaking.
- Before: 4 s of noise with the spectral centroid around 2 200 Hz.
- Now: Brown noise below 160 Hz, four drops and a creak.

**`amb_tower`: A tower**

- In reality: The wind whistles through the arrow slits.
- Before: 4 s of noise.
- Now: Wind and two narrow bands that whistle and vary with the gusts.
