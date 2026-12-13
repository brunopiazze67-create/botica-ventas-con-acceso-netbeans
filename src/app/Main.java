package app;

import java.io.IOException;
import java.util.Scanner;
import java.math.BigDecimal;
import model.Producto;
import inventory.Inventario;
import patterns.observer.AlertaConsola;
import patterns.factory.FabricaPago;
import patterns.factory.FabricaEfectivo;
import patterns.factory.FabricaTarjeta;
import patterns.factory.FabricaYape;
import patterns.facade.VentaFacade;
import controller.Controlador;
import security.AccesoInventario;

public class Main {
    public static void main(String[] args) throws IOException {
        Inventario inv = Inventario.instancia();
        inv.cargar();
        VentaFacade caja = new VentaFacade(inv);
        Controlador control = new Controlador(caja, inv);
        if (args.length > 0 && args[0].equals("demo")) {
            inv.suscribir(new AlertaConsola());
            System.out.println("Singleton: " + (inv == Inventario.instancia()));
            inv.productos.clear(); inv.productos.put("P1", new Producto("P1", "Jabón", new BigDecimal("5.50"), 6));
            control.vender("P1", 1, new FabricaEfectivo());
            control.vender("P1", 1, new FabricaTarjeta());
            control.vender("P1", 2, new FabricaYape());
            try { control.vender("P1", 99, new FabricaYape()); } catch (IllegalArgumentException e) { System.out.println("Rechazo esperado: " + e.getMessage()); }
            control.listar(); return;
        }
        mostrarMenu(control);
    }

    private static void mostrarMenu(Controlador control) throws IOException {
        Scanner entrada = new Scanner(System.in);
        AccesoInventario acceso = new AccesoInventario();
        if (!registrarUsuarioSiHaceFalta(entrada, acceso)) {
            return;
        }
        while (true) {
            System.out.println("""

                ================================================
                  BOTICA | Inventario y ventas
                ================================================
                  [1] Consultar inventario (usuario autorizado)
                  [2] Registrar venta
                  [3] Salir
                ------------------------------------------------""");
            System.out.print("  Elige una opción: ");
            if (!entrada.hasNextLine()) {
                return;
            }
            try {
                switch (entrada.nextLine().strip()) {
                    case "1" -> consultarInventario(entrada, control, acceso);
                    case "2" -> registrarVenta(entrada, control);
                    case "3" -> {
                        System.out.println("\n  Sesión finalizada.");
                        return;
                    }
                    default -> System.out.println("\n  Elige 1, 2 o 3.");
                }
            } catch (NumberFormatException e) {
                System.out.println("\n  Ingresa un número entero para la cantidad.");
            } catch (IllegalArgumentException e) {
                System.out.println("\n  " + e.getMessage());
            }
        }
    }

    private static boolean registrarUsuarioSiHaceFalta(Scanner entrada, AccesoInventario acceso) throws IOException {
        if (!acceso.requiereRegistro()) {
            return true;
        }
        System.out.println("\n  CONFIGURACIÓN DEL ACCESO AL INVENTARIO");
        System.out.println("  Crea la única cuenta autorizada. La contraseña debe tener al menos 8 caracteres.");
        while (true) {
            System.out.print("  Nombre de usuario: ");
            if (!entrada.hasNextLine()) {
                return false;
            }
            String usuario = entrada.nextLine();
            System.out.print("  Contraseña: ");
            if (!entrada.hasNextLine()) {
                return false;
            }
            char[] contrasena = entrada.nextLine().toCharArray();
            System.out.print("  Repite la contraseña: ");
            if (!entrada.hasNextLine()) {
                java.util.Arrays.fill(contrasena, '\0');
                return false;
            }
            char[] confirmacion = entrada.nextLine().toCharArray();
            try {
                if (!java.util.Arrays.equals(contrasena, confirmacion)) {
                    System.out.println("  Las contraseñas no coinciden. Intenta de nuevo.");
                    continue;
                }
                acceso.registrar(usuario, contrasena);
                System.out.println("  Cuenta creada. Solo esta cuenta podrá consultar el inventario.");
                return true;
            } catch (IllegalArgumentException error) {
                System.out.println("  " + error.getMessage());
            } finally {
                java.util.Arrays.fill(contrasena, '\0');
                java.util.Arrays.fill(confirmacion, '\0');
            }
        }
    }

    private static void consultarInventario(Scanner entrada, Controlador control, AccesoInventario acceso)
            throws IOException {
        System.out.println("\n  ACCESO RESTRINGIDO AL INVENTARIO");
        System.out.print("  Usuario: ");
        String usuario = entrada.nextLine();
        System.out.print("  Contraseña: ");
        char[] contrasena = entrada.nextLine().toCharArray();
        boolean autorizado;
        try {
            autorizado = acceso.autenticar(usuario, contrasena);
        } finally {
            java.util.Arrays.fill(contrasena, '\0');
        }
        if (!autorizado) {
            System.out.println("  Usuario o contraseña incorrectos.");
            return;
        }
        System.out.println("\n  INVENTARIO");
        control.listar();
        System.out.println("\n  [0] Volver al menú");
        while (true) {
            System.out.print("  Escribe 0 y pulsa Enter: ");
            if (!entrada.hasNextLine() || entrada.nextLine().strip().equals("0")) {
                return;
            }
            System.out.println("  Pulsa 0 para regresar al menú principal.");
        }
    }

    private static void registrarVenta(Scanner entrada, Controlador control) throws IOException {
        System.out.println("\n  REGISTRAR VENTA");
        System.out.print("  Código del producto: ");
        String id = entrada.nextLine().strip();
        System.out.print("  Cantidad: ");
        int cantidad = Integer.parseInt(entrada.nextLine().strip());

        System.out.println("""

                  MEDIO DE PAGO
                  [1] Efectivo   [2] Tarjeta   [3] Yape""");
        System.out.print("  Elige un medio de pago: ");
        FabricaPago fabrica = switch (entrada.nextLine().strip()) {
            case "1" -> new FabricaEfectivo();
            case "2" -> new FabricaTarjeta();
            case "3" -> new FabricaYape();
            default -> throw new IllegalArgumentException("Elige 1, 2 o 3 para el medio de pago.");
        };
        System.out.println("\n  RESUMEN DE LA OPERACIÓN");
        System.out.println("  ------------------------------------------------");
        control.vender(id, cantidad, fabrica);
    }
}
