"""Fabrique README.md à partir de contenu/depot.yml (modifié avec Pages CMS).

Usage : python3 generer_readme.py <version>
"""
import html
import re
import sys
from pathlib import Path
from urllib.parse import quote

import yaml

RACINE = Path(__file__).resolve().parents[2]
DEPOT = "RoxyFr/Notepro"


def inline(texte: str) -> str:
    """Texte simple → HTML : échappe, puis **gras**, *italique*, retours à la ligne."""
    t = html.escape(str(texte or "").strip(), quote=False)
    t = re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", t)
    t = re.sub(r"(?<!\*)\*(?!\*)(.+?)\*", r"<i>\1</i>", t)
    return t.replace("\n", "<br>\n  ")


def badge(gauche: str, droite: str, couleur: str, logo: str = "") -> str:
    def enc(s):
        return quote(s.replace("-", "--").replace("_", "__").replace(" ", "_"))
    url = f"https://img.shields.io/badge/{enc(gauche)}-{enc(droite)}-{couleur}?style=for-the-badge"
    if logo:
        url += f"&logo={logo}&logoColor=white"
    return f'<img src="{url}" alt="{html.escape(gauche)} {html.escape(droite)}">'


def main() -> None:
    version = sys.argv[1] if len(sys.argv) > 1 else ""
    c = yaml.safe_load((RACINE / "contenu/depot.yml").read_text(encoding="utf-8")) or {}
    titre = c.get("titre") or "Notepro"
    o = []
    w = o.append

    if c.get("logo"):
        w(f'<p align="center">\n  <img src="{c["logo"]}" width="110" alt="Logo {html.escape(titre)}">\n</p>\n')
    w(f'<h1 align="center">{html.escape(titre)}</h1>\n')
    w('<p align="center">')
    if c.get("slogan"):
        w(f"  <b>{inline(c['slogan'])}</b><br>")
    if c.get("presentation"):
        w(f"  {inline(c['presentation'])}")
    w("</p>\n")

    badges = []
    if version:
        badges.append(badge("Version", version, "018670", "android"))
    badges.append(badge("Android", "8.0 et plus", "3d8a5f", "android"))
    badges.append(badge("Kotlin", "Jetpack Compose", "7f52ff", "kotlin"))
    w('<p align="center">\n  ' + "\n  ".join(badges) + "\n</p>\n")

    if c.get("apk"):
        w(f'<p align="center">\n  <a href="https://github.com/{DEPOT}/releases/latest/download/Notepro.apk">'
          + badge("Télécharger", "Android (APK)", "018670", "android") + "</a>\n</p>\n")

    liens = []
    if c.get("captures"):
        liens.append('<a href="#galerie"><b>Galerie</b></a>')
    if c.get("fonctionnalites"):
        liens.append('<a href="#fonctionnalités"><b>Fonctionnalités</b></a>')
    if c.get("installation"):
        liens.append('<a href="#installer-et-mettre-à-jour"><b>Installer</b></a>')
    if c.get("faq"):
        liens.append('<a href="#questions-fréquentes"><b>FAQ</b></a>')
    liens.append(f'<a href="https://github.com/{DEPOT}/releases"><b>Toutes les versions</b></a>')
    w('<p align="center">\n  ' + " &nbsp;·&nbsp;\n  ".join(liens) + "\n</p>\n")
    w("---\n")

    if c.get("nouveautes"):
        w(f"## Nouveautés{' de la version ' + version if version else ''}\n")
        w(str(c["nouveautes"]).strip() + "\n")

    pts = c.get("points_forts") or []
    if pts:
        w(f"## Pourquoi {html.escape(titre)} ?\n")
        larg = f"{100 // len(pts)}%"
        w("<table>\n  <tr>")
        for p in pts:
            w(f'    <td align="center" width="{larg}"><h3>{html.escape(p.get("emoji") or "")} {html.escape(p.get("titre") or "")}</h3>{inline(p.get("texte"))}</td>')
        w("  </tr>\n</table>\n")

    caps = [x for x in (c.get("captures") or []) if x.get("image")]
    if caps:
        w("## Galerie\n")
        w('<p align="center">')
        w("\n  &nbsp;&nbsp;\n".join(
            f'  <img src="{x["image"]}" width="250" alt="{html.escape(x.get("legende") or "Capture")}">' for x in caps))
        w("</p>\n")

    fn = c.get("fonctionnalites") or []
    if fn:
        w("## Fonctionnalités\n")
        w("| | Fonction | Description |\n|:---:|---|---|")
        for f in fn:
            cell = lambda s: str(s or "").replace("|", "\\|").replace("\n", " ")
            w(f"| {cell(f.get('emoji'))} | **{cell(f.get('nom'))}** | {cell(f.get('description'))} |")
        w("")

    inst = c.get("installation") or []
    if inst:
        w("## Installer et mettre à jour\n")
        for i, etape in enumerate(inst, 1):
            w(f"{i}. {str(etape).strip()}")
        w("")
        if c.get("avertissement"):
            w("> [!IMPORTANT]\n> " + str(c["avertissement"]).strip().replace("\n", "\n> ") + "\n")

    faq = c.get("faq") or []
    if faq:
        w("## Questions fréquentes\n")
        for q in faq:
            w(f"**{str(q.get('question') or '').strip()}**  \n{str(q.get('reponse') or '').strip()}\n")

    w("## Pour les développeurs\n")
    w("Compilation, signature et structure du code : voir [docs/DEVELOPPEMENT.md](docs/DEVELOPPEMENT.md).\n")
    w("---\n")
    if c.get("pied"):
        w(f'<p align="center"><sub>{inline(c["pied"])}</sub></p>')
    w('<p align="center"><sub>Ce fichier est généré automatiquement depuis <code>contenu/depot.yml</code> : modifie-le avec Pages CMS.</sub></p>')

    (RACINE / "README.md").write_text("\n".join(o) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
