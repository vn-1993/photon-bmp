# Documentación y Demos de Photon BMP

Esta carpeta conecta directamente con el menú de la app **sin necesidad de recompilar ni subir una nueva versión**.

## 1. Enlaces al Manual de Usuario y Video Tutorial (`docs/links.json`)

Abre [links.json](links.json) y pega tus enlaces públicos (de Google Drive, YouTube, GitHub o tu sitio web):

```json
{
  "manual_url": "https://drive.google.com/file/d/TU_ID_DEL_MANUAL/view?usp=sharing",
  "video_tutorial_url": "https://drive.google.com/file/d/TU_ID_DEL_VIDEO/view?usp=sharing"
}
```

- Mientras un campo esté vacío (`""`), la opción correspondiente permanece **oculta/desactivada** en el menú hamburguesa.
- En cuanto pegues un enlace válido y guardes el commit en GitHub (`main`), la app detecta el enlace automáticamente y activa el botón en el menú.

## 2. GIFs animados por herramienta (`docs/tools/<id>/demo.gif`)

Cada subcarpeta dentro de `docs/tools/` corresponde a una herramienta de Photon BMP.
Cuando quieras añadir una demostración visual:

1. Graba o exporta un clip corto en formato **GIF** (ideal: menos de 2 MB).
2. Renómbralo exactamente como `demo.gif`.
3. Súbelo dentro de la carpeta de la herramienta, por ejemplo:
   - `docs/tools/curve/demo.gif`
   - `docs/tools/perfection/demo.gif`
   - `docs/tools/vectorize/demo.gif`
   - `docs/tools/crop/demo.gif`

Cuando un usuario **mantenga presionado** el icono de esa herramienta dentro de Photon BMP, la app mostrará automáticamente su explicación y, si existe `demo.gif` en esa carpeta, lo reproducirá animado. Si la carpeta está vacía, solo se mostrará la explicación en texto de forma limpia.

### Carpetas disponibles

| Carpeta | Herramienta |
|---|---|
| `select` | Selección |
| `area` | Selección de Área |
| `pan` | Mover Lienzo |
| `freehand` | Trazo / Lápiz |
| `line` | Línea Recta |
| `curve` | Curva Bézier |
| `fill` | Bote de Pintura |
| `fill_color` | Reemplazar Color |
| `eyedropper` | Gotero |
| `contour` | Contorno |
| `rect` | Rectángulo |
| `ellipse` | Elipse / Círculo |
| `triangle` | Triángulo |
| `patterns` | Patrones |
| `layers` | Capas |
| `stroke` | Grosor y Relleno |
| `perfection` | Perfección (Auto + Capas) |
| `vectorize` | Vectorizar (PowerTRACE) |
| `crop` | Recortar Lienzo |
| `cleanup` | Refinar Bordes (De-jag / H-V / 8S) |
