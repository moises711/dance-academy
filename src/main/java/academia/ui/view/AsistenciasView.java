package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.AsistenciaAlumno;
import academia.ui.model.Models.AsistenciaInstructor;
import academia.ui.service.AsistenciaService;
import academia.ui.service.DatosDemo;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class AsistenciasView extends VBox {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern HORARIO_CLASE = Pattern.compile(
            "\\((\\d{2}:\\d{2})\\s*[-–]\\s*(\\d{2}:\\d{2})\\)\\s*$");

    private final AsistenciaService asistenciaService;
    private final BiPredicate<AsistenciaInstructor, LocalDate> consultarSalida;
    private final BiConsumer<AsistenciaInstructor, LocalDate> registrarSalida;
    private final Clock reloj;
    private final Set<AsistenciaInstructor> salidasMarcadas = new HashSet<>();
    private final Set<AsistenciaInstructor> salidasConError = new HashSet<>();
    private final Supplier<List<String>> clasesDisponibles;
    private boolean actualizandoClases;
    private boolean modoAlumnos = true;

    // ── Controles compartidos ───────────────────────────────────────────
    private Button btnTabAlumnos;
    private Button btnTabInstructores;

    // ── Controles modo Alumnos ──────────────────────────────────────────
    private DatePicker dpFechaAlumno;
    private ComboBox<String> cbClase;
    private TextField txtBuscarAlumno;      // buscar por nombre
    private TextField txtCodigoAlumno;      // marcar por código
    private VBox panelFiltrosAlumno;
    private Label lblTituloClase;
    private Label lblPresentes;
    private Label lblPendientes;

    // ── Controles modo Instructores ─────────────────────────────────────
    private DatePicker dpFechaInstructor;
    private ComboBox<String> cbTurno;
    private TextField txtBuscarInstructor;
    private VBox panelFiltrosInstructor;

    // ── Datos ───────────────────────────────────────────────────────────
    private ObservableList<AsistenciaAlumno> listaAlumnos;
    private FilteredList<AsistenciaAlumno> filtradosAlumnos;
    private TableView<AsistenciaAlumno> tablaAlumnos;

    private ObservableList<AsistenciaInstructor> listaInstructores;
    private FilteredList<AsistenciaInstructor> filtradosInstructores;
    private TableView<AsistenciaInstructor> tablaInstructores;

    // ── Contenedor central ─────────────────────────────────────────────
    private StackPane contenedorFiltros;
    private VBox contenedorTabla;

    public AsistenciasView() {
        this(DatosDemo.getInstancia(), AsistenciasView::opcionesDeClase,
                (asistencia, fecha) -> DatosDemo.getInstancia()
                        .salidaInstructorMarcada(asistencia.instructor(), asistencia.clase(), fecha),
                DatosDemo.getInstancia()::marcarSalidaInstructor, Clock.systemDefaultZone());
    }

    private static List<String> opcionesDeClase() {
        DatosDemo datos = DatosDemo.getInstancia();
        var clases = datos.getClases();
        var programadas = clases.stream()
                .map(c -> c.horaInicio() + " – " + c.disciplina() + " (" + c.instructor() + ")");
        var disciplinas = Stream.concat(datos.getDisciplinasCatalogo().stream(),
                datos.getMatriculas().stream().flatMap(m -> m.disciplinas().stream()));
        var sinHorario = disciplinas.filter(d -> clases.stream().noneMatch(c -> c.disciplina().equalsIgnoreCase(d)));
        return Stream.concat(programadas, sinHorario).distinct().toList();
    }

    public AsistenciasView(AsistenciaService asistenciaService, Supplier<List<String>> clasesDisponibles) {
        this(asistenciaService, clasesDisponibles, (asistencia, fecha) -> false,
                (asistencia, fecha) -> {}, Clock.systemDefaultZone());
    }

    AsistenciasView(AsistenciaService asistenciaService, Supplier<List<String>> clasesDisponibles,
                    BiPredicate<AsistenciaInstructor, LocalDate> consultarSalida,
                    BiConsumer<AsistenciaInstructor, LocalDate> registrarSalida, Clock reloj) {
        this.asistenciaService = asistenciaService;
        this.clasesDisponibles = clasesDisponibles;
        this.consultarSalida = consultarSalida;
        this.registrarSalida = registrarSalida;
        this.reloj = reloj;
        setSpacing(20);
        setPadding(new Insets(24));
        setMinWidth(0);
        getStyleClass().add("content-area");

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
                setSpacing(20);
            }
        });
        construirVista();
        Timeline controlSalidas = new Timeline(new KeyFrame(Duration.seconds(1), e -> actualizarSalidas()));
        controlSalidas.setCycleCount(Timeline.INDEFINITE);
        sceneProperty().addListener((observable, anterior, actual) -> {
            if (actual == null) controlSalidas.stop();
            else controlSalidas.play();
        });
    }

    // ══════════════════════════════════════════════════════════════════════
    //  CONSTRUCCIÓN PRINCIPAL
    // ══════════════════════════════════════════════════════════════════════
    private void construirVista() {

        // ── 1. Cabecera con título + segmented switcher ───────────────────
        HBox cabecera = new HBox(16);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        VBox tituloBox = new VBox(2);
        Label lblTitulo = new Label("Asistencias");
        lblTitulo.getStyleClass().add("page-title");
        Label lblSubtitulo = new Label("Control diario de presencia en clase");
        lblSubtitulo.getStyleClass().add("page-subtitle");
        tituloBox.getChildren().addAll(lblTitulo, lblSubtitulo);

        Region spacerCab = new Region();
        HBox.setHgrow(spacerCab, Priority.ALWAYS);

        // Segmented pill switcher
        HBox switcher = new HBox(3);
        switcher.setStyle("-fx-background-color: #e2e8f0; -fx-padding: 4px; -fx-background-radius: 12px;");

        btnTabAlumnos = new Button("Alumnos", Iconos.of("person", 15, "#1d4ed8"));
        btnTabInstructores = new Button("Instructores", Iconos.of("instructores", 15, "#64748b"));
        actualizarEstilosSwitcher();

        btnTabAlumnos.setOnAction(e -> { modoAlumnos = true;  cambiarModo(); });
        btnTabInstructores.setOnAction(e -> { modoAlumnos = false; cambiarModo(); });
        switcher.getChildren().addAll(btnTabAlumnos, btnTabInstructores);
        cabecera.getChildren().addAll(tituloBox, spacerCab, switcher);

        // ── 2. Paneles de filtro (uno por modo, intercambiables) ──────────
        panelFiltrosAlumno     = construirFiltrosAlumno();
        panelFiltrosInstructor = construirFiltrosInstructor();

        contenedorFiltros = new StackPane(panelFiltrosAlumno, panelFiltrosInstructor);
        panelFiltrosInstructor.setVisible(false);
        panelFiltrosInstructor.setManaged(false);

        // ── 3. Tablas (una por modo, intercambiables) ─────────────────────
        inicializarDatosAlumnos();
        inicializarDatosInstructores();

        VBox cardAlumnos      = construirCardAlumnos();
        VBox cardInstructores = construirCardInstructores();
        cardInstructores.setVisible(false);
        cardInstructores.setManaged(false);

        contenedorTabla = new VBox(cardAlumnos, cardInstructores);
        VBox.setVgrow(contenedorTabla, Priority.ALWAYS);

        getChildren().addAll(cabecera, contenedorFiltros, contenedorTabla);
    }

    // ══════════════════════════════════════════════════════════════════════
    //  PANEL DE FILTROS — ALUMNOS
    // ══════════════════════════════════════════════════════════════════════
    private VBox construirFiltrosAlumno() {
        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16, 20, 16, 20));

        // ── Fila 1: Fecha  +  Clase programada ───────────────────────────
        FlowPane fila1 = new FlowPane(16, 12);
        fila1.setAlignment(Pos.CENTER_LEFT);

        // Fecha
        VBox boxFecha = new VBox(5);
        Label lFecha = miniLabel("Fecha");
        dpFechaAlumno = new DatePicker(LocalDate.now());
        dpFechaAlumno.setPrefWidth(160);
        boxFecha.getChildren().addAll(lFecha, dpFechaAlumno);

        // Clase programada
        VBox boxClase = new VBox(5);
        Label lClase = miniLabel("Disciplina o clase programada");
        cbClase = new ComboBox<>();
        actualizarClases();
        cbClase.setPrefWidth(320);
        cbClase.valueProperty().addListener((obs, ov, nv) -> recargarAlumnos());
        dpFechaAlumno.valueProperty().addListener((obs, ov, nv) -> recargarAlumnos());
        boxClase.getChildren().addAll(lClase, cbClase);

        fila1.getChildren().addAll(boxFecha, boxClase);

        // ── Fila 2: Buscar por nombre ──────────────────────────────────
        FlowPane fila2 = new FlowPane(16, 12);
        fila2.setAlignment(Pos.CENTER_LEFT);

        // ─ Búsqueda por nombre ─
        VBox boxNombre = new VBox(5);
        Label lNombre = miniLabelUpper("BUSCAR ALUMNO");

        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 9999px; -fx-background-radius: 9999px; -fx-padding: 7px 14px;");
        searchBox.setPrefWidth(280);

        txtBuscarAlumno = new TextField();
        txtBuscarAlumno.setPromptText("Nombre o apellido...");
        txtBuscarAlumno.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                "-fx-font-size: 12px; -fx-text-fill: #334155;");
        HBox.setHgrow(txtBuscarAlumno, Priority.ALWAYS);
        txtBuscarAlumno.textProperty().addListener((obs, ov, nv) -> filtrarAlumnos());
        searchBox.getChildren().addAll(Iconos.of("search", 14, "#94a3b8"), txtBuscarAlumno);
        boxNombre.getChildren().addAll(lNombre, searchBox);

        Region spF2 = new Region();
        HBox.setHgrow(spF2, Priority.ALWAYS);

        // ─ Marcar por código ─
        HBox boxCodigo = new HBox(10);
        boxCodigo.setAlignment(Pos.CENTER_LEFT);
        boxCodigo.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #bfdbfe; " +
                "-fx-border-radius: 12px; -fx-background-radius: 12px; -fx-padding: 10px 14px;");

        VBox subCode = new VBox(4);
        Label lCod = new Label("CÓDIGO (4 DÍGITOS)");
        lCod.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #1d4ed8;");

        txtCodigoAlumno = new TextField();
        txtCodigoAlumno.setPromptText("Ej. 4102");
        txtCodigoAlumno.setPrefWidth(90);
        txtCodigoAlumno.setStyle("-fx-background-color: white; -fx-border-color: #93c5fd; " +
                "-fx-border-radius: 6px; -fx-background-radius: 6px; " +
                "-fx-font-size: 13px; -fx-font-weight: 700; -fx-alignment: center; -fx-padding: 5px 8px;");
        txtCodigoAlumno.textProperty().addListener((obs, ov, nv) -> {
            if (nv.length() > 4) txtCodigoAlumno.setText(ov);
        });
        // Enter en el campo de código también marca
        txtCodigoAlumno.setOnAction(e -> marcarPorCodigoAlumno());
        subCode.getChildren().addAll(lCod, txtCodigoAlumno);

        Button btnMarcar = new Button("Marcar");
        btnMarcar.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-font-size: 12px; -fx-font-weight: 700; -fx-background-radius: 9px; " +
                "-fx-padding: 7px 16px; -fx-cursor: hand;");
        btnMarcar.setOnAction(e -> marcarPorCodigoAlumno());
        boxCodigo.getChildren().addAll(subCode, btnMarcar);

        fila2.getChildren().addAll(boxNombre, spF2, boxCodigo);

        card.getChildren().addAll(fila1, new Separator(), fila2);
        return card;
    }

    // ══════════════════════════════════════════════════════════════════════
    //  PANEL DE FILTROS — INSTRUCTORES
    // ══════════════════════════════════════════════════════════════════════
    private VBox construirFiltrosInstructor() {
        VBox card = new VBox(14);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(16, 20, 16, 20));

        // ── Fila 1: Fecha  +  Turno ───────────────────────────────────────
        FlowPane fila1 = new FlowPane(16, 12);
        fila1.setAlignment(Pos.CENTER_LEFT);

        VBox boxFecha = new VBox(5);
        Label lFecha = miniLabel("Fecha");
        dpFechaInstructor = new DatePicker(LocalDate.now(reloj));
        dpFechaInstructor.setPrefWidth(160);
        dpFechaInstructor.valueProperty().addListener((obs, anterior, nueva) -> recargarInstructores());
        boxFecha.getChildren().addAll(lFecha, dpFechaInstructor);

        VBox boxTurno = new VBox(5);
        Label lTurno = miniLabel("Turno");
        cbTurno = new ComboBox<>();
        cbTurno.getItems().addAll(
                "Todos los turnos (Mañana y Tarde)",
                "Solo Mañana (antes de las 12:00)",
                "Solo Tarde (desde las 12:00)");
        cbTurno.setValue("Todos los turnos (Mañana y Tarde)");
        cbTurno.setPrefWidth(280);
        cbTurno.valueProperty().addListener((obs, anterior, nuevo) -> {
            if (filtradosInstructores != null) filtrarInstructores();
        });
        boxTurno.getChildren().addAll(lTurno, cbTurno);

        fila1.getChildren().addAll(boxFecha, boxTurno);

        // ── Fila 2: Buscar por nombre ──────────────────────────────────
        FlowPane fila2 = new FlowPane(16, 12);
        fila2.setAlignment(Pos.CENTER_LEFT);

        // Búsqueda por nombre de instructor
        VBox boxNombre = new VBox(5);
        Label lNombre = miniLabelUpper("BUSCAR INSTRUCTOR");

        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 9999px; -fx-background-radius: 9999px; -fx-padding: 7px 14px;");
        searchBox.setPrefWidth(280);

        txtBuscarInstructor = new TextField();
        txtBuscarInstructor.setPromptText("Nombre del instructor...");
        txtBuscarInstructor.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; " +
                "-fx-font-size: 12px; -fx-text-fill: #334155;");
        HBox.setHgrow(txtBuscarInstructor, Priority.ALWAYS);
        txtBuscarInstructor.textProperty().addListener((obs, ov, nv) -> filtrarInstructores());
        searchBox.getChildren().addAll(Iconos.of("search", 14, "#94a3b8"), txtBuscarInstructor);
        boxNombre.getChildren().addAll(lNombre, searchBox);

        fila2.getChildren().add(boxNombre);

        card.getChildren().addAll(fila1, new Separator(), fila2);
        return card;
    }

    // ══════════════════════════════════════════════════════════════════════
    //  DATOS Y TABLAS — ALUMNOS
    // ══════════════════════════════════════════════════════════════════════
    private void inicializarDatosAlumnos() {
        listaAlumnos = FXCollections.observableArrayList();
        filtradosAlumnos = new FilteredList<>(listaAlumnos, p -> true);
    }

    private VBox construirCardAlumnos() {
        VBox card = new VBox(0);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        // Header
        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 20, 14, 20));
        header.setStyle("-fx-background-color: #f8fafc; " +
                "-fx-border-color: transparent transparent #e2e8f0 transparent;");

        Region dot = new Region();
        dot.setStyle("-fx-background-color: #ea580c; -fx-pref-width: 10px; " +
                "-fx-pref-height: 10px; -fx-background-radius: 9999px;");
        lblTituloClase = new Label("Alumnos inscritos en clase");
        lblTituloClase.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        lblPresentes = new Label("0 presentes");
        lblPresentes.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #16a34a;");
        Label lblSep = new Label("  |  ");
        lblSep.setStyle("-fx-text-fill: #cbd5e1;");
        lblPendientes = new Label("0 pendientes");
        lblPendientes.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #64748b;");

        header.getChildren().addAll(dot, lblTituloClase, sp, lblPresentes, lblSep, lblPendientes);

        // Tabla
        tablaAlumnos = new TableView<>();
        tablaAlumnos.getStyleClass().add("ritmo-table");
        tablaAlumnos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tablaAlumnos, Priority.ALWAYS);

        Label ph = new Label("No hay alumnos inscritos con matrícula activa y pagada para esta clase.");
        ph.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 24px;");
        tablaAlumnos.setPlaceholder(ph);

        // Col Código
        TableColumn<AsistenciaAlumno, String> colCod = new TableColumn<>("CÓDIGO");
        colCod.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colCod.setPrefWidth(80);
        colCod.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item);
                setStyle(empty ? "" : "-fx-font-weight: 700; -fx-text-fill: #334155;");
            }
        });

        // Col Alumno
        TableColumn<AsistenciaAlumno, String> colNom = new TableColumn<>("ALUMNO");
        colNom.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().alumnoNombre()));
        colNom.setPrefWidth(260);

        // Col Estado (badge)
        TableColumn<AsistenciaAlumno, Void> colEstado = new TableColumn<>("ESTADO");
        colEstado.setPrefWidth(180);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= filtradosAlumnos.size()) { setGraphic(null); return; }
                AsistenciaAlumno alu = filtradosAlumnos.get(getIndex());
                boolean asistio = esAsistio(alu.estado());
                if (asistio) {
                    HBox badge = new HBox(5);
                    badge.setAlignment(Pos.CENTER_LEFT);
                    badge.setStyle("-fx-background-color: #dcfce7; -fx-background-radius: 9999px; -fx-padding: 4px 10px;");
                    Label lbl = new Label(alu.estado());
                    lbl.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: 700; -fx-font-size: 11px;");
                    badge.getChildren().addAll(Iconos.of("check", 13, "#16a34a"), lbl);
                    setGraphic(badge);
                } else {
                    Label badge = new Label("Sin registrar");
                    badge.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; " +
                            "-fx-background-radius: 9999px; -fx-padding: 4px 10px; " +
                            "-fx-font-weight: 600; -fx-font-size: 11px;");
                    setGraphic(badge);
                }
            }
        });

        // Col Acción (botón)
        TableColumn<AsistenciaAlumno, Void> colAcc = new TableColumn<>("ACCIÓN");
        colAcc.setPrefWidth(150);
        colAcc.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button();
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= filtradosAlumnos.size()) { setGraphic(null); return; }
                AsistenciaAlumno alu = filtradosAlumnos.get(getIndex());
                boolean asistio = esAsistio(alu.estado());
                if (asistio) {
                    btn.setText("Registrado");
                    btn.setDisable(true);
                    btn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #94a3b8; " +
                            "-fx-font-size: 11px; -fx-font-weight: 600; " +
                            "-fx-padding: 5px 14px; -fx-background-radius: 7px;");
                } else {
                    btn.setText("Marcar asistencia");
                    btn.setDisable(false);
                    btn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; " +
                            "-fx-font-size: 11px; -fx-font-weight: 700; " +
                            "-fx-padding: 5px 14px; -fx-background-radius: 7px; -fx-cursor: hand;");
                    btn.setOnAction(e -> {
                        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                        LocalDate fecha = dpFechaAlumno.getValue() != null ? dpFechaAlumno.getValue() : LocalDate.now();
                        String clase = cbClase.getValue() != null ? cbClase.getValue() : "General";
                        asistenciaService.marcarAsistenciaAlumno(alu.codigo(), fecha, clase);
                        int idx = listaAlumnos.indexOf(alu);
                        if (idx >= 0) listaAlumnos.set(idx, new AsistenciaAlumno(
                                alu.codigo(), alu.alumnoNombre(), "Asistió (" + hora + ")", hora));
                        tablaAlumnos.refresh();
                        actualizarHeaderAlumnos(clase);
                    });
                }
                setGraphic(btn);
            }
        });

        tablaAlumnos.getColumns().addAll(colCod, colNom, colEstado, colAcc);
        tablaAlumnos.setItems(filtradosAlumnos);

        recargarAlumnos();

        card.getChildren().addAll(header, tablaAlumnos);
        return card;
    }

    // ══════════════════════════════════════════════════════════════════════
    //  DATOS Y TABLAS — INSTRUCTORES
    // ══════════════════════════════════════════════════════════════════════
    private void inicializarDatosInstructores() {
        listaInstructores = FXCollections.observableArrayList();
        filtradosInstructores = new FilteredList<>(listaInstructores, p -> true);
    }

    private VBox construirCardInstructores() {
        VBox card = new VBox(0);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);

        // Header
        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(14, 20, 14, 20));
        header.setStyle("-fx-background-color: #f8fafc; " +
                "-fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label lblT = new Label("Control de Entradas y Salidas de Instructores",
                Iconos.of("asistencias", 16, "#0284c7"));
        lblT.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-graphic-text-gap: 8px;");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label lblSub = new Label("Salida automática al terminar la clase");
        lblSub.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        header.getChildren().addAll(lblT, sp, lblSub);

        // Tabla
        tablaInstructores = new TableView<>();
        tablaInstructores.setPlaceholder(new Region());
        tablaInstructores.getStyleClass().add("ritmo-table");
        tablaInstructores.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tablaInstructores, Priority.ALWAYS);

        // Col Instructor (avatar + nombre)
        TableColumn<AsistenciaInstructor, String> colInst = new TableColumn<>("INSTRUCTOR");
        colInst.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().instructor()));
        colInst.setPrefWidth(200);
        colInst.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                // Avatar con iniciales
                String[] parts = item.split(" ");
                String ini = parts.length >= 2 ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase() : item.substring(0, 2);
                String[] colores = avatarColor(ini);
                Label avatar = new Label(ini);
                avatar.setStyle(String.format(
                    "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 10px; " +
                    "-fx-font-weight: 700; -fx-background-radius: 9999px; " +
                    "-fx-min-width: 28px; -fx-min-height: 28px; -fx-alignment: center; -fx-padding: 2px 4px;",
                    colores[0], colores[1]));
                Label nombre = new Label(item);
                nombre.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #334155;");
                HBox hb = new HBox(8, avatar, nombre);
                hb.setAlignment(Pos.CENTER_LEFT);
                setGraphic(hb);
            }
        });

        // Col Clase (chip disciplina)
        TableColumn<AsistenciaInstructor, String> colClase = new TableColumn<>("CLASE");
        colClase.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().clase()));
        colClase.setPrefWidth(150);
        colClase.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                // Extraer nombre de disciplina (sin horario)
                String disc = item.contains("(") ? item.substring(0, item.indexOf("(")).trim() : item;
                setGraphic(UIComponents.crearChipDisciplina(disc));
            }
        });

        // Col Hora Entrada
        TableColumn<AsistenciaInstructor, String> colEntrada = new TableColumn<>("HORA ENTRADA");
        colEntrada.setCellValueFactory(d -> new SimpleStringProperty(tieneEntrada(d.getValue()) ? d.getValue().horaEntradaReal() : "--:--"));
        colEntrada.setPrefWidth(110);
        colEntrada.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item);
                setStyle("--:--".equals(item)
                    ? "-fx-text-fill: #94a3b8; -fx-font-weight: 600;"
                    : "-fx-text-fill: #16a34a; -fx-font-weight: 700;");
            }
        });

        TableColumn<AsistenciaInstructor, String> colSalida = new TableColumn<>("HORA SALIDA");
        colSalida.setCellValueFactory(d -> {
            LocalTime salida = horaProgramada(d.getValue(), 2);
            return new SimpleStringProperty(salida == null ? "--:--" : salida.format(FORMATO_HORA));
        });
        colSalida.setPrefWidth(110);
        colSalida.setCellFactory(col -> new TableCell<>() {
            private final Tooltip ayuda = new Tooltip("Hora de fin asignada a la clase");
            @Override protected void updateItem(String hora, boolean empty) {
                super.updateItem(hora, empty);
                setText(empty ? null : hora);
                setTooltip(empty || hora == null || "--:--".equals(hora) ? null : ayuda);
            }
        });

        // Col Estado (badge)
        TableColumn<AsistenciaInstructor, Void> colEstado = new TableColumn<>("ESTADO");
        colEstado.setPrefWidth(140);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                AsistenciaInstructor inst = getTableView().getItems().get(getIndex());

                long minutos = minutosTarde(inst);
                String estado;
                String colores;
                if (!tieneEntrada(inst)) {
                    estado = "Sin entrada";
                    colores = "-fx-background-color: #f1f5f9; -fx-text-fill: #64748b;";
                } else if (salidasMarcadas.contains(inst)) {
                    estado = "Turno completado";
                    colores = "-fx-background-color: #dcfce7; -fx-text-fill: #166534;";
                } else if (salidasConError.contains(inst)) {
                    estado = "Error al marcar salida";
                    colores = "-fx-background-color: #fee2e2; -fx-text-fill: #991b1b;";
                } else {
                    estado = "En clase";
                    colores = "-fx-background-color: #e0f2fe; -fx-text-fill: #0369a1;";
                }
                if (minutos > 0) estado += " · Tarde " + minutos + " min";
                Label badge = new Label(estado);
                badge.setWrapText(true);
                badge.setStyle(colores + " -fx-background-radius: 9999px; -fx-padding: 4px 10px; " +
                        "-fx-font-weight: 700; -fx-font-size: 11px;");
                setGraphic(badge);
            }
        });

        // Col Acción
        TableColumn<AsistenciaInstructor, Void> colAcc = new TableColumn<>("ACCIONES");
        colAcc.setPrefWidth(140);
        colAcc.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button();
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                AsistenciaInstructor inst = getTableView().getItems().get(getIndex());

                btn.setOnAction(null);
                if (salidasMarcadas.contains(inst)) {
                    btn.setText("Finalizado");
                    btn.setDisable(true);
                } else if (salidasConError.contains(inst)) {
                    btn.setText("Reintentar salida");
                    btn.setDisable(false);
                    btn.setOnAction(e -> {
                        salidasConError.remove(inst);
                        actualizarSalidas();
                    });
                } else if (tieneEntrada(inst)) {
                    btn.setText("Salida automática");
                    btn.setDisable(true);
                } else {
                    btn.setText("Marcar entrada");
                    btn.setDisable(!LocalDate.now(reloj).equals(dpFechaInstructor.getValue()));
                    btn.setOnAction(e -> {
                        LocalDate fecha = dpFechaInstructor.getValue();
                        if (!LocalDate.now(reloj).equals(fecha)) return;
                        asistenciaService.marcarEntradaInstructor(inst.instructor(), inst.clase(), fecha);
                        recargarInstructores();
                        actualizarSalidas();
                    });
                }
                btn.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 7px;");
                setGraphic(btn);
            }
        });

        tablaInstructores.getColumns().addAll(colInst, colClase, colEntrada, colSalida, colEstado, colAcc);
        tablaInstructores.setItems(filtradosInstructores);
        recargarInstructores();

        card.getChildren().addAll(header, tablaInstructores);
        return card;
    }

    // ══════════════════════════════════════════════════════════════════════
    //  LÓGICA DE FILTROS Y MARCADO
    // ══════════════════════════════════════════════════════════════════════

    /** Filtra la tabla de alumnos según el texto del buscador por nombre. */
    private void filtrarAlumnos() {
        String q = txtBuscarAlumno.getText().trim().toLowerCase();
        filtradosAlumnos.setPredicate(a -> q.isEmpty()
                || a.alumnoNombre().toLowerCase().contains(q)
                || a.codigo().contains(q));
        tablaAlumnos.refresh();
    }

    /** Filtra la tabla de instructores según el texto del buscador por nombre. */
    private void filtrarInstructores() {
        String q = txtBuscarInstructor.getText().trim().toLowerCase();
        String turno = cbTurno.getValue();
        filtradosInstructores.setPredicate(i -> {
            boolean nombreCoincide = q.isEmpty() || i.instructor().toLowerCase().contains(q);
            if (!nombreCoincide) return false;
            LocalTime hora = horaProgramada(i, 1);
            if (hora == null) return false;
            if (turno != null && turno.startsWith("Solo Mañana")) return hora.isBefore(LocalTime.NOON);
            if (turno != null && turno.startsWith("Solo Tarde")) return !hora.isBefore(LocalTime.NOON);
            return true;
        });
        tablaInstructores.refresh();
    }

    private void recargarInstructores() {
        if (listaInstructores == null) return;
        LocalDate fecha = dpFechaInstructor.getValue();
        salidasMarcadas.clear();
        salidasConError.clear();
        if (fecha == null) listaInstructores.clear();
        else {
            var asistencias = asistenciaService.getAsistenciasInstructores(fecha);
            for (AsistenciaInstructor asistencia : asistencias) {
                if (tieneEntrada(asistencia) && consultarSalida.test(asistencia, fecha)) {
                    salidasMarcadas.add(asistencia);
                }
            }
            listaInstructores.setAll(asistencias);
        }
        filtrarInstructores();
    }

    public void actualizarDatos() {
        if (modoAlumnos) {
            actualizarClases();
            recargarAlumnos();
        } else {
            recargarInstructores();
        }
    }

    private void actualizarClases() {
        String seleccion = cbClase.getValue();
        List<String> opciones = clasesDisponibles.get().stream().distinct().toList();
        if (cbClase.getItems().equals(opciones)) return;
        actualizandoClases = true;
        try {
            cbClase.getItems().setAll(opciones);
            cbClase.setValue(seleccion != null && opciones.contains(seleccion)
                    ? seleccion : opciones.stream().findFirst().orElse(null));
        } finally {
            actualizandoClases = false;
        }
    }

    /** Recarga los alumnos filtrando por fecha y clase seleccionada */
    private void recargarAlumnos() {
        if (actualizandoClases || listaAlumnos == null) return;
        LocalDate fecha = dpFechaAlumno.getValue();
        String clase = cbClase.getValue();
        if (fecha == null || clase == null) listaAlumnos.clear();
        else listaAlumnos.setAll(asistenciaService.getAsistenciasAlumnos(fecha, clase));
        filtrarAlumnos();
        actualizarHeaderAlumnos(clase);
    }

    private void actualizarHeaderAlumnos(String clase) {
        if (lblTituloClase == null || listaAlumnos == null) return;
        lblTituloClase.setText(clase == null ? "Alumnos inscritos" : "Alumnos inscritos en " + clase);
        long pres = listaAlumnos.stream().filter(a -> esAsistio(a.estado())).count();
        long pend = listaAlumnos.size() - pres;
        lblPresentes.setText(pres + " presentes");
        lblPendientes.setText(pend + " pendientes");
    }

    /** Marca asistencia usando el código rápido (campo de 4 dígitos). */
    private void marcarPorCodigoAlumno() {
        String cod = txtCodigoAlumno.getText().trim();
        if (cod.isEmpty()) return;
        LocalDate f = dpFechaAlumno.getValue() != null ? dpFechaAlumno.getValue() : LocalDate.now();
        String cl = cbClase.getValue() != null ? cbClase.getValue() : "General";
        for (int i = 0; i < listaAlumnos.size(); i++) {
            AsistenciaAlumno a = listaAlumnos.get(i);
            if (a.codigo().equals(cod)) {
                String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                asistenciaService.marcarAsistenciaAlumno(cod, f, cl);
                listaAlumnos.set(i, new AsistenciaAlumno(a.codigo(), a.alumnoNombre(),
                        "Asistió (" + hora + ")", hora));
                txtCodigoAlumno.clear();
                tablaAlumnos.refresh();
                actualizarHeaderAlumnos(cl);
                return;
            }
        }
        new Alert(Alert.AlertType.INFORMATION,
                "El código " + cod + " no corresponde a ningún alumno matriculado con pago al día para esta clase.").showAndWait();
    }

    /** Cambia entre pestañas Alumnos / Instructores. */
    private void cambiarModo() {
        actualizarDatos();
        actualizarEstilosSwitcher();
        boolean a = modoAlumnos;

        // Paneles de filtro
        panelFiltrosAlumno.setVisible(a);
        panelFiltrosAlumno.setManaged(a);
        panelFiltrosInstructor.setVisible(!a);
        panelFiltrosInstructor.setManaged(!a);

        // Título dinámico (acceder desde contenedorTabla)
        // Las tarjetas de la tabla son los 2 hijos del contenedorTabla
        contenedorTabla.getChildren().get(0).setVisible(a);
        contenedorTabla.getChildren().get(0).setManaged(a);
        contenedorTabla.getChildren().get(1).setVisible(!a);
        contenedorTabla.getChildren().get(1).setManaged(!a);
    }

    private void actualizarEstilosSwitcher() {
        String activo    = "-fx-background-color: white; -fx-text-fill: #1d4ed8; " +
                           "-fx-font-weight: 700; -fx-font-size: 12px; " +
                           "-fx-padding: 6px 16px; -fx-background-radius: 8px; -fx-cursor: hand;";
        String inactivo  = "-fx-background-color: transparent; -fx-text-fill: #64748b; " +
                           "-fx-font-weight: 600; -fx-font-size: 12px; " +
                           "-fx-padding: 6px 16px; -fx-cursor: hand;";
        btnTabAlumnos.setStyle(modoAlumnos ? activo : inactivo);
        btnTabInstructores.setStyle(modoAlumnos ? inactivo : activo);
    }

    // ══════════════════════════════════════════════════════════════════════
    //  UTILIDADES
    // ══════════════════════════════════════════════════════════════════════

    private boolean esAsistio(String estado) {
        return "Presente".equalsIgnoreCase(estado)
                || (estado != null && estado.startsWith("Asistió"));
    }

    private void actualizarSalidas() {
        LocalDateTime ahora = LocalDateTime.now(reloj);
        LocalDate fecha = dpFechaInstructor.getValue();
        if (!ahora.toLocalDate().equals(fecha)) return;

        boolean cambio = false;
        for (AsistenciaInstructor asistencia : listaInstructores) {
            if (!tieneEntrada(asistencia) || salidasMarcadas.contains(asistencia)
                    || salidasConError.contains(asistencia)) continue;

            LocalTime fin = horaProgramada(asistencia, 2);
            if (fin == null || ahora.toLocalTime().isBefore(fin)) continue;
            try {
                if (!consultarSalida.test(asistencia, fecha)) registrarSalida.accept(asistencia, fecha);
                salidasMarcadas.add(asistencia);
            } catch (RuntimeException error) {
                salidasConError.add(asistencia);
            }
            cambio = true;
        }
        if (cambio) tablaInstructores.refresh();
    }

    private static boolean tieneEntrada(AsistenciaInstructor asistencia) {
        String entrada = asistencia.horaEntradaReal();
        return entrada != null && !entrada.isBlank() && !"--:--".equals(entrada);
    }

    private static long minutosTarde(AsistenciaInstructor asistencia) {
        LocalTime inicio = horaProgramada(asistencia, 1);
        if (!tieneEntrada(asistencia) || inicio == null) return 0;
        return Math.max(0, ChronoUnit.MINUTES.between(inicio, LocalTime.parse(asistencia.horaEntradaReal())));
    }

    private static LocalTime horaProgramada(AsistenciaInstructor asistencia, int extremo) {
        var horario = HORARIO_CLASE.matcher(asistencia.clase());
        if (horario.find()) {
            try {
                return LocalTime.parse(horario.group(extremo));
            } catch (java.time.format.DateTimeParseException invalida) {
                return null;
            }
        }
        return extremo == 1 && asistencia.horaProgramada() != null
                ? LocalTime.parse(asistencia.horaProgramada()) : null;
    }

    private String[] avatarColor(String iniciales) {
        return switch (iniciales) {
            case "DM" -> new String[]{"#ffedd5", "#ea580c"};
            case "SP" -> new String[]{"#dcfce7", "#16a34a"};
            case "CR" -> new String[]{"#ccfbf1", "#0f766e"};
            case "VS" -> new String[]{"#fce7f3", "#be185d"};
            default   -> new String[]{"#e0f2fe", "#0284c7"};
        };
    }

    private Label miniLabel(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
        return l;
    }

    private Label miniLabelUpper(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        return l;
    }
}
