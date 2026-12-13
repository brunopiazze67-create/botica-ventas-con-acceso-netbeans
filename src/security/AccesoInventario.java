package security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class AccesoInventario {
    private static final Path ARCHIVO = Path.of("usuario-inventario.txt");
    private static final int ITERACIONES = 210_000;
    private static final int TAMANO_SAL = 16;
    private static final int TAMANO_HASH_BITS = 256;
    private static final int TAMANO_HASH_BYTES = TAMANO_HASH_BITS / Byte.SIZE;

    public boolean requiereRegistro() {
        return !Files.exists(ARCHIVO);
    }

    public void registrar(String usuario, char[] contrasena) throws IOException {
        String nombre = usuario == null ? "" : usuario.strip();
        if (nombre.isEmpty() || nombre.contains(";") || nombre.contains("\n") || nombre.contains("\r")) {
            throw new IllegalArgumentException("El nombre de usuario no puede estar vacío ni contener punto y coma.");
        }
        validarContrasena(contrasena);

        byte[] sal = new byte[TAMANO_SAL];
        new SecureRandom().nextBytes(sal);
        byte[] hash = derivarHash(contrasena, sal);
        String contenido = nombre + ";" + Base64.getEncoder().encodeToString(sal)
                + ";" + Base64.getEncoder().encodeToString(hash) + System.lineSeparator();
        Files.writeString(ARCHIVO, contenido, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    }

    public boolean autenticar(String usuario, char[] contrasena) throws IOException {
        String[] campos = Files.readString(ARCHIVO, StandardCharsets.UTF_8).strip().split(";", -1);
        if (campos.length != 3 || campos[0].isEmpty()) {
            throw new IOException("El archivo de acceso al inventario está dañado.");
        }

        byte[] sal;
        byte[] hashGuardado;
        try {
            sal = Base64.getDecoder().decode(campos[1]);
            hashGuardado = Base64.getDecoder().decode(campos[2]);
        } catch (IllegalArgumentException error) {
            throw new IOException("El archivo de acceso al inventario está dañado.", error);
        }
        if (sal.length != TAMANO_SAL || hashGuardado.length != TAMANO_HASH_BYTES) {
            throw new IOException("El archivo de acceso al inventario está dañado.");
        }

        byte[] hashIngresado = derivarHash(contrasena, sal);
        boolean usuarioValido = campos[0].equals(usuario == null ? "" : usuario.strip());
        return usuarioValido & MessageDigest.isEqual(hashGuardado, hashIngresado);
    }

    private static void validarContrasena(char[] contrasena) {
        if (contrasena == null || contrasena.length < 8) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        }
    }

    private static byte[] derivarHash(char[] contrasena, byte[] sal) throws IOException {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena, sal, ITERACIONES, TAMANO_HASH_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new IOException("No se pudo verificar la contraseña del inventario.", error);
        } finally {
            especificacion.clearPassword();
        }
    }
}
