#!/usr/bin/env python3
"""Apply controlled, benchmark-only edits to the generated Jackson 3 binder."""

from pathlib import Path
import re
import sys

variant, generated_path = sys.argv[1], Path(sys.argv[2])
if variant not in {"group1", "group2", "group3"}:
    raise SystemExit(f"unknown variant: {variant}")

source = generated_path.read_text()


def replace_all(pattern, replacement, text, label, minimum=1):
    updated, count = re.subn(pattern, replacement, text, flags=re.MULTILINE)
    if count < minimum:
        raise SystemExit(f"{label}: expected at least {minimum} replacements, got {count}")
    print(f"{label}: {count}")
    return updated


# Group 1: inline the fused property-name + nullable-string helper.
if variant in {"group1", "group3"}:
    source = replace_all(
        r"(?m)^(\s*)_writeStringMemberIncludeNulls\(generator,\s*(\w+),\s*(value\.get\w+\(\))\);$",
        lambda m: (
            f"{m.group(1)}generator.writeName({m.group(2)});\n"
            f"{m.group(1)}generator.writeString({m.group(3)});"
        ),
        source,
        "inline _writeStringMemberIncludeNulls",
        minimum=10,
    )

# Group 2: inline nullable string writes used by list/array and other helpers.
if variant in {"group2", "group3"}:
    source = replace_all(
        r"\b_writeString\(generator,\s*([^;]+?)\);",
        lambda m: f"generator.writeString({m.group(1)});",
        source,
        "inline _writeString",
        minimum=1,
    )

if variant == "group3":
    # Use Jackson's native JsonGenerator directly for the _writeUser body.
    match = re.search(
        r"private void _writeUser\([^)]*\)\s*throws IOException\s*\{",
        source,
    )
    if not match:
        raise SystemExit("could not locate generated _writeUser method")
    open_brace = source.find("{", match.start())
    depth, close_brace = 0, -1
    for i in range(open_brace, len(source)):
        if source[i] == "{":
            depth += 1
        elif source[i] == "}":
            depth -= 1
            if depth == 0:
                close_brace = i
                break
    if close_brace < 0:
        raise SystemExit("unterminated _writeUser method")

    body = source[open_brace + 1:close_brace]
    body = "\n        tools.jackson.core.JsonGenerator nativeGenerator = generator.nativeGenerator();" + body
    substitutions = [
        (r"generator\.beginObject\(\);", "nativeGenerator.writeStartObject();"),
        (r"generator\.endObject\(\);", "nativeGenerator.writeEndObject();"),
        (r"generator\.writeName\((USER_[A-Z0-9_]+)\);",
         r"nativeGenerator.writeName(\1.serializedName);"),
        (r"generator\.writeIntValue\(([^;]+?)\);", r"nativeGenerator.writeNumber(\1);"),
        (r"generator\.writeDoubleValue\(([^;]+?)\);", r"nativeGenerator.writeNumber(\1);"),
        (r"generator\.writeBooleanValue\(([^;]+?)\);", r"nativeGenerator.writeBoolean(\1);"),
        (r"generator\.writeNull\(\);", "nativeGenerator.writeNull();"),
        (r"generator\.writeString\(([^;]+?)\);", r"nativeGenerator.writeString(\1);"),
    ]
    for pattern, replacement in substitutions:
        body, count = re.subn(pattern, replacement, body)
        print(f"nativeGenerator {pattern}: {count}")
        if count == 0 and "writeName" in pattern:
            raise SystemExit("nativeGenerator conversion did not find compiled property names")
    if "generator.writeName(" in body or "generator.writeString(" in body:
        raise SystemExit("wrapper generator calls remain in _writeUser after native conversion")
    source = source[:open_brace + 1] + body + source[close_brace:]

generated_path.write_text(source)
print(f"patched {generated_path} for {variant}")
