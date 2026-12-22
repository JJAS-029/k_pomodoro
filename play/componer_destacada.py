# Imagen destacada de Google Play (1024x500) con el mismo estilo que las capturas: azul del ícono,
# brillo verde, la letra de la app y el recipiente de la pantalla del temporizador.
# Uso: python play/componer_destacada.py <carpeta con es/ y en/ de capturas 1080x2400 del emulador>
# Toma el recipiente de <carpeta>/es/1_timer.png (sin texto, sirve para los dos idiomas) y deja
# play/listing/<idioma>/feature-graphic.png.
import os
import sys
from PIL import Image, ImageDraw, ImageFilter

from componer_capturas import FONDO_ABAJO, FONDO_ARRIBA, RAIZ, SUBTITULO, TITULO, fuente

W, H = 1024, 500

TEXTOS = {
    'es-419': ('Tu enfoque se vuelve química', 'Cada 25 min de enfoque ganas un elemento de la tabla periódica.'),
    'en-US': ('Turn focus into chemistry', 'Every 25 min of focus earns you an element of the periodic table.'),
}

# Recuadro del recipiente en la captura del temporizador (1080x2400)
RECIPIENTE = (200, 180, 880, 1150)


def lineas(d, texto, f, ancho):
    """Parte el texto en líneas que caben en `ancho`."""
    salida, actual = [], ''
    for palabra in texto.split():
        prueba = f'{actual} {palabra}'.strip()
        if d.textlength(prueba, font=f) <= ancho:
            actual = prueba
        else:
            salida.append(actual)
            actual = palabra
    return salida + [actual]


def fondo():
    im = Image.new('RGB', (W, H), FONDO_ARRIBA)
    d = ImageDraw.Draw(im)
    for x in range(W):
        t = x / W
        d.line((x, 0, x, H), fill=tuple(round(a + (b - a) * t) for a, b in zip(FONDO_ARRIBA, FONDO_ABAJO)))
    brillo = Image.new('L', (W, H), 0)
    ImageDraw.Draw(brillo).ellipse((640, 60, 1000, 520), fill=90)
    im.paste((60, 200, 90), (0, 0), brillo.filter(ImageFilter.GaussianBlur(90)))
    return im


def componer(timer, titulo, subtitulo):
    im = fondo()
    d = ImageDraw.Draw(im)
    # Ícono y nombre
    icono = Image.open(os.path.join(RAIZ, 'play/icon-512.png')).convert('RGB').resize((88, 88), Image.LANCZOS)
    mascara = Image.new('L', icono.size, 0)
    ImageDraw.Draw(mascara).rounded_rectangle((0, 0, 87, 87), 22, fill=255)
    im.paste(icono, (64, 70), mascara)
    d.text((172, 82), 'Lab Pomodoro', font=fuente(52, 700), fill=TITULO)
    # Mensaje: título verde y subtítulo en dos líneas, lejos de los bordes
    tam = 44
    while d.textlength(titulo, font=fuente(tam, 700)) > 560:
        tam -= 1
    f1, f2 = fuente(tam, 700), fuente(28, 400)
    d.text((64, 226), titulo, font=f1, fill=SUBTITULO)
    y = 226 + tam + 22
    for linea in lineas(d, subtitulo, f2, 540):
        d.text((64, y), linea, font=f2, fill=(205, 212, 228))
        y += 38
    # Recipiente con el fondo de la app, en una tarjeta redondeada
    rec = timer.convert('RGB').crop(RECIPIENTE)
    alto = 400
    rec = rec.resize((round(rec.width * alto / rec.height), alto), Image.LANCZOS)
    x, y = W - rec.width - 64, (H - alto) // 2
    sombra = Image.new('L', (W, H), 0)
    ImageDraw.Draw(sombra).rounded_rectangle((x, y + 10, x + rec.width, y + alto + 10), 36, fill=120)
    im.paste((0, 0, 0), (0, 0), sombra.filter(ImageFilter.GaussianBlur(18)))
    mascara = Image.new('L', rec.size, 0)
    ImageDraw.Draw(mascara).rounded_rectangle((0, 0, rec.width - 1, alto - 1), 36, fill=255)
    im.paste(rec, (x, y), mascara)
    ImageDraw.Draw(im).rounded_rectangle((x, y, x + rec.width - 1, y + alto - 1), 36, outline=(70, 80, 100), width=2)
    return im


if __name__ == '__main__':
    entrada = sys.argv[1]
    timer = Image.open(os.path.join(entrada, 'es', '1_timer.png'))
    assert timer.size == (1080, 2400), timer.size
    for idioma in ('es-419', 'en-US'):
        destino = os.path.join(RAIZ, 'play/listing', idioma, 'feature-graphic.png')
        componer(timer, *TEXTOS[idioma]).save(destino, optimize=True)
    print('listo')
