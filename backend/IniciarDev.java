import java.io.Console;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.Locale;

class IniciarDev {
    private static final String URL = "jdbc:postgresql://db.nrpqeeqqkrrkowlpjkyn.supabase.co:5432/postgres?sslmode=require";
    private static final String USUARIO = "sia_backend_dev";

    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) {
            System.err.println("Execute em um terminal interativo.");
            System.exit(1);
        }
        char[] entrada = console.readPassword("Senha do banco DEV: ");
        if (entrada == null || entrada.length == 0) {
            System.err.println("Senha nao informada.");
            System.exit(1);
        }
        String senha = new String(entrada);
        Arrays.fill(entrada, '\0');
        try (var conexao = DriverManager.getConnection(URL, USUARIO, senha);
             var consulta = conexao.createStatement();
             var resultado = consulta.executeQuery("SELECT current_user, count(*) FROM public.estoques")) {
            if (!resultado.next() || !USUARIO.equals(resultado.getString(1))) {
                throw new IllegalStateException("Identidade do banco inesperada.");
            }
            System.out.println("Conexao DEV validada. Estoques: " + resultado.getLong(2));
        } catch (java.sql.SQLException e) {
            System.err.println("Falha na validacao DEV. SQLState: " + e.getSQLState());
            System.exit(1);
        }

        var executavelJava = Path.of(System.getProperty("java.home"), "bin", "java.exe").toString();
        var processo = new ProcessBuilder(executavelJava, "-jar", "target/backend-0.0.1-SNAPSHOT.jar");
        Map<String, String> ambiente = processo.environment();
        // Ambiente minimo: nao herdar configuracoes Spring, credenciais ou integracoes de producao.
        ambiente.keySet().removeIf(k -> !java.util.Set.of("SYSTEMROOT", "WINDIR", "PATH", "TEMP", "TMP", "USERPROFILE", "SYSTEMDRIVE", "COMSPEC").contains(k.toUpperCase(Locale.ROOT)));
        ambiente.put("DB_URL", URL);
        ambiente.put("DB_USERNAME", USUARIO);
        ambiente.put("DB_PASSWORD", senha);
        byte[] chave = new byte[32];
        new SecureRandom().nextBytes(chave);
        ambiente.put("JWT_SECRET", Base64.getEncoder().encodeToString(chave));
        ambiente.put("FRONTEND_URL", "http://127.0.0.1:5500/frontend");
        ambiente.put("SPRING_DATASOURCE_URL", URL);
        ambiente.put("SPRING_DATASOURCE_USERNAME", USUARIO);
        ambiente.put("SPRING_DATASOURCE_PASSWORD", senha);
        ambiente.put("SPRING_JPA_HIBERNATE_DDL_AUTO", "none");
        ambiente.put("LOGGING_FILE_NAME", "target/startup-dev.log");
        System.out.println("Iniciando backend DEV. Log: target/startup-dev.log");
        var filho = processo.inheritIO().start();
        ambiente.remove("DB_PASSWORD");
        ambiente.remove("SPRING_DATASOURCE_PASSWORD");
        Runtime.getRuntime().addShutdownHook(new Thread(filho::destroy));
        System.exit(filho.waitFor());
    }
}
