package br.ufpb.dcx.poo.biblioteca.filme;

import java.io.Serializable;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.ufpb.dcx.poo.biblioteca.contrato.*;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.DadosInvalidosException;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.PersistenciaException;

public class Relatorios implements RelatorioService, Serializable {

    private final AcervoFilme acervo;
    private final Emprestimo emprestimos;
    private final UsuarioService usuarios;

    public Relatorios(AcervoFilme acervo, Emprestimo emprestimos, UsuarioService usuarios) {
        this.acervo = acervo;
        this.emprestimos = emprestimos;
        this.usuarios = usuarios;
    }


    @Override
    public List<ItemView> itensMaisEmprestados(int n) {
        if (n <= 0) {
            throw new DadosInvalidosException("n deve ser maior que zero.");
        }
        Map<String, Long> emprestimosPorItem = emprestimos.todos().stream()
                .map(e -> codigoDoItemDoTombo(e.tombo()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        Comparator<ItemView> maisEmprestadoPrimeiro =
                Comparator.comparingLong((ItemView item) -> emprestimosPorItem.get(item.codigo())).reversed()
                        .thenComparing(ItemView::titulo, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ItemView::codigo);

        return acervo.listarItens().stream()
                .filter(item -> emprestimosPorItem.containsKey(item.codigo()))
                .sorted(maisEmprestadoPrimeiro)
                .limit(n)
                .toList();
    }

    @Override
    public Map<String, Long> emprestimosPorCategoria() {
        return emprestimos.todos().stream()
                .map(e -> categoriaDoTombo(e.tombo()))
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(String::toLowerCase, Collectors.counting()));
    }

    @Override
    public List<UsuarioView> usuariosComAtraso(LocalDate data) {
        if (data == null) {
            throw new DadosInvalidosException("A data é obrigatória.");
        }
        Set<String> matriculasEmAtraso = emprestimos.listarAtrasados(data).stream()
                .map(EmprestimoView::matricula)
                .collect(Collectors.toSet());

        return usuarios.listarUsuarios().stream()
                .filter(usuario -> matriculasEmAtraso.contains(usuario.matricula()))
                .sorted(Comparator.comparing(UsuarioView::matricula))
                .toList();
    }

    @Override
    public double taxaDeOcupacaoDoAcervo() {
        List<Exemplar> emCirculacao = acervo.itens().stream()
                .flatMap(item -> item.getExemplares().stream())
                .filter(e -> e.getStatus() != StatusExemplar.INDISPONIVEL)
                .toList();
        if (emCirculacao.isEmpty()) {
            return 0.0;
        }
        long emprestados = emCirculacao.stream()
                .filter(e -> e.getStatus() == StatusExemplar.EMPRESTADO)
                .count();
        return (double) emprestados / emCirculacao.size();
    }

    @Override
    public int importarItensEmLote(Path arquivo) throws PersistenciaException {
        throw new UnsupportedOperationException("Entrega 3: implementar importarItensEmLote");
    }

    private String categoriaDoTombo(String tombo) {
        Exemplar exemplar = acervo.localizarExemplar(tombo);
        return acervo.localizarItem(exemplar.getCodigoDoItem()).getCategoria();
    }

    private String codigoDoItemDoTombo(String tombo) {
        return acervo.localizarExemplar(tombo).getCodigoDoItem();
    }

}