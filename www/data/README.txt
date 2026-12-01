Built-in food data (loaded by www/index.html at startup). See docs/EDIT_FOODS_FA.md for a step by step guide.

Format: {"version":1,"items":[ {...}, ... ]}
Each item (all nutrient values are per 100 g or per 100 ml):
  id   unique and STABLE string, for example "s35". Never change or reuse an id: favorites rely on it.
  n    name        c category: one of the chips defined in www/index.html
  u    unit: the Persian word for gram or milliliter
  k    kcal   cb carbohydrate (g)   s sugar (g)   p protein (g)
  na   salt (g)   fat total fat (g)   sat saturated fat (g)   fib fiber (g)
  pw   optional: weight of one piece in grams
  nd   optional: list of keys that are unknown, shown as a dash (for example ["s"])
  src  optional: source note
  en   optional: English name, also searched
