package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.ResponsiveRow;
import academia.ui.ResponsiveTables;
import academia.ui.UIComponents;
import academia.ui.model.Models.Instructor;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class FichaInstructorView extends VBox {
    public record Contacto(String dni, String telefono, String correo) {}

    public FichaInstructorView(Instructor instructor, String estado, Contacto contacto, Consumer<Contacto> onGuardar,
                              Runnable onVolver, Consumer<String> onIrAFinanzas) {
        super(20);
        setPadding(new Insets(24));
        setMinWidth(0);
        getStyleClass().addAll("content-area", "instructor-profile");

        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
                setSpacing(14);
            } else if (w < 950) {
                setPadding(new Insets(20));
                setSpacing(18);
            } else {
                setPadding(new Insets(32));
                setSpacing(24);
            }
        });

        Button volver = new Button("Volver");
        volver.getStyleClass().add("btn-secondary");
        volver.setOnAction(e -> onVolver.run());
        Button regresar = UIComponents.botonAccion("arrow_back", "#475569", "Volver a Instructores");
        regresar.getStyleClass().add("instructor-profile-back");
        regresar.setOnAction(e -> onVolver.run());
        Label tituloFicha = new Label("Ficha del instructor");
        tituloFicha.getStyleClass().add("page-title");
        HBox cabecera = new HBox(12, regresar, tituloFicha);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label nombre = new Label(instructor.nombre());
        nombre.getStyleClass().add("card-title");
        nombre.setWrapText(true);
        StackPane avatar = new StackPane(new Label(instructor.iniciales()));
        avatar.getStyleClass().add("instructor-profile-avatar");
        avatar.setMaxSize(72, 72);

        FlowPane disciplinas = new FlowPane(6, 6);
        disciplinas.setAlignment(Pos.CENTER);
        instructor.disciplinas().forEach(d -> disciplinas.getChildren().add(UIComponents.crearChipDisciplina(d)));

        Label dniVisible = itemContacto("badge", contacto.dni(), "DNI");
        Label telefonoVisible = itemContacto("phone", contacto.telefono(), "Teléfono");
        Label correoVisible = itemContacto("mail", contacto.correo(), "Correo");
        Label tarifa = itemContacto("payments", UIComponents.formatMoney(instructor.tarifaHora()) + " / hora", "Tarifa");
        VBox contactos = new VBox(10, dniVisible, telefonoVisible, correoVisible, tarifa);
        contactos.getStyleClass().add("instructor-profile-contact");

        Button editar = new Button("Editar");
        editar.getStyleClass().add("btn-primary");
        HBox acciones = new HBox(10, volver, editar);
        acciones.setAlignment(Pos.CENTER);
        VBox perfil = new VBox(12, avatar, nombre, UIComponents.statusBadge(estado), disciplinas,
                contactos, acciones);
        perfil.setAlignment(Pos.TOP_CENTER);
        perfil.getStyleClass().add("card");

        TextField dni = new TextField(contacto.dni());
        dni.setId("instructor-dni");
        dni.setEditable(false);
        dni.setPromptText("Sin DNI registrado");

        TextField telefono = new TextField(contacto.telefono());
        telefono.setId("instructor-telefono");
        telefono.setPromptText("Ej. 987654321");

        TextField correo = new TextField(contacto.correo());
        correo.setId("instructor-correo");
        correo.setPromptText("Ej. nombre@correo.com");

        Label nota = new Label("Demostración. Los cambios se conservan durante esta sesión.");
        nota.setWrapText(true);
        Label mensaje = new Label();
        mensaje.setWrapText(true);
        mensaje.setMinHeight(18);
        mensaje.setVisible(false);

        Button guardar = new Button("Guardar cambios");
        guardar.getStyleClass().add("btn-primary");
        guardar.setOnAction(e -> {
            String numero = telefono.getText().strip().replaceAll("[\\s()-]", "");
            String email = correo.getText().strip();
            if (!numero.matches("9\\d{8}")) {
                mensaje.setText("Ingresa un teléfono de 9 dígitos que empiece con 9.");
                telefono.requestFocus();
            } else if (!email.isEmpty() && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
                mensaje.setText("Ingresa un correo electrónico válido.");
                correo.requestFocus();
            } else {
                onGuardar.accept(new Contacto(contacto.dni(), numero, email));
                telefono.setText(numero);
                correo.setText(email);
                telefonoVisible.setText(numero);
                correoVisible.setText(email.isEmpty() ? "Correo no disponible" : email);
                mensaje.setText("Cambios guardados para esta sesión.");
            }
            mensaje.setVisible(true);
        });
        for (TextField campo : java.util.List.of(telefono, correo)) {
            campo.textProperty().addListener((obs, anterior, actual) -> mensaje.setVisible(false));
        }

        VBox panelDatos = new VBox(20,
                new VBox(12, tituloSeccion("Identificación"),
                        new ResponsiveRow(14, 185, campo("Nombre completo", new Label(instructor.nombre())),
                                campo("DNI", dni))),
                new VBox(12, tituloSeccion("Contacto"),
                        new ResponsiveRow(14, 185, campo("Teléfono", telefono), campo("Correo electrónico", correo))),
                new VBox(12, tituloSeccion("Información profesional"),
                        new ResponsiveRow(14, 145,
                                campo("Disciplinas", new Label(instructor.disciplinas().isEmpty()
                                        ? "Sin disciplinas asignadas" : String.join(", ", instructor.disciplinas()))),
                                campo("Tarifa por hora", new Label(UIComponents.formatMoney(instructor.tarifaHora()))),
                                campo("Estado", UIComponents.statusBadge(estado)))),
                new VBox(8, nota, guardar, mensaje));
        panelDatos.setPadding(new Insets(20));
        Tab datos = new Tab("Datos", panelDatos);
        datos.setGraphic(Iconos.of("assignment", 16));

        Tab horarios = pestana("Horarios y clases", "clock",
                () -> ActividadInstructorView.horarios(instructor, DatosDemo.getInstancia()));
        Tab asistencias = pestana("Asistencias", "fact_check",
                () -> ActividadInstructorView.asistencias(instructor, DatosDemo.getInstancia()));
        Tab pagos = pestana("Pagos", "payments", () ->
                new DetalleMensualInstructorView(instructor, onIrAFinanzas));

        TabPane secciones = new TabPane(datos, horarios, asistencias, pagos);
        secciones.getStyleClass().add("instructor-profile-tabs");
        secciones.setMinHeight(USE_PREF_SIZE);
        secciones.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        editar.setOnAction(e -> {
            secciones.getSelectionModel().select(datos);
            telefono.requestFocus();
        });
        secciones.getSelectionModel().select(asistencias);
        getChildren().addAll(cabecera, new ResponsiveRow(24, 410, perfil, secciones).primerAncho(265));
    }

    private static Label tituloSeccion(String texto) {
        Label titulo = new Label(texto);
        titulo.getStyleClass().add("card-title");
        return titulo;
    }

    private static VBox campo(String texto, Node valor) {
        Label etiqueta = new Label(texto);
        etiqueta.setLabelFor(valor);
        if (valor instanceof Label label) label.setWrapText(true);
        return new VBox(6, etiqueta, valor);
    }

    private static Label itemContacto(String icono, String valor, String campo) {
        Label item = new Label(valor == null || valor.isBlank() ? campo + " no disponible" : valor,
                Iconos.of(icono, 15, "#64748b"));
        item.setWrapText(true);
        return item;
    }

    private static Tab pestana(String nombre, String icono, Supplier<Node> contenido) {
        Tab tab = new Tab(nombre);
        tab.setGraphic(Iconos.of(icono, 16));
        tab.setOnSelectionChanged(e -> {
            if (tab.isSelected() && tab.getContent() == null) {
                Node vista = contenido.get();
                ResponsiveTables.adaptar(vista);
                VBox panel = new VBox(vista);
                panel.setPadding(new Insets(16));
                tab.setContent(panel);
            }
        });
        return tab;
    }
}
