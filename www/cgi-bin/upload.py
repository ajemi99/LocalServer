import sys
import os
import random
import struct
import zlib

# Forcer l'encodage de sortie UTF-8 sous Windows
sys.stdout.reconfigure(encoding='utf-8')

# En-tête HTTP
print("Content-Type: text/html; charset=UTF-8\n")

print("<html><body>")
print("<h1>Résultat de l'Upload</h1>")

try:
    upload_dir = os.path.abspath(os.path.join("www", "uploads"))
    os.makedirs(upload_dir, exist_ok=True)

    width = random.randint(100, 400)
    height = random.randint(100, 400)

    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            raw.extend((random.randint(0, 255), random.randint(0, 255), random.randint(0, 255)))

    def chunk(tag, data):
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    idat = zlib.compress(bytes(raw))
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", ihdr)
    png += chunk(b"IDAT", idat)
    png += chunk(b"IEND", b"")

    clean_filename = "random_%d_%d.png" % (width, height)
    target_path = os.path.join(upload_dir, clean_filename)

    with open(target_path, "wb") as f:
        f.write(png)

    print(f"<p style='color: green;'>Image aléatoire générée et uploadée avec succès !</p>")
    print(f"<p>Fichier : <strong>{clean_filename}</strong></p>")
    print(f"<p>Taille : {len(png)} octets</p>")
    print(f"<p>Dimensions : {width}x{height}</p>")
    print(f"<p>Emplacement : <code>{target_path}</code></p>")
    print(f"<p><img src='/uploads/{clean_filename}' alt='image aléatoire' style='max-width:100%; border:1px solid #ccc;'></p>")

except Exception as e:
    print(f"<p style='color: red;'>Erreur lors du traitement : {e}</p>")

print("<br><a href='/upload_form.html'>Retour au formulaire</a>")
print("</body></html>")