#!/usr/bin/env python3
"""Genera los assets gráficos para Google Play (docs/playstore/img).

Reproducible:  python3 generar-assets.py
Requiere: Pillow (pip install pillow) y fuentes Roboto en ~/.local/share/fonts.

Produce:
  img/icono-512.png                 — icono de Play Store (512×512, 32-bit)
  img/grafico-destacado-1024x500.png — feature graphic
  img/capturas/captura-0*.png       — 5 capturas 1080×1920
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).parent / "img"
SHOTS = OUT / "capturas"
OUT.mkdir(parents=True, exist_ok=True)
SHOTS.mkdir(parents=True, exist_ok=True)

# ===== Paleta de la app (ui/theme/Color.kt) =====
EMERALD = "#059669"
EMERALD_BRIGHT = "#10B981"
EMERALD_DEEP = "#064E3B"
MINT = "#D1FAE5"
PARALLEL_ORANGE = "#F97316"
OFFICIAL_BLUE = "#3B82F6"
GAP_AMBER = "#D97706"
SLATE50 = "#F8FAFC"
SLATE100 = "#F1F5F9"
SLATE300 = "#CBD5E1"
SLATE500 = "#64748B"
SLATE700 = "#334155"
SLATE900 = "#0F172A"
WHITE = "#FFFFFF"

FONT_DIR = Path.home() / ".local/share/fonts"


def font(weight: str, size: int) -> ImageFont.FreeTypeFont:
    for candidate in [
        FONT_DIR / f"Roboto-{weight}.ttf",
        FONT_DIR / "Roboto-Regular.ttf",
        Path("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"),
    ]:
        if candidate.exists():
            return ImageFont.truetype(str(candidate), size)
    raise SystemExit(f"No se encontró la fuente Roboto-{weight}")


def rounded(draw: ImageDraw.ImageDraw, box, radius, fill=None, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def centered_text(draw, xy, text, fnt, fill, anchor="mm"):
    draw.text(xy, text, font=fnt, fill=fill, anchor=anchor)


# ---------------------------------------------------------------------------
# 1) ICONO 512×512 — réplica del icono adaptativo (fondo esmeralda + flechas)
# ---------------------------------------------------------------------------
def make_icon() -> None:
    S = 512
    img = Image.new("RGB", (S, S), EMERALD)
    d = ImageDraw.Draw(img, "RGBA")

    # Círculo superpuesto (como ic_launcher_background: #047857 al 35%)
    d.ellipse((-S // 4, -S // 4, S + S // 4, S + S // 4), fill=(4, 120, 87, 89))

    # Anillo blanco (círculos concéntricos del foreground)
    cx = cy = S // 2
    r_out, r_in = 118, 94
    d.ellipse((cx - r_out, cy - r_out, cx + r_out, cy + r_out), fill=WHITE)
    d.ellipse((cx - r_in, cy - r_in, cx + r_in, cy + r_in), fill=EMERALD)

    # Flechas de intercambio (paths del foreground, escala ×512/108 ≈ 4.74)
    k = S / 108.0
    def x(v): return v * k
    def y(v): return v * k

    arrow = WHITE
    # Flecha superior →(derecha): rect y43-47 x40-60 + punta x60-68
    d.rectangle((x(40), y(43), x(60), y(47)), fill=arrow)
    d.polygon([(x(60), y(40)), (x(68), y(45)), (x(60), y(50))], fill=arrow)
    # Flecha inferior ←(izquierda): rect y61-65 x48-68 + punta x40-48
    d.rectangle((x(48), y(61), x(68), y(65)), fill=arrow)
    d.polygon([(x(48), y(58)), (x(40), y(63)), (x(48), y(68))], fill=arrow)

    img.save(OUT / "icono-512.png")
    print("icono-512.png", img.size)


# ---------------------------------------------------------------------------
# 2) GRÁFICO DESTACADO 1024×500
# ---------------------------------------------------------------------------
def make_feature() -> None:
    W, H = 1024, 500
    img = Image.new("RGB", (W, H), EMERALD_DEEP)
    d = ImageDraw.Draw(img, "RGBA")

    # Degradado diagonal esmeralda
    for i in range(H):
        t = i / H
        r = int(0x06 + (0x05 - 0x06) * t)
        g = int(0x4E + (0x96 - 0x4E) * t)
        b = int(0x3B + (0x69 - 0x3B) * t)
        d.line([(0, i), (W, i)], fill=(r, g, b))

    # Círculos decorativos sutiles (identidad del icono)
    d.ellipse((760, -160, 1220, 300), fill=(16, 185, 129, 40))
    d.ellipse((840, 320, 1160, 640), fill=(4, 120, 87, 60))

    # Título y subtítulo
    d.text((64, 132), "Dólar Paralelo", font=font("Black", 104), fill=WHITE)
    d.text((64, 262), "Oficial · Paralelo · Brecha · Conversor", font=font("Medium", 46), fill="#A7F3D0")

    # Chips de monedas
    chips = ["Bs", "S/", "$", "R$"]
    fx, fy, fh = 64, 350, 72
    for chip in chips:
        w = d.textlength(chip, font=font("Bold", 40)) + 56
        rounded(d, (fx, fy, fx + w, fy + fh), fh // 2, outline=WHITE, width=3)
        centered_text(d, (fx + w / 2, fy + fh / 2), chip, font("Bold", 40), WHITE)
        fx += w + 24

    # Flechas de intercambio grandes a la derecha
    ay = 130
    d.rectangle((780, ay, 900, ay + 26), fill=WHITE)
    d.polygon([(900, ay - 14), (944, ay + 13), (900, ay + 40)], fill=WHITE)
    by = 330
    d.rectangle((824, by, 944, by + 26), fill=WHITE)
    d.polygon([(824, by - 14), (780, by + 13), (824, by + 40)], fill=WHITE)

    img.save(OUT / "grafico-destacado-1024x500.png")
    print("grafico-destacado-1024x500.png", img.size)


# ---------------------------------------------------------------------------
# 3) CAPTURAS 1080×1920 — maquetas fieles de las pantallas de la app
# ---------------------------------------------------------------------------
SW, SH = 1080, 1920
PAD = 56


def new_shot(bg=SLATE50):
    img = Image.new("RGB", (SW, SH), bg)
    return img, ImageDraw.Draw(img)


def status_bar(d):
    centered_text(d, (92, 42), "12:30", font("Medium", 34), SLATE900, anchor="lm")
    # Señal / wifi / batería simplificados
    x = SW - 60
    d.rectangle((x - 74, 30, x - 34, 54), outline=SLATE900, width=4)  # batería
    d.rectangle((x - 70, 34, x - 48, 50), fill=SLATE900)
    d.arc((x - 152, 26, x - 84, 94), 200, 340, fill=SLATE900, width=5)  # wifi
    for i in range(4):  # señal
        h = 10 + i * 8
        d.rectangle((x - 230 + i * 16, 54 - h, x - 222 + i * 16, 54), fill=SLATE900)


def top_bar(d, title, chip=None):
    status_bar(d)
    d.text((PAD, 108), title, font=font("Bold", 52), fill=SLATE900)
    if chip:
        w = d.textlength(chip, font=font("Medium", 34)) + 84
        box = (SW - PAD - w, 88, SW - PAD, 156)
        rounded(d, box, 34, fill=WHITE, outline=SLATE300, width=3)
        centered_text(d, ((box[0] + box[2]) / 2, 120), chip, font("Medium", 34), SLATE700)
        # flechita del dropdown
        ax = box[2] - 36
        d.polygon([(ax - 12, 116), (ax + 12, 116), (ax, 132)], fill=SLATE700)


def footer_caption(d, text):
    box_h = 96
    box = ((SW - d.textlength(text, font=font("Bold", 40)) - 120) / 2,
           SH - 150, (SW + d.textlength(text, font=font("Bold", 40)) + 120) / 2, SH - 150 + box_h)
    rounded(d, box, 48, fill=SLATE900)
    centered_text(d, ((box[0] + box[2]) / 2, (box[1] + box[3]) / 2), text, font("Bold", 40), WHITE)


def rate_card(d, box, title, value, subtitle, color):
    rounded(d, box, 36, fill=WHITE, outline=SLATE300, width=3)
    x0, y0, _, _ = box
    d.text((x0 + 40, y0 + 40), title, font=font("Medium", 32), fill=SLATE500)
    d.text((x0 + 40, y0 + 92), value, font=font("Black", 74), fill=color)
    d.text((x0 + 40, y0 + 196), subtitle, font=font("Regular", 30), fill=SLATE500)


def shot_rates():
    img, d = new_shot()
    top_bar(d, "Dólar Paralelo Bolivia", chip="BOB · Bolivia")
    d.text((PAD, 200), "Actualizado: 20 nov 2026, 09:41", font=font("Regular", 34), fill=SLATE500)

    w = (SW - PAD * 2 - 24) / 2
    rate_card(d, (PAD, 280, PAD + w, 500), "Paralelo (prom.)", "11,94", "USDT P2P: 11,94", PARALLEL_ORANGE)
    rate_card(d, (PAD + w + 24, 280, SW - PAD, 500), "Oficial BCB", "11,75", "Vigente: 2026-11-20", OFFICIAL_BLUE)

    # Tarjeta de brecha (enfática, fondo menta)
    rounded(d, (PAD, 540, SW - PAD, 760), 36, fill=MINT)
    d.text((PAD + 40, 580), "Brecha cambiaria", font=font("Medium", 34), fill=SLATE700)
    d.text((PAD + 40, 632), "+1,6%", font=font("Black", 84), fill=GAP_AMBER)
    d.text((PAD + 40, 716), "El mercado paralelo sobre el tipo de cambio oficial", font=font("Regular", 28), fill=SLATE500)

    # Botón tonal "Actualizar dólar oficial"
    rounded(d, (PAD, 810, SW - PAD, 922), 56, fill=MINT)
    d.arc((PAD + 36, 850, PAD + 92, 906), 300, 220, fill=EMERALD_DEEP, width=6)
    d.polygon([(PAD + 74, 846), (PAD + 96, 858), (PAD + 74, 866)], fill=EMERALD_DEEP)
    d.text((PAD + 120, 866), "Actualizar dólar oficial (BCB)", font=font("Medium", 36), fill=EMERALD_DEEP, anchor="lm")

    footer_caption(d, "Tasas en vivo: oficial y paralelo")
    img.save(SHOTS / "captura-01-cotizaciones.png")
    print("captura-01-cotizaciones.png", img.size)


def shot_converter():
    img, d = new_shot()
    top_bar(d, "Dólar Paralelo Bolivia", chip="BOB · Bolivia")

    # Tarjeta del conversor
    rounded(d, (PAD, 240, SW - PAD, 560), 36, fill=WHITE, outline=SLATE300, width=3)
    d.text((PAD + 40, 280), "Conversor rápido", font=font("Bold", 44), fill=SLATE900)
    d.text((PAD + 40, 344), "BOB  →  USD", font=font("Medium", 38), fill=SLATE500)
    # Botón swap
    sb = (SW - PAD - 130, 276, SW - PAD - 30, 376)
    rounded(d, sb, 50, fill=SLATE100)
    scx, scy = ((sb[0] + sb[2]) / 2, (sb[1] + sb[3]) / 2)
    d.rectangle((scx - 28, scy - 18, scx + 8, scy - 4), fill=SLATE700)
    d.polygon([(scx + 8, scy - 26), (scx + 28, scy - 11), (scx + 8, scy + 4)], fill=SLATE700)
    d.rectangle((scx - 8, scy + 4, scx + 28, scy + 18), fill=SLATE700)
    d.polygon([(scx - 8, scy - 4), (scx - 28, scy + 11), (scx - 8, scy + 26)], fill=SLATE700)
    # Campo monto
    rounded(d, (PAD + 40, 410, SW - PAD - 40, 516), 24, outline=OFFICIAL_BLUE, width=4)
    d.text((PAD + 68, 436), "Monto en BOB", font=font("Regular", 28), fill=SLATE500)
    d.text((PAD + 68, 468), "100", font=font("Bold", 44), fill=SLATE900)
    d.text((SW - PAD - 110, 476), "BOB", font=font("Medium", 34), fill=SLATE500, anchor="lm")

    # Tarjeta de resultados
    rounded(d, (PAD, 600, SW - PAD, 1040), 36, fill=MINT)
    d.text((PAD + 40, 640), "Resultado (BOB → USD)", font=font("Bold", 42), fill=SLATE900)
    d.text((PAD + 40, 716), "Tasa oficial (11,75)", font=font("Regular", 34), fill=SLATE700)
    d.text((SW - PAD - 40, 716), "8,51 USD", font=font("Bold", 40), fill=OFFICIAL_BLUE, anchor="rm")
    d.text((PAD + 40, 796), "Tasa paralela (11,94)", font=font("Regular", 34), fill=SLATE700)
    d.text((SW - PAD - 40, 796), "8,37 USD", font=font("Bold", 40), fill=PARALLEL_ORANGE, anchor="rm")
    d.line((PAD + 40, 876, SW - PAD - 40, 876), fill=SLATE300, width=3)
    d.text((PAD + 40, 920), "Diferencia a tu favor: 0,14 USD\nusando el mercado paralelo",
           font=font("Regular", 32), fill=SLATE700, spacing=12)

    footer_caption(d, "Convierte con tasa oficial o paralela")
    img.save(SHOTS / "captura-02-conversor.png")
    print("captura-02-conversor.png", img.size)


def shot_regions():
    img, d = new_shot()
    top_bar(d, "Dólar Paralelo Perú", chip="PEN · Perú")

    # Menú desplegable abierto con los 6 países
    menu = (SW - PAD - 720, 180, SW - 40, 180 + 6 * 104 + 24)
    rounded(d, menu, 28, fill=WHITE, outline=SLATE300, width=3)
    regions = [
        ("Bolivia", "Bs · BOB", False),
        ("Perú", "S/ · PEN", True),
        ("Argentina", "$ · ARS", False),
        ("Colombia", "$ · COP", False),
        ("México", "$ · MXN", False),
        ("Brasil", "R$ · BRL", False),
    ]
    my = menu[1] + 12
    for name, cur, selected in regions:
        row = (menu[0] + 12, my, menu[2] - 12, my + 104 - 12)
        if selected:
            rounded(d, row, 20, fill=MINT)
        # Palomita (izquierda) + nombre, moneda anclada al borde derecho.
        if selected:
            cx, cy = row[0] + 60, my + 46
            d.line((cx - 18, cy + 4, cx - 4, cy + 18), fill=EMERALD, width=8)
            d.line((cx - 4, cy + 18, cx + 22, cy - 14), fill=EMERALD, width=8)
        d.text((row[0] + 112, my + 46), name, font=font("Medium", 38), fill=SLATE900, anchor="lm")
        d.text((row[2] - 32, my + 46), cur, font=font("Regular", 34), fill=SLATE500, anchor="rm")
        my += 104

    # Mini tarjetas de Perú
    w = (SW - PAD * 2 - 24) / 2
    rate_card(d, (PAD, 900, PAD + w, 1120), "Paralelo (prom.)", "3,49", "USDT P2P: 3,49", PARALLEL_ORANGE)
    rate_card(d, (PAD + w + 24, 900, SW - PAD, 1120), "Oficial", "3,74", "Referencia", OFFICIAL_BLUE)
    rounded(d, (PAD, 1160, SW - PAD, 1330), 36, fill=MINT)
    d.text((PAD + 40, 1200), "Brecha cambiaria", font=font("Medium", 34), fill=SLATE700)
    d.text((PAD + 40, 1248), "−6,7%", font=font("Black", 72), fill=OFFICIAL_BLUE)

    footer_caption(d, "Moneda configurable: 6 países")
    img.save(SHOTS / "captura-03-multi-moneda.png")
    print("captura-03-multi-moneda.png", img.size)


def shot_calculator():
    img, d = new_shot()
    top_bar(d, "Calculadora de Reposición")
    # Flecha atrás en la top bar
    d.polygon([(28, 108), (64, 88), (64, 128)], fill=SLATE900)
    d.rectangle((56, 102, 96, 114), fill=SLATE900)

    d.text((PAD, 200), "Calcula el precio de venta en Bolivia a partir\nde tu costo en dólares.",
           font=font("Regular", 34), fill=SLATE500, spacing=10)

    fields = [
        ("Costo del producto", "100", "USD"),
        ("Tasa de cambio", "11,94", "BOB/USD"),
        ("Comisión P2P / bancaria", "1,5", "%"),
        ("Margen de ganancia deseado", "25", "%"),
    ]
    y = 300
    for label, value, suffix in fields:
        rounded(d, (PAD, y, SW - PAD, y + 150), 24, outline=SLATE300, width=3)
        d.text((PAD + 32, y + 26), label, font=font("Regular", 28), fill=SLATE500)
        d.text((PAD + 32, y + 74), value, font=font("Bold", 44), fill=SLATE900)
        d.text((SW - PAD - 32, y + 94), suffix, font=font("Medium", 32), fill=SLATE500, anchor="rm")
        y += 170

    # Tarjeta de resultado
    rounded(d, (PAD, 1000, SW - PAD, 1480), 36, fill=MINT)
    d.text((PAD + 40, 1040), "Precio de venta sugerido", font=font("Medium", 34), fill=SLATE700)
    d.text((PAD + 40, 1092), "Bs 1.615,88", font=font("Black", 92), fill=EMERALD_DEEP)
    d.line((PAD + 40, 1210, SW - PAD - 40, 1210), fill=SLATE300, width=3)
    d.text((PAD + 40, 1250), "Utilidad neta", font=font("Regular", 34), fill=SLATE700)
    d.text((SW - PAD - 40, 1250), "Bs 403,97", font=font("Bold", 40), fill=EMERALD, anchor="rm")
    d.text((PAD + 40, 1320), "Punto de equilibrio", font=font("Regular", 34), fill=SLATE700)
    d.text((SW - PAD - 40, 1320), "Bs 1.211,91", font=font("Bold", 40), fill=SLATE700, anchor="rm")
    d.text((PAD + 40, 1390), "Fórmula: ((Costo × Tasa) × (1 + Comisión%)) ÷ (1 − Margen%)",
           font=font("Regular", 26), fill=SLATE500)

    # Botón compartir
    rounded(d, (PAD, 1530, SW - PAD, 1642), 56, fill=EMERALD)
    # Ícono compartir (nodo + líneas)
    ix, iy = PAD + 72, 1586
    d.ellipse((ix - 12, iy - 12, ix + 12, iy + 12), fill=WHITE)
    d.ellipse((ix - 56, iy - 62, ix - 32, iy - 38), fill=WHITE)
    d.ellipse((ix - 56, iy + 38, ix - 32, iy + 62), fill=WHITE)
    d.line((ix - 44, iy - 44, ix - 2, iy - 9), fill=WHITE, width=6)
    d.line((ix - 44, iy + 44, ix - 2, iy + 9), fill=WHITE, width=6)
    d.text((PAD + 130, 1586), "Compartir Cotización por WhatsApp", font=font("Bold", 38), fill=WHITE, anchor="lm")

    footer_caption(d, "Calculadora de reposición + WhatsApp")
    img.save(SHOTS / "captura-04-calculadora.png")
    print("captura-04-calculadora.png", img.size)


def shot_legal():
    img, d = new_shot()
    top_bar(d, "Términos y Condiciones")
    d.polygon([(28, 108), (64, 88), (64, 128)], fill=SLATE900)
    d.rectangle((56, 102, 96, 114), fill=SLATE900)

    d.text((PAD, 210), "Dólar Paralelo", font=font("Bold", 52), fill=SLATE900)
    d.text((PAD, 286), "Última actualización: 20 de noviembre de 2026", font=font("Regular", 32), fill=SLATE500)

    sections = [
        ("6. Privacidad: esta app no recopila ni guarda sus datos",
         "La Aplicación no crea cuentas de usuario, no recopila, almacena, transmite ni comparte datos personales, y no incluye publicidad ni herramientas de análisis."),
        ("4. Exención de responsabilidad",
         "La Aplicación se proporciona «tal cual» y «según disponibilidad», sin garantías de ningún tipo. El uso es bajo su propio riesgo y responsabilidad."),
        ("3. Sin asesoría financiera",
         "Nada en la Aplicación constituye asesoría financiera, cambiaria, legal o tributaria."),
    ]
    y = 380
    for title, body in sections:
        d.text((PAD, y), title, font=font("Bold", 40), fill=EMERALD_DEEP)
        y += 70
        for line in [body[i:i + 46] for i in range(0, len(body), 46)]:
            d.text((PAD, y), line, font=font("Regular", 32), fill=SLATE700)
            y += 52
        y += 60

    # Barras que sugieren más texto
    for i in range(4):
        rounded(d, (PAD, y, SW - PAD - (120 if i == 3 else 0), y + 22), 11, fill=SLATE100)
        y += 58

    footer_caption(d, "Sin anuncios · Sin registro · Sin datos")
    img.save(SHOTS / "captura-05-privacidad.png")
    print("captura-05-privacidad.png", img.size)


if __name__ == "__main__":
    make_icon()
    make_feature()
    shot_rates()
    shot_converter()
    shot_regions()
    shot_calculator()
    shot_legal()
    print("Assets listos en", OUT)
