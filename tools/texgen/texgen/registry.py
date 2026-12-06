"""Texture recipes register themselves here by output name (e.g. "block/case_side", relative to textures/)."""

RECIPES = {}
ANIMATIONS = {}


def texture(*names, animation=None):
    """Register a recipe. With several names the recipe is called once per name with the name's index.

    animation: the "animation" object of the texture's .mcmeta (e.g. {"frametime": 2}); the recipe then returns a
    vertical strip of 16x16 frames.
    """

    def wrap(fn):
        for i, name in enumerate(names):
            RECIPES[name] = (fn, i if len(names) > 1 else None)
            if animation is not None:
                ANIMATIONS[name] = animation
        return fn

    return wrap
