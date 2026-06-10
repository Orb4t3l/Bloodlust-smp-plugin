# BloodLust Recipe Config

BloodLust recipes are configured in `config.yml` under `recipes`.

Each item has one main recipe and can also have alternate recipes.

Supported configurable items:

- `bottle` - Blood Bottle
- `revive` - Death Revive
- `core` - Blood Moon Core

## Recipe Format

```yml
recipes:
  revive:
    enabled: true
    display-name: "Death Revive"
    shape:
      - "BNB"
      - "NXN"
      - "BNB"
    ingredients:
      B: BLOOD_BOTTLE
      N: NETHERITE_INGOT
      X: BEACON
    alternates: {}
```

Rules:

- `shape` must have exactly 3 rows.
- Each row must have exactly 3 characters.
- Use spaces for empty crafting slots, for example `" B "`.
- Every non-space character used in `shape` must be listed in `ingredients`.
- Vanilla ingredients use Bukkit material names like `DIAMOND_BLOCK`, `NETHER_STAR`, or `TOTEM_OF_UNDYING`.
- Custom BloodLust ingredients are `BLOOD_BOTTLE`, `DEATH_REVIVE`, and `BLOOD_MOON_CORE`.
- Restart the server after changing recipes.

## Alternate Recipes

Add extra recipes under `alternates`.

```yml
recipes:
  revive:
    enabled: true
    display-name: "Death Revive"
    shape:
      - "BNB"
      - "NXN"
      - "BNB"
    ingredients:
      B: BLOOD_BOTTLE
      N: NETHERITE_INGOT
      X: BEACON

    alternates:
      nether-star:
        enabled: true
        shape:
          - "BBB"
          - "BSB"
          - "BBB"
        ingredients:
          B: BLOOD_BOTTLE
          S: NETHER_STAR

      totem:
        enabled: true
        shape:
          - "BTB"
          - "TBT"
          - "BTB"
        ingredients:
          B: BLOOD_BOTTLE
          T: TOTEM_OF_UNDYING
```

In this example:

- `/bl recipe revive` shows the main recipe.
- `/bl recipe revive 1` also shows the main recipe.
- `/bl recipe revive 2` shows the `nether-star` alternate.
- `/bl recipe revive 3` shows the `totem` alternate.

## Disable A Recipe

Disable the whole item recipe:

```yml
recipes:
  core:
    enabled: false
```

Disable only one alternate:

```yml
recipes:
  revive:
    alternates:
      nether-star:
        enabled: false
```
