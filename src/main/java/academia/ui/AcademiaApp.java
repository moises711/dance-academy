package academia.ui;

import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.Instructor;
import academia.ui.model.Models.Matricula;
import academia.ui.model.Models.Pago;
import academia.ui.service.DatosDemo;
import academia.ui.view.GestionUsuariosView;
import academia.ui.view.InicioSesionDialog;
import academia.ui.view.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.InputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public final class AcademiaApp extends Application {

    private static final List<String> STYLE_FILES = List.of("ritmo.css", "ui.css");
    private Timeline styleWatcher;
    private Stage primaryStage;
    /** Quien inicio sesion; la pantalla de usuarios la necesita. */
    private academia.service.AccesoService.Sesion sesion;
    private BorderPane root;
    private BorderPane workspace;
    private ScrollPane centerScrollPane;
    private Node sidebar;
    private boolean menuAbierto;

    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private String moduloActivo = "Dashboard";
    private String codigoFichaActiva;

    // Vistas principales cacheadas
    private academia.ui.view.DashboardView dashboardView;
    private MatriculasListView matriculasView;
    private AlumnosListView alumnosView;
    private CalendarioView calendarioView;
    private AsistenciasView asistenciasView;
    private PagosListView pagosView;
    private InstructoresListView instructoresView;
    private SorteosView sorteosView;
    private FinanzasView finanzasView;
    private ReportesView reportesView;




    public static boolean activeEnrollment(ObservableList<String> r, LocalDate today) {
        if (r == null || r.size() < 6) return false;
        try {
            var start = LocalDate.parse(r.get(3));
            var end = LocalDate.parse(r.get(4));
            return !today.isBefore(start) && !today.isAfter(end);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        // Nadie ve nada antes de decir quien es. La puerta de verdad esta en la
        // capa de datos; esta ventana solo averigua quien entra y se lo pasa.
        DatosDemo datos = DatosDemo.getInstance();
        academia.service.AccesoService.Sesion sesion = InicioSesionDialog.pedir();
        if (sesion == null) {
            javafx.application.Platform.exit();
            return;
        }
        datos.sesion(sesion);
        this.sesion = sesion;
        Thread.currentThread().setUncaughtExceptionHandler((hilo, error) -> {
            error.printStackTrace();
            Alert aviso = new Alert(Alert.AlertType.ERROR, error.getMessage());
            aviso.setHeaderText("No se pudo completar la operación");
            aviso.initOwner(primaryStage);
            aviso.showAndWait();
        });

        loadFonts();

        root = new BorderPane();
        root.getStyleClass().add("app-root");

        workspace = new BorderPane();
        workspace.getStyleClass().add("workspace");

        centerScrollPane = new ScrollPane();
        centerScrollPane.setFitToWidth(true);
        centerScrollPane.setFitToHeight(true);
        centerScrollPane.getStyleClass().add("main-scroll");
        workspace.setCenter(centerScrollPane);

        // Barra superior
        workspace.setTop(crearTopbar());

        // Menú lateral fijo de 260px
        sidebar = crearSidebar();
        root.setLeft(sidebar);
        root.setCenter(workspace);

        // Inicializar vistas principales

        // Mostrar pantalla inicial
        navegarA("Dashboard");

        Scene scene = new Scene(root, 1440, 900);
        scene.getAccelerators().put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F5), this::actualizarDatos);
        cargarHojasDeEstilo(scene);

        stage.setTitle("New Dance · Dance Studio ERP");
        var icono = getClass().getResource("/academia/icons/new-dance.png");
        stage.getIcons().add(new Image(icono.toExternalForm()));
        stage.setMinWidth(680);
        stage.setMinHeight(520);
        scene.widthProperty().addListener((obs, antes, ancho) -> {
            ajustarMenu(ancho.doubleValue());
            ajustarPadding(ancho.doubleValue());
        });
        scene.widthProperty().addListener((obs, anterior, actual) -> {
            if (actual.doubleValue() < 1180 && !menuAbierto) root.setLeft(null);
            else if (actual.doubleValue() >= 1180) root.setLeft(sidebar);
        });
        stage.setScene(scene);
        stage.show();
        ajustarMenu(scene.getWidth());
    }

    private void ajustarMenu(double ancho) {
        root.setLeft(ancho >= 1180 || menuAbierto ? sidebar : null);
    }

    /** Ajusta el padding del contenido y el topbar según el ancho disponible. */
    private void ajustarPadding(double ancho) {
        // Reducir padding del topbar en ventanas estrechas
        double topPad = ancho < 800 ? 12 : 32;
        workspace.getTop().setStyle(
                "-fx-padding: 0 " + (int) topPad + "px;"
        );
        // Reducir padding del contenido central
        Node contenido = centerScrollPane.getContent();
        if (contenido instanceof Region region) {
            double pad = ancho < 700 ? 12 : (ancho < 900 ? 20 : 32);
            region.setPadding(new Insets(pad));
        }
    }

    private void cargarHojasDeEstilo(Scene scene) {
        String sourceDirectory = System.getProperty("ritmo.ui.styles");
        if (sourceDirectory != null) {
            Path directory = Path.of(sourceDirectory);
            var lastContent = new HashMap<String, String>();
            reloadPreviewStyles(scene, directory, lastContent);
            styleWatcher = new Timeline(new KeyFrame(Duration.seconds(1),
                    event -> reloadPreviewStyles(scene, directory, lastContent)));
            styleWatcher.setCycleCount(Timeline.INDEFINITE);
            styleWatcher.play();
            return;
        }
        for (String sheet : STYLE_FILES) {
            var url = getClass().getResource("/academia/" + sheet);
            if (url != null) {
                scene.getStylesheets().add(url.toExternalForm());
            }
        }
    }

    private void reloadPreviewStyles(Scene scene, Path directory, Map<String, String> lastContent) {
        var content = new HashMap<String, String>();
        var urls = new ArrayList<String>();
        for (String sheet : STYLE_FILES) {
            Path path = directory.resolve(sheet);
            try {
                content.put(sheet, Files.readString(path));
                urls.add(path.toUri().toASCIIString());
            } catch (IOException ignored) {
                // The editor can briefly replace a file while saving.
                return;
            }
        }
        if (content.equals(lastContent)) return;
        scene.getStylesheets().clear();
        scene.getStylesheets().addAll(urls);
        lastContent.putAll(content);
    }

    @Override
    public void stop() {
        if (styleWatcher != null) styleWatcher.stop();
    }

    private void loadFonts() {
        String[] fontFiles = {
                "/academia/fonts/PlusJakartaSans-Regular.ttf",
                "/academia/fonts/PlusJakartaSans-SemiBold.ttf",
                "/academia/fonts/PlusJakartaSans-Bold.ttf"
        };
        for (String file : fontFiles) {
            try (InputStream is = getClass().getResourceAsStream(file)) {
                if (is != null) {
                    Font.loadFont(is, 13);
                }
            } catch (Exception ignored) {}
        }
    }

    private Node crearSidebar() {
        VBox sidebarBox = new VBox(4);
        sidebarBox.getStyleClass().add("sidebar");
        sidebarBox.setPrefWidth(260);
        sidebarBox.setMinWidth(260);
        sidebarBox.setMaxWidth(260);

        // Logo institucional
        HBox logoBox = new HBox(UIComponents.logoNewDance(192));
        logoBox.setAlignment(Pos.CENTER);
        logoBox.getStyleClass().add("sidebar-logo");
        sidebarBox.getChildren().add(logoBox);

        // Los 10 ítems de menú exactos en el orden requerido
        String[] menuItems = {
                "Dashboard",
                "Matrículas",
                "Alumnos",
                "Instructores",
                "Asistencias",
                "Pagos",
                "Calendario y horario",
                "Sorteos",
                "Finanzas",
                "Reportes"
        };

        VBox navList = new VBox(2);
        navList.setPadding(new Insets(12, 0, 12, 0));

        for (String name : menuItems) {
            Button btn = new Button(name, Iconos.of(name, 19));
            btn.getStyleClass().add("nav-button");
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setAlignment(Pos.CENTER_LEFT);
            btn.setGraphicTextGap(12);
            btn.setOnAction(e -> navegarA(name));

            navButtons.put(name, btn);
            navList.getChildren().add(btn);
        }

        // Separador y Configuración como se muestra en el diseño
        Separator sepNav = new Separator();
        sepNav.setStyle("-fx-opacity: 0.2; -fx-padding: 8px 8px;");
        navList.getChildren().add(sepNav);

        Button btnConfig = new Button("Configuración", Iconos.of("settings", 19));
        btnConfig.getStyleClass().add("nav-button");
        btnConfig.setMaxWidth(Double.MAX_VALUE);
        btnConfig.setAlignment(Pos.CENTER_LEFT);
        btnConfig.setGraphicTextGap(12);
        btnConfig.setOnAction(e -> navegarA("Configuración"));
        navButtons.put("Configuración", btnConfig);
        navList.getChildren().add(btnConfig);

        sidebarBox.getChildren().add(navList);

        ScrollPane scrollSidebar = new ScrollPane(sidebarBox);
        scrollSidebar.setFitToWidth(true);
        scrollSidebar.setFitToHeight(true);
        scrollSidebar.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollSidebar.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollSidebar.getStyleClass().add("sidebar-scroll");
        scrollSidebar.setPrefWidth(260);

        return scrollSidebar;
    }

    private Node crearTopbar() {
        HBox topbar = new HBox(20);
        topbar.getStyleClass().add("topbar");
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.setPrefHeight(64);
        topbar.setMinHeight(64);
        topbar.setMaxHeight(64);
        topbar.setPadding(new Insets(0, 32, 0, 32));
        Button menu = new Button("Menú", Iconos.of("menu", 18));
        menu.setManaged(false);
        menu.setVisible(false);
        menu.setOnAction(e -> {
            menuAbierto = root.getLeft() == null;
            root.setLeft(menuAbierto ? sidebar : null);
        });

        // Buscador superior
        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.getStyleClass().add("global-search-box");
        searchBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 0 12px;");

        TextField txtSearch = new TextField();
        txtSearch.setPromptText("Buscar...");
        txtSearch.setPrefWidth(280);
        txtSearch.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-padding: 8px 0; -fx-font-size: 13px;");

        searchBox.getChildren().addAll(Iconos.of("search", 18, "-color-slate-400"), txtSearch);
        searchBox.setMinWidth(80);
        HBox.setHgrow(searchBox, Priority.ALWAYS);
        txtSearch.setMinWidth(30);
        HBox.setHgrow(txtSearch, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Fecha actual
        HBox dateBox = new HBox(6);
        dateBox.setAlignment(Pos.CENTER_LEFT);
        Label lblDate = new Label(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es-PE"))));
        lblDate.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
        dateBox.getChildren().addAll(Iconos.of("calendar_today", 16, "-color-slate-500"), lblDate);

        // Campana de notificaciones con punto rojo
        Button btnNotif = new Button();
        btnNotif.getStyleClass().add("notification-button");
        btnNotif.setStyle("-fx-background-color: transparent; -fx-padding: 8px; -fx-cursor: hand;");

        Region dot = new Region();
        dot.setMaxSize(8, 8);
        dot.setStyle("-fx-background-color: #ef4444; -fx-pref-width: 8px; -fx-pref-height: 8px; -fx-background-radius: 9999px; -fx-border-color: white; -fx-border-width: 1px;");
        StackPane notifStack = new StackPane(Iconos.of("bell", 20, "-color-slate-600"), dot);
        StackPane.setAlignment(dot, Pos.TOP_RIGHT);
        btnNotif.setGraphic(notifStack);

        Separator sepTop = new Separator(javafx.geometry.Orientation.VERTICAL);
        sepTop.setStyle("-fx-padding: 8px 0;");

        // Avatar de usuario: "AD" + Administración
        HBox userBox = new HBox(10);
        userBox.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = new StackPane(new Label("AD"));
        avatar.setStyle("-fx-background-color: #2563eb; -fx-background-radius: 9999px; -fx-pref-width: 36px; -fx-pref-height: 36px;");
        ((Label) avatar.getChildren().get(0)).setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: white;");

        Label lblUser = new Label("Administración");
        lblUser.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #334155;");

        userBox.getChildren().addAll(avatar, lblUser);

        topbar.getChildren().addAll(menu, searchBox, spacer, dateBox, btnNotif, sepTop, userBox);
        topbar.widthProperty().addListener((obs, antes, ancho) -> {
            menu.setVisible(primaryStage.getScene() != null && primaryStage.getScene().getWidth() < 1180);
            menu.setManaged(menu.isVisible());
            boolean amplio = ancho.doubleValue() >= 880;
            dateBox.setVisible(amplio);
            dateBox.setManaged(amplio);
            lblUser.setVisible(amplio);
            lblUser.setManaged(amplio);
        });
        return topbar;
    }

    private void inicializarVistas() {
        dashboardView = new academia.ui.view.DashboardView();

        matriculasView = new MatriculasListView(
                primaryStage,
                this::abrirCongelarMatricula,
                m -> {
                    academia.ui.model.Models.Alumno a = DatosDemo.getInstance().buscarPorCodigo(m.codigo());
                    if (a != null) {
                        abrirFichaAlumno(a);
                    } else {
                        navegarA("Alumnos");
                    }
                },
                this::abrirNuevoInstructor
        );

        alumnosView = new AlumnosListView(this::abrirFichaAlumno);

        calendarioView = new CalendarioView(
                this::abrirNuevaClase,
                this::abrirDetalleClase
        );

        asistenciasView = new AsistenciasView();

        pagosView = new PagosListView(
                this::abrirRegistrarPago,
                this::abrirBoleta
        );

        instructoresView = new InstructoresListView(
                this::abrirNuevoInstructor,
                this::abrirFichaInstructor
        );

        sorteosView = new SorteosView();
        finanzasView = new FinanzasView();
        reportesView = new ReportesView();
    }

    public void navegarA(String modulo) {
        this.moduloActivo = modulo;
        if (dashboardView == null) inicializarVistas();
        if (primaryStage.getScene() != null && primaryStage.getScene().getWidth() < 1180) {
            menuAbierto = false;
            root.setLeft(null);
        }

        // Actualizar estado visual de los botones del menú lateral
        navButtons.forEach((name, btn) -> {
            if (name.equalsIgnoreCase(modulo)) {
                btn.getStyleClass().add("selected");
                btn.setStyle(
                        "-fx-background-color: rgba(14, 165, 233, 0.15); " +
                        "-fx-text-fill: #38bdf8; " +
                        "-fx-font-weight: 700; " +
                        "-fx-border-color: transparent transparent transparent #38bdf8; " +
                        "-fx-border-width: 0 0 0 4px; " +
                        "-fx-border-radius: 0;"
                );
            } else {
                btn.getStyleClass().remove("selected");
                btn.setStyle(
                        "-fx-background-color: transparent; " +
                        "-fx-text-fill: #94a3b8; " +
                        "-fx-font-weight: 500; " +
                        "-fx-border-color: transparent; " +
                        "-fx-border-width: 0;"
                );
            }
        });

        // Cambiar vista en el área de trabajo
        Node vista = switch (modulo.toLowerCase()) {
            case "dashboard" -> dashboardView;
            case "matrículas", "matriculas" -> matriculasView;
            case "alumnos" -> alumnosView;
            case "calendario", "calendario y horario", "calendario y horarios" -> calendarioView;
            case "asistencias" -> {
                asistenciasView.actualizarDatos();
                yield asistenciasView;
            }
            case "pagos" -> pagosView;
            case "instructores" -> instructoresView;
            case "sorteos" -> sorteosView;
            case "finanzas" -> finanzasView;
            case "reportes" -> reportesView;
            case "configuración", "configuracion" -> crearVistaConfiguracion();
            default -> dashboardView;
        };

        mostrarEnWorkspace(vista);
    }

    private Node crearVistaConfiguracion() {
        VBox box = new VBox(20);
        box.setPadding(new Insets(32));
        box.getStyleClass().add("content-area");

        Label tit = new Label("Configuración");
        tit.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label sub = new Label("Configuración de demostración. Los cambios se guardan durante esta sesión.");
        sub.setWrapText(true);
        sub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(28));
        card.setMaxWidth(700);

        GridPane g = new GridPane();
        g.setHgap(20);
        g.setVgap(14);

        g.add(new Label("Nombre de la academia:"), 0, 0);
        academia.ui.model.Models.Academia ficha = DatosDemo.getInstance().academia();
        TextField tfNom = new TextField(ficha.nombre());
        g.add(tfNom, 1, 0);

        g.add(new Label("RUC institucional:"), 0, 1);
        TextField tfRuc = new TextField(ficha.ruc());
        tfRuc.setPromptText("Opcional / Sin asignar");
        g.add(tfRuc, 1, 1);

        g.add(new Label("Dirección principal:"), 0, 2);
        TextField tfDir = new TextField(ficha.direccion());
        g.add(tfDir, 1, 2);

        g.add(new Label("Moneda del sistema:"), 0, 3);
        TextField tfMon = new TextField(ficha.moneda());
        g.add(tfMon, 1, 3);

        // Sin tasa de I.G.V.: la academia entrega notas de venta, que son un
        // documento interno sin validez tributaria y no desagregan impuesto.

        Label estado = new Label();
        estado.setWrapText(true);
        estado.setVisible(false);
        estado.managedProperty().bind(estado.visibleProperty());

        Button guardar = new Button("Guardar cambios");
        guardar.getStyleClass().add("btn-primary");
        List<TextField> campos = List.of(tfNom, tfRuc, tfDir, tfMon);
        for (TextField campo : campos) {
            GridPane.setHgrow(campo, Priority.ALWAYS);
            campo.textProperty().addListener((obs, anterior, nuevo) -> estado.setVisible(false));
        }
        guardar.setOnAction(evento -> {
            List<String> valores = campos.stream().map(campo -> campo.getText().strip()).toList();
            String nombre = valores.get(0);
            String ruc = valores.get(1);
            String direccion = valores.get(2);
            String moneda = valores.get(3);

            if (nombre.isEmpty() || direccion.isEmpty() || moneda.isEmpty()) {
                estado.setText("Completa los campos principales (nombre, dirección y moneda).");
            } else {
                try {
                    // Se guarda en la base, no en memoria: antes los cambios se
                    // perdian al cerrar y la nota de venta seguia con lo viejo.
                    DatosDemo.getInstance().guardarAcademia(new academia.ui.model.Models.Academia(
                            nombre, ruc, direccion, ficha.telefono(), ficha.email(), moneda));
                    estado.setText("Cambios guardados.");
                } catch (RuntimeException fallo) {
                    estado.setText(fallo.getMessage());
                    tfRuc.requestFocus();
                }
            }
            estado.setVisible(true);
        });

        card.getChildren().addAll(g, guardar, estado);
        box.getChildren().addAll(new VBox(2, tit, sub), card, new GestionUsuariosView(sesion));
        return box;
    }

    private void mostrarEnWorkspace(Node view) {
        codigoFichaActiva = null;
        if (view instanceof Region region) region.setMinWidth(0);
        ResponsiveTables.adaptar(view);
        centerScrollPane.setContent(view);
        centerScrollPane.setVvalue(0.0);
    }

    // --- Navegaciones a subpantallas completas (con botón volver) ---

    private void abrirCongelarMatricula(Matricula matricula) {
        CongelarMatriculaView view = new CongelarMatriculaView(
                matricula,
                () -> navegarA("Matrículas")
        );
        mostrarEnWorkspace(view);
    }

    private void abrirFichaAlumno(academia.ui.model.Models.Alumno alumno) {
        FichaAlumnoView view = new FichaAlumnoView(
                alumno,
                () -> navegarA("Alumnos")
        );
        mostrarEnWorkspace(view);
        codigoFichaActiva = alumno.codigo();
    }

    private void actualizarDatos() {
        String codigo = codigoFichaActiva;
        DatosDemo datos = DatosDemo.getInstance();
        datos.recargarDatos();
        inicializarVistas();
        if (codigo != null) {
            var alumno = datos.buscarPorCodigo(codigo);
            if (alumno != null) abrirFichaAlumno(alumno);
            else navegarA("Alumnos");
        } else navegarA(moduloActivo);
    }

    private void abrirNuevaClase() {
        NuevaClaseView view = new NuevaClaseView(
                () -> navegarA("Calendario y horario"),
                () -> {
                    calendarioView.mostrarHorariosTrasGuardar();
                    navegarA("Calendario y horario");
                }
        );
        mostrarEnWorkspace(view);
    }

    private void abrirDetalleClase(ClaseProgramada clase) {
        DetalleClaseView view = new DetalleClaseView(
                clase,
                () -> navegarA("Calendario y horario"),
                this::abrirNuevaClase
        );
        mostrarEnWorkspace(view);
    }

    private void abrirRegistrarPago() {
        RegistrarPagoView view = new RegistrarPagoView(
                () -> navegarA("Pagos"),
                pagoGenerado -> abrirBoleta(pagoGenerado)
        );
        mostrarEnWorkspace(view);
    }

    private void abrirBoleta(Pago pago) {
        BoletaView view = new BoletaView(
                pago,
                () -> navegarA("Pagos")
        );
        mostrarEnWorkspace(view);
    }

    private void abrirNuevoInstructor() {
        NuevoInstructorView view = new NuevoInstructorView(
                () -> navegarA("Instructores"),
                () -> navegarA("Instructores")
        );
        mostrarEnWorkspace(view);
    }

    private void abrirFichaInstructor(Instructor instructor) {
        var contacto = instructoresView.contactoDe(instructor);
        var datosFicha = new FichaInstructorView.Contacto(DatosDemo.getInstance().dniInstructor(instructor),
                contacto.telefono(), contacto.correo());
        mostrarEnWorkspace(new FichaInstructorView(
                instructor,
                instructoresView.estadoVisible(instructor),
                datosFicha,
                actualizado -> instructoresView.guardarContactoDemo(instructor, actualizado),
                () -> navegarA("Instructores"),
                this::navegarA
        ));
    }
}
