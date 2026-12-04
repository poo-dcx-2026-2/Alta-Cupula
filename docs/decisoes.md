# Decisões de projeto

## Fila de reservas: composição em vez de herança
**Contexto.** A reserva precisa respeitar a ordem de chegada.

**Decisão.** `FilaDeReservas` tem uma `List<Reserva>` privada e expõe
`entrar`, `proximaSemExemplar`, `buscarPorId`, `remover`, `contem` e `todas`
(cópia imutável).

**Alternativa rejeitada.** `FilaDeReservas extends ArrayList<Reserva>`: exporia
`add(int, ...)`, `set` e `clear`, e qualquer classe poderia furar a ordem.

**Consequência.** A ordem só muda por métodos da própria fila.

## Contagem de empréstimos ativos: no serviço de empréstimos (GRASP: Especialista)
**Contexto.** `UsuarioView.emprestimosAtivos` precisa de valor real.

**Decisão.** `Emprestimo.contarAtivos(matricula)` faz a conta, porque ele guarda
os registros de empréstimo (Especialista da Informação). `UsuariosEmMemoria` consulta
esse método.

**Alternativa rejeitada.** O Usuario guarda a própria lista de empréstimos:
duplicaria a informação e acoplaria usuário e empréstimo nos dois sentidos.

**Consequência.** Dependência `UsuariosEmMemoria -> Emprestimo` (setter, para evitar
construção circular); a ligação é feita no construtor do `Cineclube`.

## Exemplar decide se pode ser emprestado (GRASP: Especialista)
**Contexto.** Um exemplar RESERVADO só pode ir para o dono da reserva.

**Decisão.** `Exemplar.podeSerEmprestadoPara(matricula)` concentra status e
reserva. O status só muda por métodos com significado (`separarPara`,
`liberar`, `marcarEmprestado`, `marcarIndisponivel`).

**Consequência.** `Emprestimo` não lê o status para decidir; pergunta ao exemplar.

## Usuario como classe de domínio com a própria regra
**Contexto.** `UsuarioView` é um record do contrato, não serializável, e a regra de
desativação estava no serviço (domínio anêmico).

**Decisão.** `Usuario` guarda matrícula, nome e situação, e decide `desativar(int emprestimosAtivos)`
(idempotente, recusa quem tem empréstimo ativo). `UsuariosEmMemoria` guarda `Map<String, Usuario>`
e monta a `UsuarioView` na consulta.

**Alternativa rejeitada.** Regra de desativação no serviço, com a entidade só com dados.

**Consequência.** `salvar()` funciona e `emprestimosAtivos` é sempre atual.

## Facade
**Decisão.** `Cineclube` implementa `Biblioteca` e é a única porta de entrada:
quem está fora recebe só views e exceções do contrato, nunca `Item`, `Exemplar`
ou `Reserva`. `salvar`/`carregar` ficam nela; o diretório é lido dentro dos
métodos (propriedade `biblioteca.dados`).
A extensão MultaService é exposta por multas() na classe concreta, fora da interface do contrato.

## Persistência por serialização Java
**Decisão.** Todo o grafo do `Cineclube` é gravado em `biblioteca.dat`.
`carregar` lê tudo antes de trocar o estado, então arquivo corrompido não
altera a memória. A causa original é preservada com `initCause`.

## Baixar exemplar RESERVADO
**Contexto.** A §3.1 não diz o que acontece com a reserva.

**Decisão.** O exemplar vai a INDISPONIVEL e a reserva volta à fila sem
exemplar, podendo receber o próximo exemplar devolvido.

**Alternativa rejeitada.** Cancelar a reserva: o usuário perderia a posição.

## Reservas de usuário desativado
**Contexto.** A §3 não diz o que acontece com as reservas de quem é desativado.

**Decisão.** `reservar` recusa usuário inativo (`UsuarioInativoException`).
Reservas já existentes permanecem na fila. Quando o exemplar é separado para
essa reserva, o usuário só consegue emprestar se estiver reativado, pois
`emprestar` também recusa usuário inativo.

**Consequência.** Um exemplar pode ficar RESERVADO para um usuário inativo
até ele ser reativado ou a reserva ser cancelada.

## Relatório emprestimosPorCategoria: Stream com groupingBy
**Contexto.** Contar empréstimos por categoria, somando "Livro" e "livro".

**Decisão.** Stream sobre `Emprestimo.todos()`, `groupingBy(String::toLowerCase, counting())`.

**Alternativa rejeitada.** Laço com `Map.merge`: funciona, mas acumula em estrutura de fora.

**Consequência.** Pipeline de três linhas, sem efeito colateral.

