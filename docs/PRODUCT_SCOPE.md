# Escopo funcional — Tuner & Chords Studio

## Visão
Aplicativo Android independente para afinação e consulta de acordes. Processamento local e uso offline são prioridades; não haverá login obrigatório para os recursos centrais.

## Navegação e identidade
Dashboard com Início, Afinador, Acordes, Favoritos e Configurações. Afinador com identidade escura e dicionário claro, mantendo linguagem visual compartilhada. O estado dos módulos deve ser preservado ao navegar. Músicas/cifras ficam para uma versão futura.

## Instrumentos
A primeira entrega funcional será focada em guitarra de seis cordas, com domínio extensível para guitarra de 7/8 cordas, violão de 12 cordas, ukulele e viola caipira.
- Violão de 12 cordas: seis cursos, cada um com duas cordas físicas e relação uníssono/oitava configurável; não presumir duplicação idêntica em todos.
- Viola caipira: dez cordas em cinco cursos, com afinações selecionáveis, incluindo variações de Cebolão e Rio abaixo.
- Instrumentos terão parâmetros próprios de cordas/cursos, afinações, diagramas e áudio.

## Afinador
Dois modos: cromático (ponteiro/medidor) e estroboscópico.
Exibir nota, oitava, Hz, cents, estabilidade e qualidade/confiança do sinal. Permitir detecção automática e seleção manual de corda, além de referência configurável (ex.: A4=440 Hz).
O estroboscópio deverá parar quando afinado; direção indicará acima/abaixo e velocidade será proporcional ao desvio.
O detector deve estimar a fundamental, não apenas o pico mais alto. Avaliar YIN, MPM ou abordagem híbrida, harmônicos, filtragem e estabilização temporal. Todo o processamento será local.

### Headstock configurável
Permitir selecionar e configurar o tipo de headstock de acordo com instrumento, quantidade de cordas e disposição real das tarraxas. Considerar distribuição por lado, orientação, ordem e associação de cada tarraxa à corda. Suportar layouts assimétricos e personalizados válidos. Famílias como em linha, 3x3 e 4x2 são exemplos, não uma lista fechada.
O desenho do headstock é apenas visual: não determina a nota detectada, que vem do áudio.

### Recurso experimental
O magnetômetro poderá ser avaliado para observar campo magnético de captadores. Nunca será tratado como medidor de distância ou substituto do afinador por áudio.

## Dicionário e acordes
Busca por nome, fundamental ou fórmula. Filtros combináveis: fundamental, sustenido/bemol, qualidade, extensões, alterações, intervalos, inversões e baixos alternativos.
Cobrir famílias maiores, menores, aumentadas, diminutas, suspensas, 6/m6, 7/maj7/m7/dim7/m7b5, 9/maj9/m9/7b9/7#9, 11/m11/7#11, 13/maj13/m13, add9/add11 e alterações como b5/#5/b9/#9/#11.
Detalhes: nome, notas, intervalos, diagrama, posição, dedos, cordas abertas/abafadas, alternativas, reprodução do acorde/notas, favoritos e acordes relacionados.

Diagramas serão gerados dinamicamente a partir de dados musicais. Digitações devem ser verificadas musical e fisicamente. Manter diagrama tradicional e braço completo alternáveis; notas e oitavas das cordas no topo e na base (preferência: ambos/topo/base); distinguir corda solta, pressionada e abafada; suportar destros/canhotos, número de cordas/casas configurável, zoom e deslocamento. Instrumentos com cursos devem mostrar corretamente cordas físicas e cursos.

## Simplificar
Priorizar opções fáceis para iniciantes e recolher alternativas avançadas inicialmente. Distinguir:
1. Simplificação de digitação mantendo o acorde.
2. Redução de notas preservando identidade quando possível.
3. Substituição por sonoridade próxima.
4. Substituição harmônica conforme função/contexto.
Não rotular acordes diferentes como equivalentes. Informar mudanças de identidade, sonoridade ou função.
Ordenar inicialmente por poucos dedos, sem pestana, menor abertura, menor deslocamento e preservação das notas essenciais. Exibir dificuldade, dedos, pestana, fidelidade e explicação.

## Favoritos e configurações
Persistir localmente favoritos e preferências: instrumento, afinação, referência, modo do afinador, preferências de diagramas, lateralidade e headstock.

## Músicas/cifras — futuro
Busca por música/artista, cifra padronizada, transposição, capotraste, rolagem, tamanho de fonte, instrumento, diagramas e simplificação. Exibir créditos de compositor/autor, responsável pela cifra, fonte e link. Conteúdo integral depende de licença/autorização ou base legal aplicável.

## Requisitos não funcionais
Offline como prioridade; baixa latência; áudio local; migrações não destrutivas; acessibilidade; testes de áudio, teoria musical e diagramas; preservação dos dados pessoais nas atualizações.