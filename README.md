# Tuner & Chords Studio

Aplicativo Android nativo para afinação e consulta de acordes, com funcionamento offline como prioridade.

- Linguagem: Kotlin
- Interface: Jetpack Compose + Material 3
- Android mínimo: Android 10 (API 29)
- Pacote: `com.tunerchords.studio`

## Módulos
Início, Afinador, Acordes, Favoritos e Configurações. Músicas e cifras ficam para uma versão futura.

## Documentação
- [Escopo funcional](docs/PRODUCT_SCOPE.md)
- [Arquitetura](docs/ARCHITECTURE.md)
- [Roadmap](docs/ROADMAP.md)
- [Decisões](docs/DECISIONS.md)

## Persistência
Favoritos de acordes, posições e afinações ficam armazenados localmente em Room/SQLite. Na primeira abertura do banco, os favoritos da versão anterior são importados automaticamente. Instrumento, afinação, headstock e referência A4 ficam no Preferences DataStore, com migração automática das preferências das versões anteriores.
