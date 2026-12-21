# Roadmap

Desenvolvimento incremental, mantendo cada etapa compilável e testável.

## Etapa 0 — Fundação
- [x] Escopo funcional consolidado.
- [x] Android mínimo API 29 definido.
- [x] Documentação inicial.
- [ ] Projeto Android compilável.
- [ ] Build, lint e testes automatizados.
- [ ] Identidade visual e navegação inicial.

## Etapa 1 — Instrumentos e headstocks
- [x] Modelo de instrumentos, cursos e cordas físicas para guitarra 6/7/8, violão 12 cordas, ukulele e viola caipira.
- [x] Presets iniciais de afinação para guitarra 6/7/8, violão 12 cordas e ukulele.
- [x] Headstocks configuráveis por distribuição 3+3, 4+2, 4+3, 4+4, 6+6, 5+5 e em linha.
- [x] Validação de uma tarraxa por corda física, inclusive cursos duplos.
- [x] Testes automatizados para compatibilidade de afinações e headstocks.
- [x] Seleção visual e persistência de instrumento/afinação/headstock nas configurações.

## Etapa 2 — Afinador cromático
Permissão/captura de áudio, detecção da fundamental, nota/oitava/Hz/cents, seleção automática/manual de corda e indicadores de estabilidade/qualidade. Testes sintéticos e reais.

## Etapa 3 — Afinador estroboscópico
- [x] Modelo de movimento bidirecional proporcional ao desvio, com limite de velocidade e zona neutra.
- [x] Alternância entre visualização cromática e estroboscópica; validar animação e legibilidade em aparelho.

## Etapa 4 — Dicionário e diagramas
Fórmulas, catálogo, busca/filtros, digitações validadas, diagramas tradicional e braço completo, notas/oitavas no topo/base, destro/canhoto e cursos.

## Etapa 5 — Simplificação e reprodução
Simplificação de digitação, redução transparente de notas, substituições diferenciadas e reprodução de acordes/notas.

## Etapa 6 — Favoritos, histórico e configurações
Room/DataStore, preferências, favoritos, histórico e migrações sem perda.

## Etapa 7 — Integração e APK de teste
Regressão, desempenho/latência, acessibilidade, telas maiores, APK e instruções de validação.

## Fora da primeira versão
Músicas/cifras sujeitas a direitos e atribuição adequados; magnetômetro como experimento auxiliar, nunca substituto do áudio.