
package com.almoxarifado.backend.service;

import com.almoxarifado.backend.model.Usuario;
import com.almoxarifado.backend.repository.UsuarioRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

// Regras relacionadas aos usuários
@Service
public class UsuarioService {

        private final UsuarioRepository usuarioRepository;
        private final PasswordEncoder passwordEncoder;
        private final EmailService emailService;

        public UsuarioService(
                        UsuarioRepository usuarioRepository,
                        PasswordEncoder passwordEncoder,
                        EmailService emailService) {

                this.usuarioRepository = usuarioRepository;
                this.passwordEncoder = passwordEncoder;
                this.emailService = emailService;
        }

        // Faz a autenticação do usuário
        public Usuario autenticar(String email, String senha) {

                String emailTratado = email.trim().toLowerCase();

                Usuario usuario = usuarioRepository.findByEmail(emailTratado)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.UNAUTHORIZED,
                                                "Email ou senha inválidos"));

                if (Boolean.FALSE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                if (usuario.getSenhaHash() == null
                                || usuario.getSenhaHash().isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Usuário ainda não possui senha cadastrada");
                }

                if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
                        throw new ResponseStatusException(
                                        HttpStatus.UNAUTHORIZED,
                                        "Email ou senha inválidos");
                }

                return usuario;
        }

        // Define uma nova senha
        public Usuario definirSenha(Long id, String senha) {

                Usuario usuario = usuarioRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Usuário não encontrado"));

                usuario.setSenhaHash(passwordEncoder.encode(senha));

                return usuarioRepository.save(usuario);
        }

        // Altera a senha no primeiro acesso
        // A senha padrão já foi conferida no login inicial
        public void alterarSenhaPrimeiroAcesso(
                        Long id,
                        String novaSenha) {

                Usuario usuario = usuarioRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Usuário não encontrado"));

                if (!Boolean.TRUE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                // Somente usuários no primeiro acesso podem usar essa rota
                if (!Boolean.TRUE.equals(usuario.getPrimeiroAcesso())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Primeiro acesso já concluído");
                }

                validarNovaSenha(novaSenha);

                // Impede reutilizar a senha padrão
                if (usuario.getSenhaHash() != null
                                && passwordEncoder.matches(
                                                novaSenha, usuario.getSenhaHash())) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A nova senha deve ser diferente da senha inicial");
                }

                // Salva a senha criptografada
                usuario.setSenhaHash(passwordEncoder.encode(novaSenha));

                // Marca o primeiro acesso como concluído
                usuario.setPrimeiroAcesso(false);

                usuarioRepository.save(usuario);
        }

        // Altera a senha do próprio usuário autenticado
        public void alterarMinhaSenha(
                        Long id,
                        String senhaAtual,
                        String novaSenha) {

                Usuario usuario = usuarioRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Usuário não encontrado"));

                if (!Boolean.TRUE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                // Confere a senha atual
                if (senhaAtual == null || senhaAtual.isBlank()
                                || usuario.getSenhaHash() == null
                                || !passwordEncoder.matches(
                                                senhaAtual, usuario.getSenhaHash())) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Senha atual incorreta");
                }

                // Valida a nova senha
                validarNovaSenha(novaSenha);

                // Impede repetir a senha atual
                if (passwordEncoder.matches(
                                novaSenha, usuario.getSenhaHash())) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A nova senha deve ser diferente da senha atual");
                }

                // Salva a nova senha criptografada
                usuario.setSenhaHash(passwordEncoder.encode(novaSenha));

                usuarioRepository.save(usuario);
        }

        // Solicita recuperação de senha por e-mail
        public void solicitarRedefinicaoSenha(String email) {

                if (email == null || email.isBlank()) {
                        return;
                }

                String emailTratado = email.trim().toLowerCase();

                Optional<Usuario> usuarioEncontrado = usuarioRepository.findByEmail(emailTratado);

                // Não revela se o e-mail está cadastrado
                if (usuarioEncontrado.isEmpty()) {
                        return;
                }

                Usuario usuario = usuarioEncontrado.get();

                if (Boolean.FALSE.equals(usuario.getAtivo())) {
                        return;
                }

                // Gera um token temporário
                String token = UUID.randomUUID().toString();

                // O link expira em 3 minutos
                Instant expiracao = Instant.now().plus(
                                3, ChronoUnit.MINUTES);

                usuario.setTokenRedefinicao(token);
                usuario.setTokenExpiraEm(expiracao);

                usuarioRepository.save(usuario);

                // Envia o e-mail
                emailService.enviarEmailRedefinicao(
                                usuario.getEmail(),
                                usuario.getNome(),
                                token);
        }

        // Redefine a senha pelo link recebido no e-mail
        public void redefinirSenhaPorToken(
                        String token,
                        String novaSenha) {

                if (token == null || token.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Token inválido");
                }

                Usuario usuario = usuarioRepository
                                .findByTokenRedefinicao(token)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.BAD_REQUEST,
                                                "Link de redefinição inválido"));

                if (Boolean.FALSE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                if (usuario.getTokenExpiraEm() == null
                                || usuario.getTokenExpiraEm().isBefore(Instant.now())) {

                        limparTokenRedefinicao(usuario);

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "O link de redefinição expirou");
                }

                validarNovaSenha(novaSenha);

                // Impede utilizar a mesma senha
                if (usuario.getSenhaHash() != null
                                && passwordEncoder.matches(
                                                novaSenha, usuario.getSenhaHash())) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A nova senha deve ser diferente da senha atual");
                }

                usuario.setSenhaHash(passwordEncoder.encode(novaSenha));

                // Recuperação por e-mail também conclui primeiro acesso
                usuario.setPrimeiroAcesso(false);

                // Impede reutilização do link
                usuario.setTokenRedefinicao(null);
                usuario.setTokenExpiraEm(null);

                usuarioRepository.save(usuario);
        }

        // Valida a nova senha
        private void validarNovaSenha(String novaSenha) {

                if (novaSenha == null || novaSenha.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe a nova senha");
                }

                if (novaSenha.length() < 6) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "A senha deve possuir pelo menos 6 caracteres");
                }
        }

        // Limpa token de recuperação
        private void limparTokenRedefinicao(Usuario usuario) {

                usuario.setTokenRedefinicao(null);
                usuario.setTokenExpiraEm(null);

                usuarioRepository.save(usuario);
        }

        // Cadastra ou reativa um usuário
        @Transactional
        public Usuario cadastrarUsuario(
                        String nome,
                        String email,
                        String senha,
                        String perfil) {

                usuarioRepository.bloquearUsuariosParaEdicao();

                if (!"admin".equals(perfil)
                                && !"usuario".equals(perfil)) {

                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Perfil inválido");
                }

                String emailTratado = email.trim().toLowerCase();

                Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(emailTratado);

                if (usuarioExistente.isPresent()) {

                        Usuario usuario = usuarioExistente.get();

                        if (!Boolean.FALSE.equals(usuario.getAtivo())) {
                                throw new ResponseStatusException(
                                                HttpStatus.CONFLICT,
                                                "Já existe um usuário ativo com este e-mail");
                        }

                        // Reativa o usuário
                        usuario.setNome(nome.trim());
                        usuario.setEmail(emailTratado);
                        usuario.setSenhaHash(passwordEncoder.encode(senha));
                        usuario.setPerfil(perfil);
                        usuario.setAtivo(true);
                        usuario.setPrimeiroAcesso(true);
                        usuario.setTokenRedefinicao(null);
                        usuario.setTokenExpiraEm(null);

                        return usuarioRepository.save(usuario);
                }

                // Cria novo usuário
                Usuario usuario = new Usuario();

                usuario.setNome(nome.trim());
                usuario.setEmail(emailTratado);
                usuario.setSenhaHash(passwordEncoder.encode(senha));
                usuario.setPerfil(perfil);
                usuario.setAtivo(true);
                usuario.setPrimeiroAcesso(true);

                return usuarioRepository.save(usuario);
        }

        // Busca os dados do próprio usuário
        public Usuario buscarPorId(Long id) {

                Usuario usuario = usuarioRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Usuário não encontrado"));

                if (!Boolean.TRUE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                return usuario;
        }

        // Atualiza o nome e o e-mail do próprio usuário
        public Usuario atualizarPerfil(Long id, String nome, String email) {

                Usuario usuario = usuarioRepository.findById(id)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Usuário não encontrado"));

                if (!Boolean.TRUE.equals(usuario.getAtivo())) {
                        throw new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Usuário inativo");
                }

                if (nome == null || nome.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe o nome");
                }

                if (email == null || email.isBlank()) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe o e-mail");
                }

                String emailTratado = email.trim().toLowerCase();

                Optional<Usuario> usuarioExistente = usuarioRepository.findByEmail(emailTratado);

                if (usuarioExistente.isPresent()
                                && !usuarioExistente.get().getId().equals(id)) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Este e-mail já está sendo utilizado");
                }

                usuario.setNome(nome.trim());
                usuario.setEmail(emailTratado);

                return usuarioRepository.save(usuario);
        }

        // Lista os usuários
        public List<Usuario> listarTodos() {
                return usuarioRepository.findAll();
        }

        // Atualiza somente o nome do usuário autenticado
        public Usuario atualizarMeuNome(Long id, String nome) {

                if (nome == null || nome.trim().length() < 3 || nome.trim().length() > 120) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Informe um nome entre 3 e 120 caracteres");
                }

                Usuario usuario = buscarPorId(id);

                usuario.setNome(nome.trim());

                return usuarioRepository.save(usuario);
        }

        // Anonimiza dados pessoais após solicitação de exclusão verificada.
        // Mantém o ID para preservar a integridade do histórico operacional.
        @Transactional
        public void excluirDadosPessoais(Long id) {
                List<Usuario> usuarios = usuarioRepository.bloquearUsuariosParaEdicao();
                Usuario usuario = buscarUsuarioBloqueado(usuarios, id);
                protegerUltimoAdministrador(usuarios, usuario, usuario.getPerfil(), false);

                usuario.setAtivo(false);
                usuario.setNome("Usuário excluído");
                usuario.setEmail("excluido-" + id + "@conta-inativa.invalid");
                usuario.setSenhaHash(passwordEncoder.encode(UUID.randomUUID().toString()));
                usuario.setPrimeiroAcesso(false);
                usuario.setTokenRedefinicao(null);
                usuario.setTokenExpiraEm(null);
                usuarioRepository.save(usuario);
        }

        @Transactional
        public Usuario editarUsuario(Long id, Long administradorId, String nome,
                        String email, String perfil, Boolean ativo) {

                List<Usuario> usuarios = usuarioRepository.bloquearUsuariosParaEdicao();
                validarAdministrador(usuarios, administradorId);

                if (Objects.equals(id, administradorId)) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                                        "Não é permitido editar a própria conta por esta operação");
                }

                if (nome == null || nome.isBlank() || email == null
                                || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                                || ativo == null
                                || (!"admin".equals(perfil) && !"usuario".equals(perfil))) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                        "Informe nome, e-mail, perfil e situação válidos");
                }

                Usuario usuario = buscarUsuarioBloqueado(usuarios, id);
                String emailTratado = email.trim().toLowerCase(Locale.ROOT);

                if (usuarios.stream().anyMatch(u -> !Objects.equals(u.getId(), id)
                                && emailTratado.equalsIgnoreCase(u.getEmail()))) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                        "Já existe um usuário com este e-mail");
                }

                protegerUltimoAdministrador(usuarios, usuario, perfil, ativo);

                if (!Objects.equals(usuario.getEmail(), emailTratado)
                                || !Objects.equals(usuario.getAtivo(), ativo)) {
                        usuario.setTokenRedefinicao(null);
                        usuario.setTokenExpiraEm(null);
                }

                usuario.setNome(nome.trim());
                usuario.setEmail(emailTratado);
                usuario.setPerfil(perfil);
                usuario.setAtivo(ativo);
                return usuarioRepository.save(usuario);
        }

        private Usuario buscarUsuarioBloqueado(List<Usuario> usuarios, Long id) {
                return usuarios.stream().filter(u -> Objects.equals(u.getId(), id))
                                .findFirst().orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        }

        private void validarAdministrador(List<Usuario> usuarios, Long id) {
                if (usuarios.stream().noneMatch(u -> Objects.equals(u.getId(), id)
                                && Boolean.TRUE.equals(u.getAtivo()) && "admin".equals(u.getPerfil()))) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                                        "Operação restrita a administradores ativos");
                }
        }

        private void protegerUltimoAdministrador(List<Usuario> usuarios, Usuario usuario,
                        String novoPerfil, Boolean novoAtivo) {
                if ("admin".equals(usuario.getPerfil()) && Boolean.TRUE.equals(usuario.getAtivo())
                                && (!"admin".equals(novoPerfil) || !Boolean.TRUE.equals(novoAtivo))
                                && usuarios.stream().noneMatch(u -> !Objects.equals(u.getId(), usuario.getId())
                                                && "admin".equals(u.getPerfil())
                                                && Boolean.TRUE.equals(u.getAtivo()))) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT,
                                        "O sistema deve manter pelo menos um administrador ativo");
                }
        }

        // Inativa o usuário sem apagar seu histórico
        @Transactional
        public void excluirUsuario(Long id) {

                List<Usuario> usuarios = usuarioRepository.bloquearUsuariosParaEdicao();
                Usuario usuario = buscarUsuarioBloqueado(usuarios, id);
                protegerUltimoAdministrador(usuarios, usuario, usuario.getPerfil(), false);

                usuario.setAtivo(false);

                // Invalida recuperação pendente
                usuario.setTokenRedefinicao(null);
                usuario.setTokenExpiraEm(null);

                usuarioRepository.save(usuario);
        }
}
