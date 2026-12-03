package br.ufpb.dcx.poo.biblioteca;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import br.ufpb.dcx.poo.biblioteca.contrato.*;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.*;

class RelatorioMaisEmprestadosEAtrasosTest {

    private static final LocalDate SEGUNDA = LocalDate.of(2026, 11, 2);
    private Biblioteca biblioteca;
    private int proximoUsuario;
    private int proximoTombo;

    @BeforeEach
    void criarBiblioteca() {
        biblioteca = Fabrica.novaBiblioteca();
        proximoUsuario = 0;
        proximoTombo = 0;
    }

    private String novoUsuario() throws BibliotecaException {
        String matricula = "U" + proximoUsuario++;
        biblioteca.usuarios().cadastrarUsuario(matricula, "Usuario " + matricula);
        return matricula;
    }

    private String emprestarExemplarNovo(String codigoDoItem, LocalDate data) throws BibliotecaException {
        String tombo = "T-" + proximoTombo++;
        biblioteca.acervo().adicionarExemplar(codigoDoItem, tombo);
        biblioteca.emprestimos().emprestar(tombo, novoUsuario(), data);
        return tombo;
    }

    private List<String> codigos(List<ItemView> itens) {
        return itens.stream().map(ItemView::codigo).toList();
    }

    @Test
    void semEmprestimosAListaEhVazia() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        assertTrue(biblioteca.relatorios().itensMaisEmprestados(5).isEmpty());
    }

    @Test
    void ordenaDoMaisParaOMenosEmprestado() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().cadastrarItem("F1", "Matrix", "Wachowski", "filme", 1999);
        biblioteca.acervo().cadastrarItem("J1", "Carcassonne", "Wrede", "jogo", 2000);
        for (int i = 0; i < 3; i++) emprestarExemplarNovo("L1", SEGUNDA);
        for (int i = 0; i < 2; i++) emprestarExemplarNovo("F1", SEGUNDA);
        emprestarExemplarNovo("J1", SEGUNDA);

        assertEquals(List.of("L1", "F1", "J1"),
                codigos(biblioteca.relatorios().itensMaisEmprestados(3)));
    }

    @Test
    void empateDesempataPorTituloIgnorandoMaiusculas() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("B1", "Banana", "X", "livro", 2000);
        biblioteca.acervo().cadastrarItem("A1", "abacate", "X", "livro", 2001);
        emprestarExemplarNovo("B1", SEGUNDA);
        emprestarExemplarNovo("A1", SEGUNDA);

        assertEquals(List.of("A1", "B1"),
                codigos(biblioteca.relatorios().itensMaisEmprestados(2)));
    }

    @Test
    void itemSemEmprestimoNaoAparece() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().cadastrarItem("J1", "Carcassonne", "Wrede", "jogo", 2000);
        emprestarExemplarNovo("L1", SEGUNDA);

        assertEquals(List.of("L1"), codigos(biblioteca.relatorios().itensMaisEmprestados(10)));
    }

    @Test
    void emprestimosDevolvidosContamJuntoComOsAtivos() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("Z1", "Zebra", "X", "livro", 2000);
        biblioteca.acervo().cadastrarItem("A1", "Abelha", "X", "livro", 2001);
        String tombo = emprestarExemplarNovo("Z1", SEGUNDA);
        biblioteca.emprestimos().devolver(tombo, SEGUNDA.plusDays(1));
        biblioteca.emprestimos().emprestar(tombo, novoUsuario(), SEGUNDA.plusDays(2));
        emprestarExemplarNovo("A1", SEGUNDA);

        assertEquals(List.of("Z1", "A1"),
                codigos(biblioteca.relatorios().itensMaisEmprestados(2)));
    }

    @ParameterizedTest(name = "n = {0} com 3 itens emprestados devolve {1} itens")
    @CsvSource({"1, 1", "2, 2", "3, 3", "4, 3", "100, 3"})
    void quantidadeDevolvidaRespeitaNEOQueExiste(int n, int esperado) throws BibliotecaException {
        for (String codigo : List.of("A1", "B1", "C1")) {
            biblioteca.acervo().cadastrarItem(codigo, "Titulo " + codigo, "X", "livro", 2000);
            emprestarExemplarNovo(codigo, SEGUNDA);
        }
        assertEquals(esperado, biblioteca.relatorios().itensMaisEmprestados(n).size());
    }

    @ParameterizedTest(name = "n = {0} é inválido")
    @ValueSource(ints = {0, -1, -100})
    void nMenorOuIgualAZeroLancaDadosInvalidos(int n) {
        assertThrows(DadosInvalidosException.class,
                () -> biblioteca.relatorios().itensMaisEmprestados(n));
    }

    @Test
    void asVisoesRefletemOEstadoNoMomentoDaConsulta() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().adicionarExemplar("L1", "LIVRE");
        emprestarExemplarNovo("L1", SEGUNDA);

        ItemView visao = biblioteca.relatorios().itensMaisEmprestados(1).get(0);

        assertEquals(2, visao.totalDeExemplares());
        assertEquals(1, visao.exemplaresDisponiveis());
    }

    @Test
    void semEmprestimosNaoHaUsuariosComAtraso() {
        assertTrue(biblioteca.relatorios().usuariosComAtraso(SEGUNDA.plusDays(100)).isEmpty());
    }

    @Test
    void dataNulaLancaDadosInvalidos() {
        assertThrows(DadosInvalidosException.class,
                () -> biblioteca.relatorios().usuariosComAtraso(null));
    }

    @ParameterizedTest(name = "emprestado em 02/11, consulta em {0} -> {1} usuário(s) com atraso")
    @CsvSource({
            "2026-11-02, 0",
            "2026-11-16, 0",
            "2026-11-17, 1",
            "2026-12-31, 1"
    })
    void fronteiraDoDiaPrevisto(LocalDate consulta, int esperado) throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", SEGUNDA);

        assertEquals(esperado, biblioteca.relatorios().usuariosComAtraso(consulta).size());
    }

    @Test
    void usuarioComDoisAtrasadosApareceUmaVezSo() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().adicionarExemplar("L1", "T-A");
        biblioteca.acervo().adicionarExemplar("L1", "T-B");
        biblioteca.usuarios().cadastrarUsuario("2026001", "Ana");
        biblioteca.emprestimos().emprestar("T-A", "2026001", SEGUNDA);
        biblioteca.emprestimos().emprestar("T-B", "2026001", SEGUNDA);

        List<UsuarioView> atrasados = biblioteca.relatorios().usuariosComAtraso(SEGUNDA.plusDays(15));

        assertEquals(1, atrasados.size());
        assertEquals(2, atrasados.get(0).emprestimosAtivos());
    }

    @Test
    void usuariosVemEmOrdemDeMatricula() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        for (String matricula : List.of("2026003", "2026001", "2026002")) {
            biblioteca.usuarios().cadastrarUsuario(matricula, "Nome " + matricula);
        }
        int i = 0;
        for (String matricula : List.of("2026003", "2026001", "2026002")) {
            biblioteca.acervo().adicionarExemplar("L1", "T-" + i);
            biblioteca.emprestimos().emprestar("T-" + i++, matricula, SEGUNDA);
        }

        List<String> matriculas = biblioteca.relatorios().usuariosComAtraso(SEGUNDA.plusDays(15))
                .stream().map(UsuarioView::matricula).toList();

        assertEquals(List.of("2026001", "2026002", "2026003"), matriculas);
    }

    @Test
    void emprestimoDevolvidoNaoGeraAtraso() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        String tombo = emprestarExemplarNovo("L1", SEGUNDA);
        biblioteca.emprestimos().devolver(tombo, SEGUNDA.plusDays(20));

        assertTrue(biblioteca.relatorios().usuariosComAtraso(SEGUNDA.plusDays(60)).isEmpty());
    }

    @Test
    void soAparecemOsUsuariosEmAtraso() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", SEGUNDA);
        emprestarExemplarNovo("L1", SEGUNDA.plusDays(10));

        List<String> matriculas = biblioteca.relatorios().usuariosComAtraso(LocalDate.of(2026, 11, 20))
                .stream().map(UsuarioView::matricula).toList();

        assertEquals(List.of("U0"), matriculas);
    }

    @Test
    void relatoriosNaoAlteramOEstado() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", SEGUNDA);
        var itensAntes = biblioteca.acervo().listarItens();
        var exemplaresAntes = biblioteca.acervo().listarExemplares("L1");
        var usuariosAntes = biblioteca.usuarios().listarUsuarios();
        var emprestimosAntes = biblioteca.emprestimos().listarEmprestimosDoUsuario("U0");

        biblioteca.relatorios().itensMaisEmprestados(5);
        biblioteca.relatorios().usuariosComAtraso(SEGUNDA.plusDays(30));

        assertEquals(itensAntes, biblioteca.acervo().listarItens());
        assertEquals(exemplaresAntes, biblioteca.acervo().listarExemplares("L1"));
        assertEquals(usuariosAntes, biblioteca.usuarios().listarUsuarios());
        assertEquals(emprestimosAntes, biblioteca.emprestimos().listarEmprestimosDoUsuario("U0"));
    }
}