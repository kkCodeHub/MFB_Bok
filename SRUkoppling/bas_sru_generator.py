#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
BAS -> SRU-kopplingsgenerator

Läser BAS officiella Excel-underlag från samma katalog som programmet ligger i,
expanderar kontointervall till individuella konton och skapar en arbetsbok med
fyra kolumner: Konto | SRU-kod | Villkor | Beskrivning. Villkoret (Om netto + eller
Om netto -) hämtas från SRU-tabellerna och beskrivningen från kontoplanen.

Krav:
    Python-paketen pandas och openpyxl
    (även xlrd om någon källfil är i det äldre formatet .xls)

Kör:
    python bas_sru_generator.py

Följande filer ska ligga i programmets katalog. Datum och version i filnamnen
får variera, men det ska finnas exakt en fil av varje slag:
    BAS_kontoplan*          Kontoplanen
    INK2*                   INK2
    INK2*intervall*         INK2 intervall
    INK3*                   INK3
    INK3*intervall*         INK3 intervall
    INK4*                   INK4
    INK4*intervall*         INK4 intervall
    NE_K1*                  NE K1
    NE_EJ_K1*               NE övriga

OBS:
SRU-tabellerna kan ha äldre versionsdatum än kontoplanen. Programmet skriver
därför ut källans filnamn, även i arbetsboken. Kontrollera alltid om BAS har
publicerat en uppdaterad SRU-tabell innan skarp användning.
"""

from __future__ import annotations
import re
import sys
from pathlib import Path

import pandas as pd
from openpyxl import Workbook
from openpyxl.comments import Comment
from openpyxl.styles import Font, PatternFill
from openpyxl.worksheet.properties import PageSetupProperties
from openpyxl.worksheet.table import Table, TableStyleInfo

# Programmets egen katalog, oavsett varifrån programmet startas.
HERE = Path(__file__).resolve().parent
OUT = HERE / "SRU_BAS_2026.xlsx"

ACCOUNT_FILE = r"BAS_kontoplan.*"

# Flik, benämning och filnamnsmönster (utan filändelse, skiftlägesokänsligt).
PROFILES = [
    ("INK2", "INK2", r"INK2(?!.*intervall).*"),
    ("INK2_intervall", "INK2 intervall", r"INK2.*intervall.*"),
    ("INK3", "INK3", r"INK3(?!.*intervall).*"),
    ("INK3_intervall", "INK3 intervall", r"INK3.*intervall.*"),
    ("INK4", "INK4", r"INK4(?!.*intervall).*"),
    ("INK4_intervall", "INK4 intervall", r"INK4.*intervall.*"),
    ("NE_K1", "NE K1", r"NE_K1.*"),
    ("NE_ovriga", "NE övriga", r"NE_EJ_K1.*"),
]

# NE K1 har en egen förenklad kontoplan. Konton som räknas upp i den tabellen
# tas med även om de saknas i BAS 2026.
OWN_ACCOUNT_PLAN = {"NE_K1"}

# Ett konto (1234), en grupp (123x, 12xx) eller ett intervall mellan sådana.
_ACCOUNT = r"\d{2}(?:\d{2}|\dx|xx)"
ACCOUNT_TOKEN = re.compile(rf"(?<![\dx])({_ACCOUNT})(?:\s*-\s*({_ACCOUNT}))?(?![\dx])", re.I)

# Delarna i en kontocell: undantag, villkor för allt före i cellen, villkor för
# närmast föregående uttryck samt själva kontouttrycken.
SPEC_PART = re.compile(
    r"\(\s*exkl\b\.?(?P<excl>[^)]*)\)"
    r"|\(\s*om\s+netto\s*(?P<netto>[+-])\s*\)"
    r"|\(\s*(?P<sign>[+-])\s*\)"
    rf"|(?P<account>{ACCOUNT_TOKEN.pattern})",
    re.I,
)
LEADING_SIGN = re.compile(r"\s*([+-])\s*(?=\d)")
CONDITIONS = {"+": "Om netto +", "-": "Om netto -"}


def find_source(pattern: str, label: str) -> Path:
    """Hittar den enda Excel-fil i programmets katalog vars namn matchar mönstret."""
    matches = sorted(
        p for p in HERE.iterdir()
        if p.is_file() and p.suffix.lower() in (".xlsx", ".xls")
        and re.fullmatch(pattern, p.stem, re.I)
    )
    if not matches:
        raise RuntimeError(f"Hittade ingen Excel-fil för {label} i {HERE}.")
    if len(matches) > 1:
        names = ", ".join(p.name for p in matches)
        raise RuntimeError(f"Flera Excel-filer matchar {label}: {names}. Behåll bara en i {HERE}.")
    return matches[0]


def account_list(path: Path) -> dict[str, str]:
    sheets = pd.read_excel(path, sheet_name=None, header=None, dtype=str)
    accounts: dict[str, str] = {}
    # Kontoplanens Excel har kontonummer och kontonamn i separata celler.
    # Läs alla celler och leta efter fyrsiffriga konton; närmaste cell till
    # höger används som benämning när den finns. Radbrytningar i benämningen
    # tas bort, och ett konto med flera olika benämningar får alla.
    for df in sheets.values():
        for _, row in df.iterrows():
            vals = [("" if pd.isna(x) else str(x).strip()) for x in row.tolist()]
            for i, val in enumerate(vals):
                m = re.match(r"^(\d{4})(?:#|\s|$)", val)
                if m:
                    code = m.group(1)
                    name = val[4:].strip(" -#")
                    if not name and i + 1 < len(vals):
                        name = vals[i + 1]
                    name = " ".join(name.split())
                    if name and code not in accounts:
                        accounts[code] = name
                    elif name and name not in accounts[code].split(" / "):
                        accounts[code] += " / " + name
    if not accounts:
        raise RuntimeError(f"Kunde inte läsa konton ur {path.name}. Kontrollera filens struktur.")
    return accounts


def normalize_cell(x) -> str:
    if pd.isna(x):
        return ""
    text = re.sub(r"[\u2010-\u2015\u2212]", "-", str(x))
    return re.sub(r"\s+", " ", text).strip()


def token_accounts(text: str) -> set[str]:
    """Alla kontonummer som täcks av uttrycken i texten, t.ex. 1234, 12xx och 121x-128x."""
    numbers: set[str] = set()
    for first, last in ACCOUNT_TOKEN.findall(text):
        lo = int(first.lower().replace("x", "0"))
        hi = int((last or first).lower().replace("x", "9"))
        numbers.update(f"{n:04d}" for n in range(lo, hi + 1))
    return numbers


def parse_spec(spec: str) -> dict[str, str]:
    """Tolkar en kontocell till {konto: villkor}, där villkoret är tomt om det saknas.

    '249x (exkl. 2492), 28xx (exkl. 286x-287x), 2873'
        Ett undantag gäller det som står före det i cellen. Konton som räknas
        upp efter undantaget (2873) tas alltså med.
    '8810 (Om netto +), 8819'
        Villkoret gäller allt som står före det i cellen, alltså inte 8819.
    '801x, 802x(+)'
        Ett ensamt tecken gäller bara uttrycket närmast före, alltså 802x.
    '+ 899x'
        Ett inledande tecken gäller hela cellen.
    """
    leading = LEADING_SIGN.match(spec)
    default = CONDITIONS[leading.group(1)] if leading else ""
    numbers: dict[str, str] = {}
    pending: set[str] = set()  # Konton sedan föregående "Om netto".
    latest: set[str] = set()   # Konton i närmast föregående uttryck.
    for m in SPEC_PART.finditer(spec):
        if m["excl"] is not None:
            for account in token_accounts(m["excl"]):
                numbers.pop(account, None)
        elif m["netto"]:
            numbers.update((a, CONDITIONS[m["netto"]]) for a in pending if a in numbers)
            pending = set()
        elif m["sign"]:
            numbers.update((a, CONDITIONS[m["sign"]]) for a in latest if a in numbers)
        else:
            latest = token_accounts(m["account"])
            pending |= latest
            numbers.update(dict.fromkeys(latest, default))
    return numbers


def find_columns(rows: list[list[str]]) -> tuple[int, int, int] | None:
    """Rubrikradens index samt kolumnerna för fältkod och konton."""
    for r, vals in enumerate(rows):
        code_col = next((i for i, v in enumerate(vals) if re.fullmatch(r"fält-?\s?kod", v, re.I)), None)
        spec_col = next((i for i, v in enumerate(vals) if re.match(r"konton i bas", v, re.I)), None)
        if code_col is not None and spec_col is not None:
            return r, code_col, spec_col
    return None


def extract_mapping(path: Path) -> list[tuple[str, str]]:
    """Läser tabellens rader som (kontouttryck, SRU-kod)."""
    sheets = pd.read_excel(path, sheet_name=None, header=None, dtype=str)
    rules: list[tuple[str, str]] = []
    for df in sheets.values():
        rows = [[normalize_cell(x) for x in row.tolist()] for _, row in df.iterrows()]
        columns = find_columns(rows)
        if columns is None:
            continue
        header, code_col, spec_col = columns
        code = None
        for vals in rows[header + 1:]:
            # En tom fältkod betyder att raden hör till närmast föregående fältkod.
            if vals[code_col]:
                code = vals[code_col] if re.fullmatch(r"[78]\d{3}", vals[code_col]) else None
            if code and parse_spec(vals[spec_col]):
                rules.append((vals[spec_col], code))
    # Deduplicera utan att tappa ordning.
    rules = list(dict.fromkeys(rules))
    if not rules:
        raise RuntimeError(f"Kunde inte tolka SRU-kopplingstabellen: {path.name}")
    return rules


def expand_rules(
    accounts: dict[str, str], rules: list[tuple[str, str]], include_listed: bool = False
) -> list[tuple[str, str, str]]:
    """Rader som (konto, SRU-kod, villkor); konton med flera SRU-koder får flera rader.

    Med include_listed tas även konton med som tabellen räknar upp ett och ett
    men som saknas i kontoplanen.
    """
    parsed = [(parse_spec(spec), code) for spec, code in rules]
    wanted = set(accounts)
    if include_listed:
        wanted.update(spec for spec, _ in rules if re.fullmatch(r"\d{4}", spec))
    result = []
    for account in sorted(wanted):
        codes = dict.fromkeys((code, numbers[account]) for numbers, code in parsed if account in numbers)
        result.extend((account, code, condition) for code, condition in codes)
    return result


def add_table_sheet(wb, title: str, rows: list[tuple[str, str, str]], accounts: dict[str, str]):
    ws = wb.create_sheet(title[:31])
    ws.append(["Konto", "SRU-kod", "Villkor", "Beskrivning"])
    for account, code, condition in rows:
        # Konton som saknas i kontoplanen får en tom beskrivning.
        ws.append([account, code, condition or None, accounts.get(account)])
    ws.freeze_panes = "A2"
    ws.column_dimensions["A"].width = 16
    ws.column_dimensions["B"].width = 16
    ws.column_dimensions["C"].width = 16
    ws.column_dimensions["D"].width = 90
    for c in ws[1]:
        c.font = Font(bold=True, color="FFFFFF")
        c.fill = PatternFill("solid", fgColor="244062")
    if len(rows):
        # Tabellen har eget filter; ett autofilter på samma område skadar filen.
        tab = Table(displayName="T_" + re.sub(r"[^A-Za-z0-9]", "", title)[:20], ref=ws.dimensions)
        tab.tableStyleInfo = TableStyleInfo(name="TableStyleMedium2", showRowStripes=True)
        ws.add_table(tab)
    return ws


def main():
    # Leta upp alla filer först, så att en saknad fil upptäcks direkt.
    account_path = find_source(ACCOUNT_FILE, "kontoplanen")
    sources = [(key, label, find_source(pattern, label)) for key, label, pattern in PROFILES]
    accounts = account_list(account_path)
    print(f"Kontoplan: {len(accounts)} konton ({account_path.name})")

    wb = Workbook()
    readme = wb.active
    readme.title = "Läs mig"
    readme.append(["BAS-konto", "SRU-koppling"])
    readme.append(["Kontoplan", account_path.name])
    for _, label, path in sources:
        readme.append([f"SRU-underlag {label}", path.name])
    readme.append(["Villkor", "Om netto +: koden gäller när kontots saldo är en intäkt. Om netto -: koden gäller när saldot är en kostnad. För 899x (årets resultat): + vinst, - förlust."])
    readme.append(["Tomt villkor", "SRU-tabellen anger inget villkor. Har kontot ändå flera SRU-koder avgör det som bokförts på kontot vilken som gäller."])
    readme.append(["Beskrivning", "Hämtas från kontoplanen. Tom för konton som saknas där."])
    readme.append(["Viktigt", "SRU-tabellerna kan ha äldre versionsår än kontoplanen. Kontrollera källornas versionsdatum."])
    readme.append(["K1", "NE K1 bygger på BAS särskilda K1-kontoplan, inte BAS 2026. Konton som räknas upp där tas med även om de saknas i BAS 2026."])
    readme.append(["Flera SRU-koder", "Ett konto kan förekomma mer än en gång om källtabellen ger flera kopplingar."])
    readme.column_dimensions["A"].width = 30
    readme.column_dimensions["B"].width = 115
    for c in readme[1]:
        c.font = Font(bold=True, color="FFFFFF")
        c.fill = PatternFill("solid", fgColor="244062")
    for key, label, path in sources:
        rules = extract_mapping(path)
        rows = expand_rules(accounts, rules, include_listed=key in OWN_ACCOUNT_PLAN)
        ws = add_table_sheet(wb, key, rows, accounts)
        ws.sheet_properties.pageSetUpPr = PageSetupProperties(fitToPage=True)
        ws.sheet_view.showGridLines = False
        ws.cell(1, 1).comment = Comment(
            f"Källa: {path.name}\nBAS-kontoplan: {account_path.name}", "BAS-SRU generator"
        )
        print(f"{label}: {len(rows)} kontokopplingar ({path.name})")
    wb.save(OUT)
    print(f"\nKlart: {OUT}")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print("FEL:", exc, file=sys.stderr)
        sys.exit(1)
