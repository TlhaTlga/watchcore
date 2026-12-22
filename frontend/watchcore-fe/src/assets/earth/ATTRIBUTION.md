# Earth Texture Attribution

Planet textures by [Solar System Scope](https://www.solarsystemscope.com/textures/), licensed under the [Creative Commons Attribution 4.0 International License](https://creativecommons.org/licenses/by/4.0/).

## Source files

- `day.webp`: `8k_earth_daymap.jpg`
- `night.webp`: `8k_earth_nightmap.jpg`
- `clouds.webp`: `8k_earth_clouds.jpg`
- `normal.webp`: `8k_earth_normal_map.tif`
- `specular.webp`: `8k_earth_specular_map.tif`

`fallback.webp` was generated with the built-in OpenAI image generation tool using the optimized day and night maps as visual references, then resized and converted to WebP. It is displayed only when WebGL is unavailable or its context is lost.

The source textures were resized and converted to WebP for use in WatchCore. All production maps are 2048 x 1024.
