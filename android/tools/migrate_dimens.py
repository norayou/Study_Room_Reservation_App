"""Mechanically replace inline dp/sp in layouts with @dimen/ refs (identical values)."""
import os
import re
from xml.etree import ElementTree as ET

WORKSPACE = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
LAYOUT = os.path.join(WORKSPACE, "app", "src", "main", "res", "layout")
DIMENS = os.path.join(WORKSPACE, "app", "src", "main", "res", "values", "dimens.xml")

# Prefer existing semantic names when values match.
PREFERRED_NAMES = {
    "8dp": "spacing_xs",
    "12dp": "spacing_sm",
    "16dp": "spacing_md",
    "20dp": "spacing_lg",
    "24dp": "spacing_xl",
    "32dp": "spacing_xxl",
    "80dp": "bottom_content_inset",
    "48dp": "btn_min_height",
    "64dp": "bottom_nav_height",
    "13sp": "text_size_small",
    "14sp": "text_size_body",
    "16sp": "text_size_medium",
    "22sp": "text_size_title_lg",
    "32sp": "text_size_title_xl",
}

ATTR = re.compile(
    r'((?:android|app):[A-Za-z0-9_]+=")(\d+(?:\.\d+)?)(dp|sp)(")'
)


def load_existing_dimens():
    value_to_name = {}
    name_to_value = {}
    if not os.path.isfile(DIMENS):
        return value_to_name, name_to_value
    tree = ET.parse(DIMENS)
    root = tree.getroot()
    for child in root:
        if child.tag != "dimen" or "name" not in child.attrib:
            continue
        raw = (child.text or "").strip()
        name_to_value[child.attrib["name"]] = raw
        value_to_name.setdefault(raw, child.attrib["name"])
    return value_to_name, name_to_value


def dimen_name_for(value, unit, value_to_name):
    token = f"{value}{unit}"
    if token in PREFERRED_NAMES and PREFERRED_NAMES[token] not in value_to_name.values():
        # only if preferred name not already used for different value
        pass
    if token in value_to_name:
        return value_to_name[token]
    preferred = PREFERRED_NAMES.get(token)
    if preferred:
        return preferred
    safe = value.replace(".", "_")
    return f"size_{safe}{unit}"


def write_dimens(name_to_value):
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    for name in sorted(name_to_value.keys()):
        lines.append(f'    <dimen name="{name}">{name_to_value[name]}</dimen>')
    lines.append("</resources>")
    lines.append("")
    with open(DIMENS, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines))


def main():
    value_to_name, name_to_value = load_existing_dimens()
    for preferred, name in PREFERRED_NAMES.items():
        if name not in name_to_value:
            name_to_value[name] = preferred
            value_to_name.setdefault(preferred, name)

    updated_files = 0
    for name in sorted(os.listdir(LAYOUT)):
        if not name.endswith(".xml"):
            continue
        path = os.path.join(LAYOUT, name)
        with open(path, encoding="utf-8") as f:
            content = f.read()
        original = content

        def repl(match):
            prefix, value, unit, suffix = match.groups()
            token = f"{value}{unit}"
            if token == "0dp":
                return match.group(0)
            dimen = dimen_name_for(value, unit, value_to_name)
            if dimen not in name_to_value:
                name_to_value[dimen] = token
                value_to_name[token] = dimen
            return f"{prefix}@dimen/{dimen}{suffix}"

        content = ATTR.sub(repl, content)
        if content != original:
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(content)
            updated_files += 1

    write_dimens(name_to_value)
    print("Updated layouts:", updated_files)
    print("Total dimens:", len(name_to_value))


if __name__ == "__main__":
    main()
