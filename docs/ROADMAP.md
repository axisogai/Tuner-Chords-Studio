# Roadmap

Desenvolvimento incremental, mantendo cada etapa compilável e testável.

## Etapa 0 — Fundação
- [x] Escopo funcional consolidado.
- [x] Android mínimo API 29 definido.
- [x] Documentação inicial.
- [x] Projeto Android compilável.
- [x] Build de debug e testes automatizados no CI.
- [x] Navegação inicial entre Início, Afinador, Acordes, Favoritos e Configurações.
- [ ] Revisão final de identidade visual e acessibilidade.

## Etapa 1 — Instrumentos e headstocks
- [x] Modelo de instrumentos, cursos e cordas físicas para guitarra 6/7/8, violão 12 cordas, ukulele e viola caipira.
- [x] Presets iniciais de afinação para guitarra 6/7/8, violão 12 cordas e ukulele.
- [x] Oito afinações de guitarra de 6 cordas e seis afinações de guitarra de 7 cordas, incluindo Drop, Open e All Fourths.
- [x] Headstocks configuráveis por distribuição 3+3, 4+2, 4+3, 4+4, 6+6, 5+5 e em linha.
- [x] Validação de uma tarraxa por corda física, inclusive cursos duplos.
- [x] Testes automatizados para compatibilidade de afinações e headstocks.
- [x] Seleção visual e persistência de instrumento/afinação/headstock nas configurações.

## Etapa 2 — Afinador cromático
- [x] Permissão e captura de áudio via AudioRecord.
- [x] Detecção de frequência fundamental com YIN e análise de confiança/sinal.
- [x] Exibição de nota, oitava, Hz, cents e nível do sinal.
- [x] Referência A4 configurável entre 430 e 450 Hz, em passos de 1 Hz, com persistência e restauração em 440 Hz.
- [x] Teste sintético de calibração personalizada A4.
- [x] Identificação automática da corda solta mais próxima, considerando instrumento, afinação e referência A4; indicação do número da corda e desvio em cents.
- [x] Seleção manual da corda para afinação assistida e acompanhamento da corda escolhida.
- [x] Testes de regressão para cordas graves (F#1), harmônicos fortes e ruído de baixo nível.
- [ ] Validação adicional de precisão, latência e estabilidade em diferentes aparelhos e instrumentos.

## Etapa 3 — Afinador estroboscópico
- [x] Modelo de movimento bidirecional proporcional ao desvio, com limite de velocidade e zona neutra.
- [x] Alternância entre visualização cromática e estroboscópica.
- [x] Validação em aparelho real de animação, sentido e estabilização (Build 72).
- [ ] Validar legibilidade em diferentes tamanhos de tela.

## Etapa 4 — Dicionário e diagramas
Fórmulas, catálogo, busca/filtros, digitações validadas, diagramas tradicional e braço completo, notas/oitavas no topo/base, destro/canhoto e cursos.

## Etapa 5 — Simplificação e reprodução
Simplificação de digitação, redução transparente de notas, substituições diferenciadas e reprodução de acordes/notas.

## Etapa 6 — Favoritos, histórico e configurações
- [x] Persistência local de favoritos com Room/SQLite.
- [x] Importação dos favoritos JSON legados de SharedPreferences na criação do banco.
- [x] Salvar/remover acordes, posições individuais e afinações.
- [x] Coleção de favoritos reativa via Flow, atualizada automaticamente.
- [x] Migrar preferências de instrumento/afinação/headstock e A4 para Preferences DataStore.
- [x] Importar os dois arquivos SharedPreferences legados sem alterar nomes ou tipos das chaves.
- [x] Teste automatizado Robolectric para a migração das preferências.
- [x] Implementar histórico local opcional de sessões de afinação e acordes consultados, conforme `docs/HISTORY_SPEC.md`.
- [x] Interface de histórico com filtros por tipo, ordenação recente e exclusão individual/total.
- [x] Migração Room não destrutiva para adicionar histórico sem perder favoritos existentes.
- [x] Testes de DAO, retenção, migração v1→v2 e integração dos eventos da UI.
- [x] Testes automatizados de DAO, retenção, migração v1→v2 e build Android no CI.

## Etapa 7 — Integração e APK de teste
Regressão, desempenho/latência, acessibilidade, telas maiores, APK e instruções de validação.

## Fora da primeira versão
Músicas/cifras sujeitas a direitos e atribuição adequados; magnetômetro como experimento auxiliar, nunca substituto do áudio.
