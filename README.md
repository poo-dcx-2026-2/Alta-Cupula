# Sistema de Gestão de Acervo de Filmes

Projeto incremental da disciplina de **Programação Orientada a Objetos** — DCX/CCAE/UFPB.

Implementação de um sistema de gestão de acervo, usuários, empréstimos, reservas e relatórios para um cineclube, seguindo o contrato definido pela disciplina e acrescido da extensão autoral de cálculo de multas por atraso.

---

## Começando

Você precisa de **JDK 21** e **Maven**. No IntelliJ IDEA, abra a pasta do projeto e ele reconhece o `pom.xml` sozinho.

```bash
mvn -B verify      # compila e roda os testes
mvn -B test        # só os testes
```

Se tudo estiver certo, você verá `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`.
---

## Mapa do projeto

```
src/main/java/br/ufpb/dcx/poo/biblioteca/
├── contrato/          ← CONGELADO. Não edite nada aqui.
│   ├── Biblioteca.java              ponto único de acesso aos serviços
│   ├── AcervoService.java           itens e exemplares
│   ├── UsuarioService.java          usuários
│   ├── EmprestimoService.java       empréstimos, devoluções e reservas
│   ├── RelatorioService.java        consultas e importação em lote
│   ├── *View.java                   o que as consultas devolvem
│   ├── Status*.java                 estados de exemplar e de empréstimo
│   └── excecoes/                    a hierarquia de erros do sistema
│
├── Fabrica.java       ← devolve new Cineclube()
│
└── filme/             ← implementação da equipe
    ├── Cineclube.java               Facade (implementa Biblioteca, salvar/carregar)
    ├── AcervoFilme.java             gestão de itens e exemplares
    ├── Item.java                    entidade de obra/filme do acervo
    ├── Exemplar.java                cópia física (tombo) e controle de disponibilidade
    ├── UsuariosEmMemoria.java       serviço de cadastro e controle de usuários
    ├── Usuario.java                 entidade de usuário e regras de ativação
    ├── ContadorDeEmprestimos.java   interface interna para desacoplar usuários de empréstimos
    ├── Emprestimo.java              gestão de empréstimos, devoluções e reservas
    ├── Reserva.java                 entidade de reserva de item
    ├── FilaDeReservas.java          fila FIFO de reservas por item
    ├── MultaService.java            extensão autoral (cálculo de multas por atraso)
    └── Relatorios.java              consultas analíticas e estatísticas do acervo

src/test/java/…       ← seus testes; comece pelos que já estão aqui
dados/                ← diretório padrão de persistência
.github/workflows/    ← pipeline de integração contínua
```

---

## As duas regras

**1. O pacote `contrato` é congelado.** Não renomeie, não altere assinaturas, não acrescente nem remova métodos. Os testes de correção são escritos contra esses tipos: se você mudar qualquer coisa ali, eles não compilam e a entrega não pode ser avaliada.

Contrato congelado `(contrato)`: nenhuma interface, record, enum ou exceção do pacote contrato foi alterada.


**2. `Fabrica.novaBiblioteca()` precisa continuar funcionando.** É por esse método que os testes obtêm o seu sistema. Você vai trocar o que ele devolve — não troque o nome, o pacote nem a assinatura. Cada chamada precisa devolver uma instância nova e independente.
Fora isso, **tudo é seu**. O pacote `inicial` não é modelo: é matéria-prima. Você pode reescrevê-lo inteiro.

Ponto de entrada `(Fabrica.novaBiblioteca())`: devolve sempre uma nova instância independente de Cineclube.

---

## O que já funciona e o que falta

| Serviço                              | Situação                                                                                                                                                                                                                                    |
|--------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `AcervoService (AcervoFilme)`        | CONCLUIDO.`cadastrarItem`, `buscarItem` e `listarItens` Cadastro, busca por código/título/categoria, ordenação alfabética (Collator pt-BR), adição de exemplares, listagem ordenada por número do tombo (BigInteger) e baixa de exemplares. |
| `UsuarioService (UsuariosEmMemoria)` | CONCLUIDO.`cadastrarUsuario`, `buscarUsuario` e `listarUsuarios` funcionam. Cadastro, busca, listagem ordenada, ativação e desativação (bloqueando desativação quando há empréstimos ativos via ContadorDeEmprestimos).                     |
| `EmprestimoService (Emprestimo)`     | CONCLUIDO. Empréstimos com limite e prazo, devoluções com destinação automática para a fila de reservas, listagem por usuário/atrasados e gestão completa de reservas.                                                                      |
| `RelatorioService (Relatorios)`      | CONCLUIDO. itensMaisEmprestados, emprestimosPorCategoria, usuariosComAtraso e taxaDeOcupacaoDoAcervo implementados. Falta implementar importarItensEmLote(Path).                                                                            |
| `Biblioteca (Cineclube)`             | CONCLUIDO. Persistência completa em arquivo binário (dados/biblioteca.dat) via serialização (salvar() e carregar()).                                                                                                                        |

Métodos ainda não implementados lançam `UnsupportedOperationException` com a indicação da entrega. Cada mensagem diz o que fazer.

---

## Um aviso honesto

O código do pacote `inicial` **tem problemas**. Alguns são de design e você vai reconhecê-los conforme a disciplina avançar. Pelo menos um é um defeito de comportamento que os testes atuais **não** pegam: o sistema faz a coisa errada em uma situação que ninguém testou ainda.

Isso é proposital. Encontrar esse tipo de defeito — reproduzir, escrever o teste que falha, corrigir, ver o teste passar — é uma das competências avaliadas. Não confie em suíte verde como prova de correção.

---

## Extensão autoral: multa por atraso
- O que é: R$ 0,50 por dia de atraso, calculado a partir da data informada.
- Como usar: new Cineclube().multas().multaTotalDoUsuario(matricula, data)
- Onde está: filme/MultaService.java; testes em MultaTest.
- Observação: não altera o contrato; devolver continua devolvendo.

### Nossa extensão

**Acervo:** filmes de um cineclube (classes `Cineclube`, `AcervoFilme`).

**Regra de negócio própria: multa por atraso.**
- **O que é:** cada dia de atraso na devolução custa R$ 0,50. A multa de um empréstimo devolvido fica congelada na data da devolução; a de um empréstimo ainda ativo cresce até a data de referência informada.
- **O que muda no sistema:** nada no contrato. `devolver` continua devolvendo, mesmo com atraso, e o prazo continua sendo `PRAZO_EM_DIAS`. A multa é só consultada num serviço à parte.
- **Como usar:**

  ```java
  Cineclube cineclube = new Cineclube();
  BigDecimal devido = cineclube.multas()
  .multaTotalDoUsuario("2026001", LocalDate.of(2026, 11, 19));
  ```

- **Onde está no código:** `filme/MultaService.java`; testes em `MultaTest`.
---

## Uso de ferramentas de IA

O uso é permitido como apoio, desde que declarado em [`DECLARACAO-DE-USO-DE-IA.md`](DECLARACAO-DE-USO-DE-IA.md). Você continua responsável por explicar, testar e adaptar todo o código entregue — inclusive em uma alteração feita presencialmente, sem consulta, na defesa da Entrega 3.

---

## Equipe

| Nome        | Matrícula   | GitHub        |
|-------------|-------------|---------------|
| Ântoni Êlae | 20250138152 | AntoniElae    |
| Ryan Lucas  | 20250114141 | Ryan-Lucas001 |