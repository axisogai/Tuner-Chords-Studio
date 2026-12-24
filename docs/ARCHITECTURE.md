# Arquitetura técnica

## Plataforma
- Kotlin e Android nativo.
- Jetpack Compose + Material 3.
- Android mínimo API 29 (Android 10).
- Room para dados estruturados; DataStore para preferências.
- Coroutines/Flow para concorrência e estado.
- AudioRecord para captura.
- Gradle Kotlin DSL e version catalog.

As versões de AGP, Kotlin, Compose e bibliotecas serão fixadas ao criar o build, verificando compatibilidade entre si e com o SDK disponível.

## Princípios
Separar domínio musical, áudio, persistência e UI. Processamento de áudio fora da thread principal. Isolar APIs Android atrás de interfaces testáveis. Modelar cursos e cordas físicas sem pressupor seis cordas. Headstock não participa da detecção de frequência. Diagramas derivam de digitações validadas. Migrações explícitas e não destrutivas.

## Organização lógica proposta
```
app/
core/
  common/
  design/
  database/
  audio/
  music-theory/
feature/
  home/
  tuner/
  chord-dictionary/
  chord-detail/
  simplifier/
  fretboard/
  headstock/
  instruments/
  favorites/
  settings/
data/
  instruments/
  tunings/
  chords/
  repositories/
testing/
  audio/
  music-theory/
  diagrams/
```
A separação lógica é obrigatória; nem todo diretório precisa ser um módulo Gradle independente na primeira versão. Evitar fragmentação prematura.

## Modelo de domínio inicial
- Instrument: família, identidade e número de cursos.
- StringCourse: agrupamento de cordas físicas.
- PhysicalString: ordem, afinação e relação uníssono/oitava.
- Tuning: conjunto ordenado de cursos/cordas.
- HeadstockLayout: geometria, orientação e distribuição das tarraxas.
- TuningPeg: posição, lado, orientação e associação à corda física.
- ChordFormula: intervalos e qualidade.
- ChordVoicing: notas por corda, posição, dedos e características de execução.
- ChordAlternative: operação aplicada e fidelidade.
- UserFavorite: referência estável a acorde, posição ou afinação.
- HistoryEntry: snapshot local de uma consulta de acorde ou sessão de afinação, com tipo, título, resumo, detalhes e data.

## Pipeline do afinador
1. Captura PCM via AudioRecord.
2. Pré-processamento: remoção de DC, janela e filtragem.
3. Estimativa de período/frequência.
4. Análise de harmônicos e rejeição de oitavas falsas.
5. Confiança, ruído e estabilidade temporal.
6. Conversão para nota, oitava, frequência alvo e cents.
7. Publicação de estado para UI via Flow.

Comparar YIN, MPM e métodos híbridos com sinais sintéticos e gravações reais. Escolher por precisão, robustez, latência e consumo.

## Motor de acordes
Interpretar fórmula e intervalos; gerar notas considerando enarmonia; enumerar posições conforme instrumento/afinação; validar alcance físico, dedos e restrições; classificar dificuldade/fidelidade; produzir dados para diagrama tradicional e braço completo. Diferenciar simplificação, omissão de notas e substituição harmônica.

## Offline e persistência
Room para dados estruturados. Favoritos usam Room/SQLite, com importação única dos registros JSON legados de SharedPreferences na criação do banco. Preferences DataStore armazena instrumento, afinação, headstock e referência A4; os valores são importados dos arquivos SharedPreferences anteriores por migrações oficiais, preservando as chaves e seus tipos. O histórico é uma tabela adicional no banco Room existente, com migração explícita v1→v2, sem recriar o arquivo do banco nem apagar favoritos. Histórico e favoritos permanecem coleções independentes. O histórico guarda snapshots mínimos, somente no aparelho, com retenção de 90 dias e limite de 200 registros, exclusão individual ou total; não registra frames contínuos de áudio nem exige rede. Catálogo inicial empacotado ou importado por migração controlada. Nenhum servidor será requisito para afinação ou consulta básica.

## Testes
Sinais sintéticos com frequência conhecida, harmônicos e ruído; estabilidade e rejeição de oitava falsa; instrumentos com cursos; headstocks simétricos/assimétricos; diagramas destros/canhotos; cordas soltas/abafadas; persistência e migrações. Para histórico: ordenação temporal, deduplicação de consultas repetidas, limites de retenção, exclusão individual/total e migração sem perda de favoritos.

## Desempenho
Buffers adequados, poucas alocações no loop de áudio, atualização de UI limitada e permissão de microfone solicitada no contexto de uso com explicação clara.
