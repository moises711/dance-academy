package academia.ui.view;

import academia.db.Database;
import academia.service.AccesoService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

import java.sql.Statement;

/**
 * Alta y baja de los usuarios que entran al programa.
 *
 * Sin esta pantalla los roles existian pero no se podian usar: la academia se
 * quedaba con el primer administrador y nadie mas. Las reglas duras —solo un
 * administrador puede crear usuarios, y no se puede desactivar al ultimo
 * administrador activo— viven en AccesoService, no aqui: esto es la ventana.
 */
public final class GestionUsuariosView extends VBox {

    /** Una fila de la tabla. Publica porque JavaFX la lee por reflexion. */
    public record Fila(long id, String nombre, String rol, String estado) {
        public long getId() { return id; }
        public String getNombre() { return nombre; }
        public String getRol() { return rol; }
        public String getEstado() { return estado; }
    }

    private final AccesoService.Sesion sesion;
    private final AccesoService acceso = new AccesoService();
    private final ObservableList<Fila> filas = FXCollections.observableArrayList();
    private final Label aviso = new Label();

    public GestionUsuariosView(AccesoService.Sesion sesion) {
        this.sesion = sesion;
        setSpacing(16);
        getStyleClass().add("card");
        setPadding(new Insets(28));
        setMaxWidth(700);

        Label titulo = new Label("Usuarios del sistema");
        titulo.setStyle("-fx-font-size: 16px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label pista = new Label("Cada persona entra con su propio usuario; así queda constancia de quién hizo cada cosa.");
        pista.setWrapText(true);
        pista.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        if (!esAdministrador()) {
            Label soloAdmin = new Label("Solo un administrador puede ver y cambiar los usuarios.");
            soloAdmin.setWrapText(true);
            soloAdmin.setStyle("-fx-font-size: 12px; -fx-text-fill: #b45309;");
            getChildren().addAll(titulo, soloAdmin);
            return;
        }

        TableView<Fila> tabla = new TableView<>(filas);
        tabla.setPrefHeight(190);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.getColumns().addAll(columna("USUARIO", "nombre"), columna("ROL", "rol"), columna("ESTADO", "estado"));

        TextField nombre = new TextField();
        nombre.setPromptText("usuario");
        PasswordField clave = new PasswordField();
        clave.setPromptText("contraseña (mínimo 12)");
        ComboBox<AccesoService.Rol> rol = new ComboBox<>(
                FXCollections.observableArrayList(AccesoService.Rol.values()));
        rol.setValue(AccesoService.Rol.OPERADOR);

        Button crear = new Button("Crear usuario");
        crear.getStyleClass().add("btn-primary");
        crear.setOnAction(e -> crear(nombre, clave, rol));

        Button desactivar = new Button("Desactivar seleccionado");
        desactivar.getStyleClass().add("btn-secondary");
        desactivar.setOnAction(e -> desactivar(tabla.getSelectionModel().getSelectedItem()));

        aviso.setWrapText(true);
        aviso.setStyle("-fx-font-size: 12px;");

        GridPane alta = new GridPane();
        alta.setHgap(10);
        alta.setVgap(10);
        alta.add(new Label("Usuario:"), 0, 0);
        alta.add(nombre, 1, 0);
        alta.add(new Label("Contraseña:"), 0, 1);
        alta.add(clave, 1, 1);
        alta.add(new Label("Rol:"), 0, 2);
        alta.add(rol, 1, 2);
        GridPane.setHgrow(nombre, Priority.ALWAYS);
        GridPane.setHgrow(clave, Priority.ALWAYS);

        getChildren().addAll(titulo, pista, tabla, alta,
                new HBox(10, crear, desactivar), aviso);
        recargar();
    }

    private TableColumn<Fila, String> columna(String titulo, String campo) {
        TableColumn<Fila, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(new PropertyValueFactory<>(campo));
        return c;
    }

    private boolean esAdministrador() {
        try {
            sesion.exigir(AccesoService.Rol.ADMIN);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void crear(TextField nombre, PasswordField clave, ComboBox<AccesoService.Rol> rol) {
        String quien = nombre.getText() == null ? "" : nombre.getText().trim();
        if (quien.isEmpty()) { decir("Escribe el nombre del usuario.", true); return; }
        try {
            acceso.crearUsuario(sesion, quien, clave.getText().toCharArray(), rol.getValue());
            nombre.clear();
            clave.clear();
            decir("Usuario «" + quien + "» creado como " + rol.getValue() + ".", false);
            recargar();
        } catch (Exception fallo) {
            decir("No se pudo crear el usuario. " + fallo.getMessage(), true);
        }
    }

    private void desactivar(Fila fila) {
        if (fila == null) { decir("Elige primero un usuario de la lista.", true); return; }
        if ("Desactivado".equals(fila.estado())) {
            decir("Ese usuario ya está desactivado.", true);
            return;
        }
        // Se avisa antes con el motivo concreto. El servicio tambien lo impide,
        // pero su error es generico y no le dice a nadie que esta pasando.
        if ("ADMIN".equals(fila.rol()) && administradoresActivos() <= 1) {
            decir("No se puede desactivar: es el único administrador activo y la academia "
                    + "se quedaría sin quien gestione los usuarios.", true);
            return;
        }
        try {
            acceso.desactivar(sesion, fila.id());
            recargar();
            decir("Usuario «" + fila.nombre() + "» desactivado.", false);
        } catch (Exception fallo) {
            decir("No se pudo desactivar. " + fallo.getMessage(), true);
        }
    }

    private long administradoresActivos() {
        return filas.stream().filter(f -> "ADMIN".equals(f.rol()) && "Activo".equals(f.estado())).count();
    }

    private void decir(String texto, boolean malo) {
        aviso.setText(texto);
        aviso.setStyle("-fx-font-size: 12px; -fx-text-fill: " + (malo ? "#dc2626" : "#15803d") + ";");
    }

    private void recargar() {
        filas.clear();
        try (var c = Database.open(); Statement s = c.createStatement();
             var r = s.executeQuery("SELECT id,nombre,rol,activo FROM usuarios ORDER BY nombre")) {
            while (r.next()) {
                filas.add(new Fila(r.getLong("id"), r.getString("nombre"), r.getString("rol"),
                        r.getInt("activo") == 1 ? "Activo" : "Desactivado"));
            }
        } catch (Exception e) {
            decir("No se pudo leer la lista de usuarios. " + e.getMessage(), true);
        }
    }
}