## Relatório taxaDeOcupacaoDoAcervo: Stream com filter e count
**Contexto.** Razão entre exemplares emprestados e em circulação.

**Decisão.** Dois `filter` + `count`, com saída antecipada para 0.0 quando nada circula.

**Alternativa rejeitada.** Um único laço com dois contadores mutáveis.

**Consequência.** Cada ideia (em circulação, emprestado) fica numa linha.

## Relatório itensMaisEmprestados: Stream com groupingBy e Comparator
**Contexto.** Ranking de itens por número de empréstimos, com desempate por título.

**Decisão.** `groupingBy(código, counting())` sobre `Emprestimo.todos()`; o ranking
parte de `listarItens()` e usa um `Comparator` encadeado (contagem decrescente,
título ignorando maiúsculas, código), seguido de `limit(n)`.

**Alternativa rejeitada.** Laço com `Map.merge` e ordenação manual: mais linhas e
acumula em estrutura de fora do pipeline.

**Consequência.** Cada critério de ordenação fica numa linha, e o resultado é determinístico.

## Relatório usuariosComAtraso: Stream reaproveitando listarAtrasados
**Contexto.** Usuários com empréstimo não devolvido e vencido, sem repetição.

**Decisão.** `map` para matrícula, `toSet`, e filtro sobre `listarUsuarios()` ordenado por matrícula.

**Alternativa rejeitada.** Recalcular o atraso no relatório: duplicaria a regra do dia previsto.

**Consequência.** A regra de atraso vive em um só lugar (`RegistroEmprestimo.estaAtrasadoEm`).

## Serviços do mesmo pacote usam métodos de pacote do AcervoFilme
**Contexto.** `Emprestimo` e `Relatorios` precisam localizar itens e exemplares.

**Decisão.** Usam métodos com visibilidade de pacote (`localizarExemplar`, `localizarItem`),
sem expô-los no contrato. Dependência de `UsuariosEmMemoria` em `Emprestimo` ficou
atrás da interface `ContadorDeEmprestimos`.

**Alternativa rejeitada.** Interface própria para o acervo: mais um tipo sem segundo
implementador previsto.

**Consequência.** Acoplamento restrito ao pacote `filme`, fora do alcance de quem usa a Facade.

## Carregar sem dados esvazia a biblioteca
**Contexto.** A devolutiva da Entrega 2 apontou que `carregar()` com diretório ou arquivo
ausente deixava os dados antigos em memória.

**Decisão.** `Cineclube.reiniciar()` monta um conjunto novo e ligado de serviços; é usado
pelo construtor e por `carregar()` quando não há arquivo. Arquivo corrompido continua sem alterar a memória.

**Alternativa rejeitada.** Só retornar quando não há arquivo: mantém dados que deveriam sumir.

**Consequência.** Dois comportamentos distintos e testados: ausente esvazia, corrompido preserva.

## Regras no domínio, orquestração nos serviços
**Contexto.** O serviço de empréstimos decidia datas e destino do exemplar.

**Decisão.** `RegistroEmprestimo.registrarDevolucao` valida a data, `FilaDeReservas.destinar`
decide RESERVADO ou DISPONIVEL e `Usuario.desativar` decide a desativação.
`Emprestimo` só orquestra a ordem das verificações.

**Alternativa rejeitada.** Manter as regras no serviço: domínio anêmico.

**Consequência.** Cada regra tem um dono e pode ser testada sem passar pelo serviço.

## Relatórios só leem o estado: Emprestimo.todos() devolve views
**Contexto.** `RegistroEmprestimo` é privada e os relatórios precisam percorrer todos os empréstimos.

**Decisão.** `Emprestimo.todos()`, com visibilidade de pacote, devolve lista imutável de `EmprestimoView`.

**Alternativa rejeitada.** Expor a lista de registros: um relatório poderia alterar um empréstimo.

**Consequência.** "Relatório não altera estado" é garantido pelo tipo, e não só pela disciplina.

## Streams em todos os relatórios (nenhum laço)
**Contexto.** A §2.1 permite laço se justificado.

**Decisão.** Os quatro relatórios usam Streams; o resultado sai de uma operação terminal e nenhum lambda altera algo de fora.

**Alternativa rejeitada.** Laços com `Map.merge` e contadores mutáveis.

**Consequência.** Nenhum relatório precisou de justificativa para usar laço.

## Extensão autoral: multa por atraso fora do contrato
**Decisão.** `MultaService` só consulta `EmprestimoView`; `devolver` e o prazo
(`PRAZO_EM_DIAS`) não mudam. Valores em `BigDecimal`.

