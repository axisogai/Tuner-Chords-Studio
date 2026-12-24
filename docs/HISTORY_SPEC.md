# Especificação — Histórico local

**Estado:** implementada e validada pelo CI em 2026-12-24 (commit `d813c7c`).

## Objetivo
Permitir recuperar consultas recentes de acordes e sessões de afinação sem misturar histórico com favoritos. Tudo permanece no aparelho e funciona offline.

## Eventos registrados

### Sessão de afinação
- Registrar no máximo um item quando a pessoa encerra explicitamente uma sessão pelo botão **Parar afinador**.
- Usar somente a última leitura válida e estável disponível no momento do encerramento.
- Snapshot: nota e oitava, frequência, cents, referência A4, instrumento, afinação e corda acompanhada (quando selecionada).
- Não registrar cada frame, amostras PCM, áudio, sessões interrompidas por descarte da tela, nem eventos de erro/permissão.

### Acorde consultado
- Registrar quando a consulta de um acorde estiver resolvida e suas digitações estiverem disponíveis, não a cada tecla digitada.
- Deduplicar consultas repetidas iguais, atualizando a data da última consulta e mantendo o snapshot mais recente.
- Snapshot: símbolo/nome do acorde, instrumento, afinação, filtro de inversão e resumo das posições exibidas. Não persistir imagens ou objetos transitórios de UI.

## Persistência e retenção
- Adicionar uma tabela própria ao banco Room já existente, preservando o mesmo arquivo SQLite e os registros da tabela de favoritos.
- Migração explícita da versão atual do banco; proibido usar fallback destrutivo.
- Identificador estável por tipo + identidade da consulta; timestamp em epoch milliseconds.
- Ordenar do mais recente para o mais antigo.
- Retenção inicial: até 200 registros no total e até 90 dias. Aplicar limpeza após inserir/atualizar, mantendo os itens mais recentes.
- Histórico e favoritos não compartilham IDs, operações nem exclusões.

## Interface
- Adicionar **Histórico** como destino acessível pela navegação inferior, sem remover as cinco áreas existentes; ajustar a navegação para acomodar seis destinos em telas estreitas.
- Filtros: Todos, Afinações e Acordes.
- Exibir data/hora, título e resumo útil.
- Permitir excluir um item e limpar todo o histórico com confirmação.
- Estado vazio explica que consultas e sessões elegíveis aparecerão ali.
- Não adicionar ações de sincronização ou compartilhamento.

## Implementação concluída\n- Tabela Room `history` adicionada com migração explícita `MIGRATION_1_2`.\n- Sessões de afinação são gravadas ao encerrar explicitamente o afinador, somente se a leitura final tiver frequência válida e confiança mínima de 0,5.\n- Consultas de acordes são gravadas após a geração das digitações; consultas repetidas atualizam o mesmo registro por chave estável.\n- Tela Histórico integrada à navegação, com filtros, exclusão individual e limpeza total.\n- Retenção aplicada após cada gravação: 90 dias e 200 registros.\n- CI `51619475867` executou `:app:testDebugUnitTest` e `:app:assembleDebug` com sucesso.\n\n## Testes obrigatórios
- DAO: inserir, observar, ordenar, atualizar/deduplicar e excluir.
- Retenção: remoção por idade e limite de quantidade, preservando os registros mais recentes.
- Migração da versão anterior: favoritos permanecem byte/logicamente íntegros e tabela nova disponível.
- Tuner: salvar apenas no encerramento explícito e somente quando existir leitura válida.
- Acordes: não salvar durante digitação parcial; salvar consulta resolvida uma vez após estabilização.
- UI: filtros, estado vazio, exclusão individual e limpeza total.
- CI deve executar testes unitários e `:app:assembleDebug`; nenhum APK será entregue antes de CI aprovado.

## Critério de privacidade
A tela deve informar que o histórico é armazenado localmente. Não coletar nem transmitir dados. A pessoa pode apagar itens individualmente ou todo o histórico.
