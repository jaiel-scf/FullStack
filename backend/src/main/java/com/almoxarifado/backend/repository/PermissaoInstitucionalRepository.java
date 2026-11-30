package com.almoxarifado.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class PermissaoInstitucionalRepository {
    private final JdbcTemplate jdbc;
    public PermissaoInstitucionalRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }
    public List<Long> estoques(Long usuarioId) {
        return jdbc.queryForList("SELECT e.id FROM usuario_estoques u JOIN estoques e ON e.id=u.estoque_id WHERE u.usuario_id=? AND e.ativo=true ORDER BY e.id", Long.class, usuarioId);
    }
    public List<Long> departamentos(Long usuarioId) {
        return jdbc.queryForList("SELECT d.id FROM usuario_departamentos u JOIN departamentos d ON d.id=u.departamento_id WHERE u.usuario_id=? AND d.ativo=true ORDER BY d.id", Long.class, usuarioId);
    }
    public void substituir(Long usuarioId, List<Long> estoques, List<Long> departamentos) {
        jdbc.update("DELETE FROM usuario_estoques WHERE usuario_id=?", usuarioId);
        jdbc.update("DELETE FROM usuario_departamentos WHERE usuario_id=?", usuarioId);
        for (Long id : estoques) jdbc.update("INSERT INTO usuario_estoques(usuario_id,estoque_id) VALUES (?,?)", usuarioId,id);
        for (Long id : departamentos) jdbc.update("INSERT INTO usuario_departamentos(usuario_id,departamento_id) VALUES (?,?)", usuarioId,id);
    }
    public boolean bloquearUsuario(Long usuarioId) {
        return !jdbc.queryForList("SELECT id FROM usuario WHERE id=? FOR UPDATE", Long.class, usuarioId).isEmpty();
    }
}
