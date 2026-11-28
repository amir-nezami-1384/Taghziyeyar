Built-in food data (loaded by www/index.html at startup).

Format: {"version":1,"items":[ {...}, ... ]}
Each item (all nutrient values are per 100 g or per 100 ml):
  id   unique and STABLE string. Never change or reuse an id: favorites and the
       "pieces" feature rely on it. Add new items with new ids (for example "f0001").
  n    name       c  category (see the categories in www/index.html)
  u    unit: the Persian word for gram or milliliter
  k    kcal   cb carbohydrate (g)   s sugar (g)   p protein (g)
  na   salt (g)   fat total fat (g)   sat saturated fat (g)   fib fiber (g)
  pw   optional: weight of one piece in grams
  src  optional: source note (for example "USDA FDC 170000")
