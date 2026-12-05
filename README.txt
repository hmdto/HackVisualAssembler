HACK VISUAL ASSEMBLER
=====================

A small educational Java Swing application that translates Hack Assembly
(.asm) into 16-bit Hack machine instructions (.hack).

REQUIREMENTS
- Java JDK 17 or newer (JDK is needed because the launcher compiles the source).

RUN ON WINDOWS
- Double-click Run-Windows.bat

RUN ON LINUX / macOS
- Run: ./Run-Linux-Mac.sh

HOW TO USE
1. Write Hack Assembly in the left editor, or use Open .asm.
2. Click Assemble.
3. Inspect the Translation tab for each instruction and its 16-bit output.
4. Inspect the Symbol Table tab for predefined symbols, labels, and variables.
5. Click Export .hack to save the machine-code file.

SUPPORTED FEATURES
- Hack A-instructions and C-instructions.
- Standard Hack comp, dest, and jump fields.
- Labels using (LABEL).
- Variables allocated from RAM address 16.
- Predefined symbols: SP, LCL, ARG, THIS, THAT, R0-R15, SCREEN, KBD.
- Comments beginning with // and whitespace.
- Duplicate-symbol, invalid-field, invalid-symbol, and address errors.
- Open/save .asm and export .hack.

NOTES
- This is an assembler and visual learning tool, not a CPU emulator.
- The generated .hack file contains one 16-bit binary instruction per line.
- The code is intentionally kept in one Java source file to make it easy to study.
