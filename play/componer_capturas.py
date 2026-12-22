# Capturas para Google Play: título, subtítulo y el teléfono enmarcado sobre el azul del ícono.
# Uso: python play/componer_capturas.py <carpeta con es/ y en/ de capturas 1080x2400 del emulador>
# Nombres de entrada: 1_timer, 3_plan, 4_table, 5_element, 6_synth, 7_glass, 8_year, 9_medals.
# Sale en play/listing/{es-419,en-US}/screenshots/ a 1080x1920 (16:9, lo que Play acepta).
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

RAIZ = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FUENTE = os.path.join(RAIZ, 'android/app/src/main/res/font/space_grotesk.ttf')
W, H = 1080, 1920

# Azul marino del ícono, con un brillo verde abajo como el líquido; títulos en blanco y verde de la app
FONDO_ARRIBA, FONDO_ABAJO = (14, 26, 46), (30, 51, 80)
TITULO, SUBTITULO = (245, 247, 255), (170, 240, 150)

TEXTOS = {
    'es-419': [
        ('1_timer', 'Tu enfoque se vuelve química', 'Cada 25 min de enfoque ganas un elemento'),
        ('4_table', 'Completa la tabla periódica', '118 elementos por descubrir'),
        ('3_plan', 'Arma tu plan en segundos', 'Plantillas, horas, descansos y etiquetas'),
        ('5_element', 'Conoce cada elemento', 'Datos reales y cómo se ve en tu recipiente'),
        ('6_synth', 'Fusiona y crea sintéticos', 'Suma números atómicos en el sintetizador'),
        ('7_glass', 'Equipa tu laboratorio', 'Cambia repetidos por recipientes y mecheros'),
        ('8_year', 'Tu año de enfoque', 'Cada día de un vistazo, y tu diario'),
        ('9_medals', 'Retos semanales y medallas', 'Cumple retos y gana elementos raros'),
    ],
    'en-US': [
        ('1_timer', 'Turn focus into chemistry', 'Every 25 min of focus earns an element'),
        ('4_table', 'Complete the periodic table', '118 elements to discover'),
        ('3_plan', 'Plan your session in seconds', 'Templates, hours, breaks and tags'),
        ('5_element', 'Get to know every element', 'Real data and how it looks in your vessel'),
        ('6_synth', 'Fuse elements, make new ones', 'Add atomic numbers in the synthesizer'),
        ('7_glass', 'Upgrade your lab', 'Trade duplicates for vessels and burners'),
        ('8_year', 'Your year of focus', 'Every day at a glance, plus your journal'),
        ('9_medals', 'Weekly challenges & medals', 'Complete challenges, earn rare elements'),
    ],
}
# Nombre final en la ficha (orden de Play)
SALIDA = {'1_timer': '1_timer', '4_table': '2_table', '3_plan': '3_plan', '5_element': '4_element',
          '6_synth': '5_synth', '7_glass': '6_glass', '8_year': '7_year', '9_medals': '8_medals'}


def fuente(tam, peso):
    f = ImageFont.truetype(FUENTE, tam)
    f.set_variation_by_axes([peso])
    return f


def texto_que_cabe(d, texto, tam, peso, max_ancho=W - 96):
    """La letra más grande (hasta `tam`) con la que el texto cabe en una línea."""
    while True:
        f = fuente(tam, peso)
        if d.textlength(texto, font=f) <= max_ancho or tam <= 30:
            return f
        tam -= 2


def fondo():
    im = Image.new('RGB', (W, H), FONDO_ARRIBA)
    d = ImageDraw.Draw(im)
    for y in range(H):
        t = y / H
        d.line((0, y, W, y), fill=tuple(round(a + (b - a) * t) for a, b in zip(FONDO_ARRIBA, FONDO_ABAJO)))
    # Brillo verde suave detrás del teléfono
    brillo = Image.new('L', (W, H), 0)
    ImageDraw.Draw(brillo).ellipse((140, 900, 940, 1900), fill=70)
    brillo = brillo.filter(ImageFilter.GaussianBlur(160))
    im.paste((60, 200, 90), (0, 0), brillo)
    return im


def componer(captura, titulo, subtitulo):
    im = fondo()
    d = ImageDraw.Draw(im)
    f1 = texto_que_cabe(d, titulo, 66, 700)
    f2 = texto_que_cabe(d, subtitulo, 40, 400)
    for texto, f, y, color in ((titulo, f1, 92, TITULO), (subtitulo, f2, 188, SUBTITULO)):
        w = d.textlength(texto, font=f)
        d.text(((W - w) / 2, y), texto, font=f, fill=color)
    # Teléfono: 880 de ancho, sale por abajo
    pw, x, y = 880, 100, 300
    cap = captura.convert('RGB')
    cap = cap.resize((pw, round(cap.height * pw / cap.width)), Image.LANCZOS)
    cap = cap.crop((0, 0, pw, min(H - y + 60, cap.height)))
    marco = 18
    sombra = Image.new('L', (W, H), 0)
    ImageDraw.Draw(sombra).rounded_rectangle((x - marco, y - marco + 14, x + pw + marco, H + 200), 72, fill=110)
    sombra = sombra.filter(ImageFilter.GaussianBlur(28))
    im.paste((0, 0, 0), (0, 0), sombra)
    ImageDraw.Draw(im).rounded_rectangle((x - marco, y - marco, x + pw + marco, H + 200), 72, fill=(22, 24, 30),
                                         outline=(70, 80, 100), width=3)
    mascara = Image.new('L', cap.size, 0)
    ImageDraw.Draw(mascara).rounded_rectangle((0, 0, cap.width, cap.height + 200), 56, fill=255)
    im.paste(cap, (x, y), mascara)
    return im


if __name__ == '__main__':
    entrada = sys.argv[1]
    for idioma, carpeta in (('es-419', 'es'), ('en-US', 'en')):
        destino = os.path.join(RAIZ, 'play/listing', idioma, 'screenshots')
        for nombre, titulo, subtitulo in TEXTOS[idioma]:
            captura = Image.open(os.path.join(entrada, carpeta, nombre + '.png'))
            assert captura.size == (1080, 2400), (nombre, captura.size)
            componer(captura, titulo, subtitulo).save(os.path.join(destino, SALIDA[nombre] + '.png'), optimize=True)
    print('listo')
