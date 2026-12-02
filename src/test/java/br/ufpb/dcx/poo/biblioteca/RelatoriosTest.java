package br.ufpb.dcx.poo.biblioteca;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import br.ufpb.dcx.poo.biblioteca.contrato.*;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.*;

class RelatoriosTest {

    private static final LocalDate SEGUNDA = LocalDate.of(2026, 11, 2);
    private Biblioteca biblioteca;
    private int proximoUsuario;

    @BeforeEach
    void criarBiblioteca() {
        biblioteca = Fabrica.novaBiblioteca();
        proximoUsuario = 0;
    }

    private String novoUsuario() throws BibliotecaException {
        String matricula = "U" + proximoUsuario++;
        biblioteca.usuarios().cadastrarUsuario(matricula, "Usuario " + matricula);
        return matricula;
    }

    private void emprestarExemplarNovo(String codigoDoItem, String tombo) throws BibliotecaException {
        biblioteca.acervo().adicionarExemplar(codigoDoItem, tombo);
        biblioteca.emprestimos().emprestar(tombo, novoUsuario(), SEGUNDA);
    }

    @Test
    void semEmprestimosOMapaEhVazio() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().adicionarExemplar("L1", "T-1");

        assertTrue(biblioteca.relatorios().emprestimosPorCategoria().isEmpty());
    }

    @Test
    void categoriaSemEmprestimoNaoAparece() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().cadastrarItem("J1", "Carcassonne", "Wrede", "jogo", 2000);
        biblioteca.acervo().adicionarExemplar("J1", "T-J");
        emprestarExemplarNovo("L1", "T-L");

        assertEquals(Map.of("livro", 1L), biblioteca.relatorios().emprestimosPorCategoria());
    }

    @Test
    void emprestimosAtivosEDevolvidosContamJuntos() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", "T-1");
        biblioteca.emprestimos().devolver("T-1", SEGUNDA.plusDays(1));
        biblioteca.emprestimos().emprestar("T-1", "U0", SEGUNDA.plusDays(2));

        assertEquals(Map.of("livro", 2L), biblioteca.relatorios().emprestimosPorCategoria());
    }

    @ParameterizedTest(name = "categorias \"{0}\" e \"{1}\" somam na mesma chave")
    @CsvSource({"Livro,livro", "LIVRO,Livro", "livro,livro", "Jogo,JOGO"})
    void categoriasComMaiusculasDiferentesSomamJuntas(String a, String b) throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("A1", "Titulo A", "X", a, 2000);
        biblioteca.acervo().cadastrarItem("B1", "Titulo B", "X", b, 2001);
        emprestarExemplarNovo("A1", "T-A");
        emprestarExemplarNovo("B1", "T-B");

        assertEquals(Map.of(a.toLowerCase(), 2L),
                biblioteca.relatorios().emprestimosPorCategoria());
    }

    @ParameterizedTest(name = "{0} exemplares, {1} baixados, {2} emprestados -> taxa {3}")
    @CsvSource({
            "0, 0, 0, 0.0",
            "4, 0, 0, 0.0",
            "4, 0, 2, 0.5",
            "4, 0, 4, 1.0",
            "4, 1, 3, 1.0",
            "4, 1, 1, 0.3333333333",
            "2, 2, 0, 0.0"
    })
    void taxaDeOcupacao(int total, int baixados, int emprestados, double esperado)
            throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        for (int i = 0; i < total; i++) {
            biblioteca.acervo().adicionarExemplar("L1", "T-" + i);
        }
        for (int i = 0; i < baixados; i++) {
            biblioteca.acervo().baixarExemplar("T-" + i);
        }
        for (int i = baixados; i < baixados + emprestados; i++) {
            biblioteca.emprestimos().emprestar("T-" + i, novoUsuario(), SEGUNDA);
        }

        assertEquals(esperado, biblioteca.relatorios().taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    @Test
    void exemplarReservadoEstaEmCirculacaoMasNaoOcupado() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        biblioteca.acervo().adicionarExemplar("L1", "T-1");
        emprestarExemplarNovo("L1", "T-2");
        biblioteca.emprestimos().emprestar("T-1", novoUsuario(), SEGUNDA);
        String bruno = novoUsuario();
        biblioteca.emprestimos().reservar("L1", bruno, SEGUNDA);
        biblioteca.emprestimos().devolver("T-1", SEGUNDA.plusDays(1));

        assertEquals(0.5, biblioteca.relatorios().taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    @Test
    void exemplarDevolvidoNaoContaComoEmprestado() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", "T-1");
        emprestarExemplarNovo("L1", "T-2");
        biblioteca.emprestimos().devolver("T-1", SEGUNDA.plusDays(1));

        assertEquals(0.5, biblioteca.relatorios().taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    @Test
    void relatoriosNaoAlteramOEstado() throws BibliotecaException {
        biblioteca.acervo().cadastrarItem("L1", "Refatoração", "Fowler", "livro", 2004);
        emprestarExemplarNovo("L1", "T-1");
        var itensAntes = biblioteca.acervo().listarItens();
        var exemplaresAntes = biblioteca.acervo().listarExemplares("L1");
        var usuariosAntes = biblioteca.usuarios().listarUsuarios();

        biblioteca.relatorios().emprestimosPorCategoria();
        biblioteca.relatorios().taxaDeOcupacaoDoAcervo();

        assertEquals(itensAntes, biblioteca.acervo().listarItens());
        assertEquals(exemplaresAntes, biblioteca.acervo().listarExemplares("L1"));
        assertEquals(usuariosAntes, biblioteca.usuarios().listarUsuarios());
    }
}
