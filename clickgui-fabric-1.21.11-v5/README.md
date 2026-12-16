# ClickGUI v5 (Fabric 1.21.11 - Client Side)

## Nowosci w v5
- **Zakres 1 - 2000 ms (ping)** dla obu modulow: **Fake Lag** i **Backtrack** (skok co 1 ms)
- **3D Visuals - obrys gracza (`Render3DUtil.java`)**:
  - **Fake Lag**: rysuje obrys Twojej pozycji widzianej przez serwer
  - **Backtrack**: rysuje obrys celu (opozniona pozycja do trafienia + realna pozycja serwerowa w drugim kolorze motywu)
  - **2 style obrysu** do wyboru w GUI: `Sylwetka` (obrys glowy, tulowia, rak i nog z obrotem) lub `Hitbox` (klasyczny obrys prostopadloscianu gracza)
  - Kolor obrysu automatycznie dopasowuje sie do aktualnego motywu Click GUI (w tym Rainbow)

## Kompilacja do .jar (GitHub Actions)
1. Rozpakuj `.zip` i wrzuc wszystkie pliki (razem z `.github`) do repozytorium na GitHubie.
2. Wejdz w zakladke **Actions** i pobierz gotowy `.jar` z **Artifacts**.
