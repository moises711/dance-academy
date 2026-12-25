package academia.ui.view;

import academia.db.Database;
import academia.service.AccesoService;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.sql.Statement;

/**
 * Pide quien entra al programa antes de dejar ver nada.
 *
 * Mientras no existio esta pantalla, cualquiera que abriera la aplicacion podia
 * todo y no quedaba rastro de quien habia hecho que. La puerta de verdad no es
 * esta ventana sino la comprobacion de permiso que hay en la capa de datos:
 * esto solo averigua quien es, y se lo entrega al programa.
 *
 * La primera vez no hay usuarios, asi que se crea el administrador inicial.
 */
public final class InicioSesionDialog {

    private InicioSesionDialog() {}

    /** Devuelve la sesion, o null si la persona desiste. */
    public static AccesoService.Sesion pedir() {
        boolean primeraVez = sinUsuarios();
        var acceso = new AccesoService();

        Dialog<AccesoService.Sesion> dialogo = new Dialog<>();
        dialogo.setTitle(primeraVez ? "New Dance · Crear el primer usuario" : "New Dance · Iniciar sesión");
        dialogo.setHeaderText(primeraVez
                ? "No hay ningún usuario todavía. Crea el administrador de la academia."
                : "Ingresa tu usuario y tu contraseña.");

        TextField usuario = new TextField();
        usuario.setPromptText("usuario");
        PasswordField clave = new PasswordField();
        clave.setPromptText("contraseña");
        PasswordField repetir = new PasswordField();
        repetir.setPromptText("repite la contraseña");

        Label error = new Label();
        error.setWrapText(true);
        error.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");

        GridPane rejilla = new GridPane();
        rejilla.setHgap(10);
        rejilla.setVgap(10);
        rejilla.setPadding(new Insets(16));
        rejilla.add(new Label("Usuario:"), 0, 0);
        rejilla.add(usuario, 1, 0);
        rejilla.add(new Label("Contraseña:"), 0, 1);
        rejilla.add(clave, 1, 1);
        int fila = 2;
        if (primeraVez) {
            rejilla.add(new Label("Repetir:"), 0, fila);
            rejilla.add(repetir, 1, fila);
            fila++;
            Label pista = new Label("La contraseña debe tener al menos 12 caracteres.");
            pista.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
            rejilla.add(pista, 1, fila++);
        }
        rejilla.add(error, 1, fila);
        GridPane.setHgrow(usuario, Priority.ALWAYS);
        GridPane.setHgrow(clave, Priority.ALWAYS);

        dialogo.getDialogPane().setContent(rejilla);
        ButtonType entrar = new ButtonType(primeraVez ? "Crear y entrar" : "Entrar",
                ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, entrar);

        dialogo.getDialogPane().lookupButton(entrar).addEventFilter(
                javafx.event.ActionEvent.ACTION, evento -> {
            error.setText("");
            String nombre = usuario.getText() == null ? "" : usuario.getText().trim();
            char[] secreto = clave.getText().toCharArray();
            if (nombre.isEmpty() || secreto.length == 0) {
                error.setText("Completa el usuario y la contraseña.");
                evento.consume();
                return;
            }
            if (primeraVez && !clave.getText().equals(repetir.getText())) {
                error.setText("Las dos contraseñas no coinciden.");
                evento.consume();
                return;
            }
            try {
                if (primeraVez) {
                    acceso.crearPrimerAdministrador(nombre, secreto);
                }
            } catch (Exception fallo) {
                error.setText("No se pudo crear el usuario. " + fallo.getMessage());
                evento.consume();
                return;
            }
            try {
                sesion = acceso.autenticar(nombre, secreto);
            } catch (Exception fallo) {
                // El mensaje no distingue entre usuario que no existe y clave
                // equivocada: decirlo delataria que usuarios existen.
                error.setText("Usuario o contraseña incorrectos.");
                evento.consume();
            }
        });

        dialogo.setResultConverter(boton -> boton == entrar ? sesion : null);
        return dialogo.showAndWait().orElse(null);
    }

    private static AccesoService.Sesion sesion;

    private static boolean sinUsuarios() {
        try (var c = Database.open(); Statement s = c.createStatement();
             var r = s.executeQuery("SELECT count(*) FROM usuarios")) {
            return r.next() && r.getLong(1) == 0;
        } catch (Exception e) {
            return true;
        }
    }
}
