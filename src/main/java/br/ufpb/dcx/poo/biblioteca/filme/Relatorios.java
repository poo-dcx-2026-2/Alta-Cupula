package br.ufpb.dcx.poo.biblioteca.filme;

import java.io.Serializable;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import br.ufpb.dcx.poo.biblioteca.contrato.*;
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
        throw new UnsupportedOperationException("Entrega 3: implementar itensMaisEmprestados");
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
        throw new UnsupportedOperationException("Entrega 3: implementar usuariosComAtraso");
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

}