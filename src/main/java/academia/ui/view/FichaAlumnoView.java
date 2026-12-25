package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Alumno;
import academia.ui.model.Models.AsistenciaHistorial;
import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.ControlPeso;
import academia.ui.model.Models.HorarioAlumnoItem;
import academia.ui.model.Models.Matricula;
import academia.ui.model.Models.Pago;
import academia.ui.service.DatosDemo;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.converter.LocalDateStringConverter;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

public final class FichaAlumnoView extends VBox {

    private final DatosDemo datos = DatosDemo.getInstance();
    private Alumno alumno;
    private academia.ui.ResponsiveRow contenidoPerfil;
    private final Runnable onBack;

    // Campos formulario pestaña Datos
    private final TextField txtDni = new TextField();
    private final TextField txtCodigo = new TextField();
    private final TextField txtNombres = new TextField();
    private final TextField txtApellidos = new TextField();
    private final TextField txtTelefono = new TextField();
    private final TextField txtCorreo = new TextField();
    private final Button btnGuardar = new Button("Guardar");
    private final Button btnCancelar = new Button("Cancelar");

    private ObservableList<ControlPeso> listaPesos;
    private ObservableList<AsistenciaHistorial> listaAsistencias;
    private ObservableList<Pago> listaPagos;

    private Label lblUltimoPeso;
    private Label lblAsistioCount;
    private Label lblFaltoCount;

    // Tabs headers interactivos
    private HBox tabDatos;
    private HBox tabHorarios;
    private HBox tabPeso;
    private HBox tabPagos;
    private HBox tabAsist;
    private VBox panelContenidoDinamico;
    private VBox formularioDatos;

    // Lista de horarios asignados al alumno (Pestaña Horarios y disciplinas)
    private final ObservableList<HorarioAlumnoItem> listaHorariosAlumno = FXCollections.observableArrayList();
    private TableView<HorarioAlumnoItem> tblHorariosAlumno;
    private VBox cardElegirHorario;
    private ToggleGroup tgTipoPlanFicha;
    private RadioButton rbPorMesesFicha;
    private RadioButton rbSesionesFicha;
    private RadioButton rbUnDiaFicha;
    private DatePicker dpInicioFicha;
    private TextField txtDuracionMesesFicha;
    private TextField txtFinCalculadaFicha;
    private ComboBox<String> cbDisciplinaElegir;
    private ComboBox<ClaseProgramada> cbTurnoClase;
    private TextField txtPrecioTotalPlan;
    private Label lblSumaSugerida;
    private Label lblResumenPlan;
    private Label lblResumenSaldo;
    private Label lblResumenEstado;

    public FichaAlumnoView(Alumno alumno, Runnable onBack) {
        this.alumno = alumno != null ? alumno : new Alumno(
                "-",
                "-",
                "-",
                "-",
                "-",
                "-",
                LocalDate.now(),
                "-"
        );
        this.onBack = onBack;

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
                setPadding(new Insets(24, 32, 28, 32));
                setSpacing(20);
            }
        });

        // Datos iniciales
        listaPesos = datos.getHistorialPeso(this.alumno.codigo());
        listaAsistencias = datos.getHistorialAsistencia(this.alumno.codigo());
        listaPagos = datos.getPagosAlumno(this.alumno.codigo());

        inicializarHorariosAlumno();
        setEdicionHabilitada(false);
        construirVista();
    }

    private void inicializarHorariosAlumno() {
        listaHorariosAlumno.clear();
        listaHorariosAlumno.addAll(datos.getHorariosAlumno(this.alumno.codigo()));
    }

    private void construirVista() {
        // --- CABECERA ---
        HBox header = new HBox(14);
        header.setAlignment(Pos.CENTER_LEFT);

        Button backBtn = new Button("", Iconos.of("arrow_back", 18, "#334155"));
        backBtn.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; " +
                "-fx-padding: 6px 10px; " +
                "-fx-cursor: hand;"
        );
        backBtn.setOnAction(e -> onBack.run());

        Label title = new Label("Ficha del alumno");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        Region spacerH = new Region();
        HBox.setHgrow(spacerH, Priority.ALWAYS);

        Label badgeRegistro = new Label("Código de alumno " + alumno.codigo());
        badgeRegistro.setStyle("-fx-font-size: 12px; -fx-font-weight: 500; -fx-text-fill: #94a3b8;");

        header.getChildren().addAll(backBtn, title, spacerH, badgeRegistro);

        // --- CONTENIDO DOS COLUMNAS ---
        academia.ui.ResponsiveRow contentRow = new academia.ui.ResponsiveRow(24, 410).primerAncho(330);
        contenidoPerfil = contentRow;
        contentRow.setAlignment(Pos.TOP_LEFT);

        // Columna Izquierda (Tarjeta perfil 330px)
        VBox colIzq = crearColumnaIzquierda();

        // Columna Derecha (Pestañas + Formulario + Secciones)
        VBox colDer = crearColumnaDerecha();
        HBox.setHgrow(colDer, Priority.ALWAYS);

        contentRow.getChildren().addAll(colIzq, colDer);
        getChildren().addAll(header, contentRow);
    }

    private VBox crearColumnaIzquierda() {
        VBox card = new VBox(18);
        card.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 18px; " +
                "-fx-background-radius: 18px; " +
                "-fx-padding: 28px 24px; " +
                
                
                
                "-fx-alignment: center; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.02), 8, 0, 0, 2);"
        );

        // Avatar circular azul con iniciales blancas
        String ini = alumno.nombres().isBlank() ? "" : alumno.nombres().substring(0, 1);
        if (!alumno.nombres().isEmpty() && !alumno.apellidos().isEmpty()) {
            ini = (alumno.nombres().substring(0, 1) + alumno.apellidos().substring(0, 1)).toUpperCase();
        }

        Label avatarLbl = new Label(ini);
        avatarLbl.setStyle("-fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: white;");

        StackPane avatar = new StackPane(avatarLbl);
        avatar.setStyle(
                "-fx-background-color: #2563eb; " +
                "-fx-background-radius: 9999px; " +
                "-fx-min-width: 84px; -fx-min-height: 84px; " +
                "-fx-max-width: 84px; -fx-max-height: 84px; " +
                "-fx-alignment: center; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.35), 10, 0, 0, 3);"
        );

        Label lblNombre = new Label(alumno.getNombreCompleto());
        lblNombre.setStyle("-fx-font-size: 19px; -fx-font-weight: 800; -fx-text-fill: #0f172a; -fx-alignment: center;");
        lblNombre.setWrapText(true);

        // Código y Estado
        HBox codeAndStatus = new HBox(8);
        codeAndStatus.setAlignment(Pos.CENTER);

        Label lblCod = new Label("CÓD. " + alumno.codigo());
        lblCod.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #64748b;");

        Label badgeEstado = new Label(alumno.estado());
        badgeEstado.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-background-radius: 9999px; -fx-padding: 2px 10px; -fx-font-size: 11px; -fx-font-weight: 700;");

        codeAndStatus.getChildren().addAll(lblCod, badgeEstado);

        Separator sep = new Separator();
        sep.setStyle("-fx-opacity: 0.6; -fx-padding: 4px 0;");

        // Lista de datos de contacto con íconos grises
        VBox datosList = new VBox(12);
        datosList.setAlignment(Pos.CENTER_LEFT);
        datosList.setPadding(new Insets(0, 10, 0, 10));

        datosList.getChildren().addAll(
                itemIcono("badge", "DNI: " + alumno.dni()),
                itemIcono("phone", alumno.telefono()),
                itemIcono("mail", alumno.correo())
        );

        // Botones Volver y Editar
        academia.ui.ResponsiveToolbar botones = new academia.ui.ResponsiveToolbar(12);
        botones.setAlignment(Pos.CENTER);
        botones.setPadding(new Insets(8, 0, 0, 0));

        Button btnVolver = new Button("Volver");
        btnVolver.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-text-fill: #475569; " +
                "-fx-font-weight: 700; " +
                "-fx-font-size: 12px; " +
                "-fx-padding: 8px 24px; " +
                "-fx-background-radius: 8px; " +
                "-fx-border-radius: 8px; " +
                "-fx-cursor: hand;"
        );
        btnVolver.setOnAction(e -> onBack.run());

        Button btnEditar = new Button("Editar");
        btnEditar.textProperty().bind(javafx.beans.binding.Bindings.when(txtDni.editableProperty())
                .then("Bloquear edición").otherwise("Editar"));
        btnEditar.setStyle(
                "-fx-background-color: #2563eb; " +
                "-fx-text-fill: white; " +
                "-fx-font-weight: 700; " +
                "-fx-font-size: 12px; " +
                "-fx-padding: 8px 28px; " +
                "-fx-background-radius: 8px; " +
                "-fx-border-radius: 8px; " +
                "-fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 6, 0, 0, 2);"
        );
        btnEditar.setOnAction(e -> {
            boolean habilitar = formularioDatos == null || !txtDni.isEditable();
            activarTab("Datos");
            setEdicionHabilitada(habilitar);
        });

        HBox.setHgrow(btnVolver, Priority.ALWAYS);
        HBox.setHgrow(btnEditar, Priority.ALWAYS);
        btnVolver.setMaxWidth(Double.MAX_VALUE);
        btnEditar.setMaxWidth(Double.MAX_VALUE);
        Button btnRenovar = new Button("Renovar matrícula");
        btnRenovar.getStyleClass().add("btn-primary");
        btnRenovar.setMaxWidth(Double.MAX_VALUE);
        btnRenovar.setOnAction(e -> {
            if (RenovarMatriculaDialog.mostrar(getScene().getWindow(), alumno.codigo())) {
                activarTab("Plan y horario");
            }
        });
        VBox acciones = new VBox(10, botones, btnRenovar);
        botones.getChildren().addAll(btnVolver, btnEditar);

        card.getChildren().addAll(avatar, lblNombre, codeAndStatus, sep, datosList, acciones);
        return card;
    }

    private HBox itemIcono(String icon, String text) {
        HBox row = new HBox(10, Iconos.of(icon, 16, "#94a3b8"), new Label(text.isEmpty() ? "--" : text));
        row.setAlignment(Pos.CENTER_LEFT);
        ((Label) row.getChildren().get(1)).setStyle("-fx-font-size: 12px; -fx-text-fill: #475569; -fx-font-weight: 500;");
        return row;
    }

    private VBox crearColumnaDerecha() {
        VBox card = new VBox(20);
        card.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 18px; " +
                "-fx-background-radius: 18px; " +
                "-fx-padding: 20px 28px 28px 28px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.02), 8, 0, 0, 2);"
        );

        // Barra de pestañas interactiva superior
        academia.ui.ResponsiveToolbar tabBar = new academia.ui.ResponsiveToolbar(18);
        tabBar.setAlignment(Pos.CENTER_LEFT);
        tabBar.setStyle("-fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 4px 0;");

        tabDatos = crearTabHeader("assignment", "Datos", false);
        tabHorarios = crearTabHeader("clock", "Plan y horario", true);
        tabPeso = crearTabHeader("weight", "Control de peso", false);
        tabPagos = crearTabHeader("credit_card", "Pagos", false);
        tabAsist = crearTabHeader("person", "Asistencias", false);

        tabDatos.setOnMouseClicked(e -> activarTab("Datos"));
        tabHorarios.setOnMouseClicked(e -> activarTab("Plan y horario"));
        tabPeso.setOnMouseClicked(e -> activarTab("Control de peso"));
        tabPagos.setOnMouseClicked(e -> activarTab("Pagos"));
        tabAsist.setOnMouseClicked(e -> activarTab("Asistencias"));

        tabBar.getChildren().addAll(tabDatos, tabHorarios, tabPeso, tabPagos, tabAsist);

        // Contenedor dinámico (por defecto muestra Plan y horario tal como en la captura)
        panelContenidoDinamico = new VBox(22);
        panelContenidoDinamico.getChildren().add(crearSeccionHorariosDisciplinas());

        card.getChildren().addAll(tabBar, panelContenidoDinamico);
        academia.ui.ResponsiveTables.adaptar(card);
        return card;
    }

    private HBox crearTabHeader(String icon, String title, boolean activo) {
        HBox tab = new HBox(8);
        tab.setAlignment(Pos.CENTER);
        tab.setPadding(new Insets(6, 12, 10, 12));
        tab.setCursor(javafx.scene.Cursor.HAND);

        String color = activo ? "#2563eb" : "#64748b";
        tab.getChildren().addAll(Iconos.of(icon, 16, color), new Label(title));
        ((Label) tab.getChildren().get(1)).setStyle(String.format(
                "-fx-font-size: 13px; -fx-font-weight: %s; -fx-text-fill: %s;",
                activo ? "700" : "500", color
        ));

        if (activo) {
            tab.setStyle("-fx-border-color: transparent transparent #2563eb transparent; -fx-border-width: 0 0 2.5px 0;");
        } else {
            tab.setStyle("-fx-border-color: transparent;");
        }
        return tab;
    }

    /** Visible dentro del paquete para que una captura pueda abrir la pestaña
     *  sin simular el clic. */
    void activarTab(String nombre) {
        actualizarEstiloTab(tabDatos, "assignment", "Datos", "Datos".equals(nombre));
        actualizarEstiloTab(tabHorarios, "clock", "Plan y horario", "Plan y horario".equals(nombre));
        actualizarEstiloTab(tabPeso, "weight", "Control de peso", "Control de peso".equals(nombre));
        actualizarEstiloTab(tabPagos, "credit_card", "Pagos", "Pagos".equals(nombre));
        actualizarEstiloTab(tabAsist, "person", "Asistencias", "Asistencias".equals(nombre));

        panelContenidoDinamico.getChildren().clear();
        switch (nombre) {
            case "Plan y horario" -> panelContenidoDinamico.getChildren().add(crearSeccionHorariosDisciplinas());
            case "Control de peso" -> panelContenidoDinamico.getChildren().add(crearSeccionPeso());
            case "Pagos" -> panelContenidoDinamico.getChildren().add(crearSeccionPagos());
            case "Asistencias" -> panelContenidoDinamico.getChildren().add(crearSeccionAsistencias());
            default -> {
                if (formularioDatos == null) formularioDatos = crearFormularioDatos();
                panelContenidoDinamico.getChildren().add(formularioDatos);
            }
        }
        academia.ui.ResponsiveTables.adaptar(panelContenidoDinamico);
    }

    private void actualizarEstiloTab(HBox tab, String icon, String title, boolean activo) {
        String color = activo ? "#2563eb" : "#64748b";
        tab.getChildren().setAll(Iconos.of(icon, 16, color), new Label(title));
        ((Label) tab.getChildren().get(1)).setStyle(String.format(
                "-fx-font-size: 13px; -fx-font-weight: %s; -fx-text-fill: %s;",
                activo ? "700" : "500", color
        ));
        if (activo) {
            tab.setStyle("-fx-border-color: transparent transparent #2563eb transparent; -fx-border-width: 0 0 2.5px 0;");
        } else {
            tab.setStyle("-fx-border-color: transparent;");
        }
    }

    // ══════════════════════════════════════════════════════════════════════
    //  SECCIÓN: PLAN Y HORARIO DEL ALUMNO (Turnos fijos + Precios automáticos y editables)
    // ══════════════════════════════════════════════════════════════════════
    private VBox crearSeccionHorariosDisciplinas() {
        VBox sec = new VBox(20);

        Matricula matActual = datos.matriculaActual(alumno.codigo());
        ObservableList<Matricula> historialMatriculas =
                FXCollections.observableArrayList(datos.getHistorialMatriculas(alumno.codigo()));

        // 1. Resumen de Membresía / Plan Actual
        VBox cardResumen = new VBox(12);
        cardResumen.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 14px; -fx-background-radius: 14px; -fx-padding: 18px 22px;");

        HBox topResumen = new HBox(12);
        topResumen.setAlignment(Pos.CENTER_LEFT);

        Label titRes = new Label("PLAN Y ESTADO DE MATRÍCULA");
        titRes.setStyle("-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: #475569; -fx-letter-spacing: 0.5px;");
        Region spRes = new Region();
        HBox.setHgrow(spRes, Priority.ALWAYS);

        Button btnNuevoHorario = new Button("+ Asignar disciplina / turno");
        btnNuevoHorario.setStyle(
                "-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-font-weight: 700; -fx-font-size: 12px; -fx-padding: 8px 18px; " +
                "-fx-background-radius: 8px; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 6, 0, 0, 2);"
        );
        btnNuevoHorario.setOnAction(e -> {
            boolean visible = !cardElegirHorario.isVisible();
            if (visible) {
                prepararFormularioHorario(datos.matriculaActual(alumno.codigo()));
            }
            cardElegirHorario.setVisible(visible);
            cardElegirHorario.setManaged(visible);
        });

        topResumen.getChildren().addAll(titRes, spRes, btnNuevoHorario);

        boolean tieneMatricula = tienePlanAsignado(matActual);

        String planNom = tieneMatricula ? matActual.planDetalle() : "Sin plan asignado";
        BigDecimal precioTot = (tieneMatricula && matActual.precioTotal() != null) ? matActual.precioTotal() : BigDecimal.ZERO;
        BigDecimal saldoPend = (tieneMatricula && matActual.saldoPendiente() != null) ? matActual.saldoPendiente() : BigDecimal.ZERO;
        String estadoMat = tieneMatricula ? ((matActual.estado() != null) ? matActual.estado() : "Activa") : "Sin matrícula";

        if (tieneMatricula) {
            lblResumenPlan = new Label(planNom + "  (Total: " + UIComponents.formatMoney(precioTot) + ")");
            lblResumenSaldo = new Label("Saldo pendiente: " + UIComponents.formatMoney(saldoPend));
            lblResumenSaldo.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + (saldoPend.compareTo(BigDecimal.ZERO) > 0 ? "#d97706;" : "#16a34a;"));
            lblResumenEstado = new Label(estadoMat);
            lblResumenEstado.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-background-radius: 9999px; -fx-padding: 3px 12px; -fx-font-weight: 700; -fx-font-size: 11px;");
        } else {
            lblResumenPlan = new Label(planNom);
            lblResumenSaldo = new Label("Sin saldo pendiente");
            lblResumenSaldo.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #94a3b8;");
            lblResumenEstado = new Label(estadoMat);
            lblResumenEstado.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-background-radius: 9999px; -fx-padding: 3px 12px; -fx-font-weight: 700; -fx-font-size: 11px;");
        }
        lblResumenPlan.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        academia.ui.ResponsiveToolbar rowPillsRes = new academia.ui.ResponsiveToolbar(16, lblResumenPlan, lblResumenSaldo, lblResumenEstado);
        rowPillsRes.setAlignment(Pos.CENTER_LEFT);
        cardResumen.getChildren().addAll(topResumen, rowPillsRes);

        // 2. Card "ELEGIR DISCIPLINA Y TURNO DE HORARIO" (Fiel a la captura del usuario)
        cardElegirHorario = new VBox(16);
        cardElegirHorario.setStyle(
                "-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 14px; -fx-background-radius: 14px; -fx-padding: 22px 24px;"
        );
        cardElegirHorario.setVisible(false);
        cardElegirHorario.setManaged(false);

        Label lblKicker = new Label("CONFIGURAR PLAN Y HORARIO DEL ALUMNO");
        lblKicker.setStyle("-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: #1e40af; -fx-letter-spacing: 0.5px;");

        // Fila 1: Tipo de plan (Píldoras Radio: Por meses / Sesiones / Un día)
        VBox boxTipoPlan = new VBox(6);
        Label lblTitTipo = new Label("Tipo de plan *");
        lblTitTipo.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");

        tgTipoPlanFicha = new ToggleGroup();
        rbPorMesesFicha = new RadioButton("Por meses");
        rbPorMesesFicha.setToggleGroup(tgTipoPlanFicha);
        rbPorMesesFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");

        rbSesionesFicha = new RadioButton("Sesiones");
        rbSesionesFicha.setToggleGroup(tgTipoPlanFicha);
        rbSesionesFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");

        rbUnDiaFicha = new RadioButton("Un día");
        rbUnDiaFicha.setToggleGroup(tgTipoPlanFicha);
        rbUnDiaFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");

        tgTipoPlanFicha.selectedToggleProperty().addListener((o, ov, nv) -> {
            rbPorMesesFicha.setStyle(rbPorMesesFicha.isSelected() ? "-fx-font-weight: 700; -fx-text-fill: #1e40af;" : "-fx-font-weight: 600; -fx-text-fill: #334155;");
            rbSesionesFicha.setStyle(rbSesionesFicha.isSelected() ? "-fx-font-weight: 700; -fx-text-fill: #1e40af;" : "-fx-font-weight: 600; -fx-text-fill: #334155;");
            rbUnDiaFicha.setStyle(rbUnDiaFicha.isSelected() ? "-fx-font-weight: 700; -fx-text-fill: #1e40af;" : "-fx-font-weight: 600; -fx-text-fill: #334155;");
        });

        academia.ui.ResponsiveToolbar rowRadios = new academia.ui.ResponsiveToolbar(16, rbPorMesesFicha, rbSesionesFicha, rbUnDiaFicha);
        rowRadios.setAlignment(Pos.CENTER_LEFT);
        rowRadios.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 9999px; -fx-background-radius: 9999px; -fx-padding: 6px 16px; -fx-max-width: 340px;");
        boxTipoPlan.getChildren().addAll(lblTitTipo, rowRadios);

        // Fila 2: Fechas y Duración (Fecha inicio, Duración meses, Fecha fin calculada)
        GridPane gridFechas = new GridPane();
        gridFechas.setHgap(16);
        gridFechas.setVgap(6);
        ColumnConstraints cf1 = new ColumnConstraints(); cf1.setPercentWidth(35);
        ColumnConstraints cf2 = new ColumnConstraints(); cf2.setPercentWidth(30);
        ColumnConstraints cf3 = new ColumnConstraints(); cf3.setPercentWidth(35);
        gridFechas.getColumnConstraints().addAll(cf1, cf2, cf3);

        Label lblIni = new Label("Fecha de inicio");
        lblIni.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        dpInicioFicha = new DatePicker();
        dpInicioFicha.setValue(null);
        dpInicioFicha.setPromptText("dd/mm/aaaa");
        dpInicioFicha.setConverter(new LocalDateStringConverter(HorarioFicha.FECHA, HorarioFicha.FECHA));
        dpInicioFicha.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate fecha, boolean vacia) {
                super.updateItem(fecha, vacia);
                setDisable(!vacia && fecha.isBefore(LocalDate.now()));
            }
        });
        dpInicioFicha.setMaxWidth(Double.MAX_VALUE);
        dpInicioFicha.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 3px 6px;");

        Label lblDur = new Label("Duración (meses)");
        lblDur.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        txtDuracionMesesFicha = new TextField();
        txtDuracionMesesFicha.setPromptText("Ej. 1");
        txtDuracionMesesFicha.setMaxWidth(Double.MAX_VALUE);
        txtDuracionMesesFicha.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-size: 13px; -fx-font-weight: 700; -fx-padding: 6px 10px;");

        HBox lblFinBox = new HBox(4);
        lblFinBox.setAlignment(Pos.CENTER_LEFT);
        Label lblFin = new Label("Fecha de fin");
        lblFin.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        Region spFin = new Region();
        HBox.setHgrow(spFin, Priority.ALWAYS);
        Label lblCalc = new Label("Calculada");
        lblCalc.setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: #2563eb;");
        lblFinBox.getChildren().addAll(lblFin, spFin, lblCalc);

        txtFinCalculadaFicha = new TextField();
        txtFinCalculadaFicha.setEditable(false);
        txtFinCalculadaFicha.setPromptText("Calculada automáticamente");
        txtFinCalculadaFicha.setMaxWidth(Double.MAX_VALUE);
        txtFinCalculadaFicha.setStyle("-fx-background-color: #f1f5f9; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-size: 13px; -fx-font-weight: 700; -fx-padding: 6px 10px;");

        Runnable recalcularFin = () -> {
            lblIni.setText(rbUnDiaFicha.isSelected() ? "Fecha de la clase" : "Fecha de inicio");
            txtDuracionMesesFicha.setDisable(rbUnDiaFicha.isSelected());
            LocalDate ini = dpInicioFicha.getValue();
            if (ini == null) {
                txtFinCalculadaFicha.setText("");
                return;
            }
            try {
                LocalDate fin = rbUnDiaFicha.isSelected() ? ini : ini.plusMonths(duracionPlan());
                txtFinCalculadaFicha.setText(UIComponents.formatDate(fin));
            } catch (NumberFormatException | DateTimeException ex) {
                txtFinCalculadaFicha.clear();
            }
        };

        dpInicioFicha.valueProperty().addListener((o, ov, nv) -> recalcularFin.run());
        txtDuracionMesesFicha.textProperty().addListener((o, ov, nv) -> recalcularFin.run());
        tgTipoPlanFicha.selectedToggleProperty().addListener((o, ov, nv) -> recalcularFin.run());

        gridFechas.add(lblIni, 0, 0);
        gridFechas.add(dpInicioFicha, 0, 1);
        gridFechas.add(lblDur, 1, 0);
        gridFechas.add(txtDuracionMesesFicha, 1, 1);
        gridFechas.add(lblFinBox, 2, 0);
        gridFechas.add(txtFinCalculadaFicha, 2, 1);

        // Fila 3: Disciplina, Turno y Precio editable
        GridPane gridClases = new GridPane();
        gridClases.setHgap(16);
        gridClases.setVgap(12);
        ColumnConstraints cc1 = new ColumnConstraints(); cc1.setPercentWidth(30);
        ColumnConstraints cc2 = new ColumnConstraints(); cc2.setPercentWidth(45);
        ColumnConstraints cc3 = new ColumnConstraints(); cc3.setPercentWidth(25);
        gridClases.getColumnConstraints().addAll(cc1, cc2, cc3);

        VBox fDisc = new VBox(6);
        Label lDisc = new Label("Disciplina *");
        lDisc.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        cbDisciplinaElegir = new ComboBox<>();
        cbDisciplinaElegir.getItems().setAll(disciplinasParaInscripcion());
        cbDisciplinaElegir.setPromptText("Seleccionar disciplina...");
        cbDisciplinaElegir.setValue(null);
        cbDisciplinaElegir.setMaxWidth(Double.MAX_VALUE);
        cbDisciplinaElegir.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-padding: 4px 8px; -fx-font-size: 12px;");
        cbDisciplinaElegir.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(String d, boolean empty) {
                super.updateItem(d, empty);
                if (empty || d == null) {
                    setText("Seleccionar disciplina...");
                    setStyle("-fx-text-fill: #94a3b8;");
                } else {
                    setText(d);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });
        fDisc.getChildren().addAll(lDisc, cbDisciplinaElegir);

        VBox fTurno = new VBox(6);
        Label lTurno = new Label("Turno disponible *");
        lTurno.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        cbTurnoClase = new ComboBox<>();
        cbTurnoClase.setPromptText("Seleccionar turno disponible...");
        cbTurnoClase.setValue(null);
        cbTurnoClase.setMaxWidth(Double.MAX_VALUE);
        cbTurnoClase.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-padding: 4px 8px; -fx-font-size: 12px;");

        Label avisoTurnos = new Label();
        avisoTurnos.setWrapText(true);
        avisoTurnos.setStyle("-fx-font-size: 11px; -fx-text-fill: #475569;");
        avisoTurnos.visibleProperty().bind(avisoTurnos.textProperty().isNotEmpty());
        avisoTurnos.managedProperty().bind(avisoTurnos.visibleProperty());
        Runnable actualizarTurnos = () -> {
            String disciplina = cbDisciplinaElegir.getValue();
            LocalDate fecha = dpInicioFicha.getValue();
            boolean unDia = rbUnDiaFicha.isSelected();
            boolean faltaFecha = unDia && fecha == null;
            List<ClaseProgramada> clases = disciplina == null || faltaFecha ? List.of() : datos.getClases().stream()
                    .filter(c -> c.disciplina().equalsIgnoreCase(disciplina))
                    .filter(c -> !unDia || HorarioFicha.tieneClase(c, fecha))
                    .toList();
            if (!cbTurnoClase.getItems().equals(clases)) {
                ClaseProgramada seleccionado = cbTurnoClase.getValue();
                cbTurnoClase.getItems().setAll(clases);
                cbTurnoClase.setValue(seleccionado != null && clases.contains(seleccionado) ? seleccionado : null);
            }
            cbTurnoClase.setDisable(faltaFecha);
            if (faltaFecha) {
                avisoTurnos.setText("Elige la fecha de la clase para ver los turnos disponibles.");
            } else if (unDia && disciplina != null && clases.isEmpty()) {
                avisoTurnos.setText("No hay turnos de esta disciplina el " + UIComponents.formatDate(fecha) + ".");
            } else if (unDia && cbTurnoClase.getValue() != null) {
                avisoTurnos.setText("Clase del " + UIComponents.formatDate(fecha) + ".");
            } else {
                avisoTurnos.setText("");
            }
        };

        cbTurnoClase.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(ClaseProgramada c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) {
                    setText(null);
                } else {
                    String turno = c.horaInicio().compareTo("12:00") < 0 ? "🌅 Mañana" : "🌆 Noche";
                    String dias = String.join(", ", c.dias());
                    setText(turno + ": " + dias + " (" + c.horaInicio() + " - " + c.horaFin() + ") · " + c.instructor());
                    setStyle("-fx-font-size: 12px; -fx-padding: 6px 10px;");
                }
            }
        });
        cbTurnoClase.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(ClaseProgramada c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) {
                    setText("Seleccionar turno disponible...");
                } else {
                    String turno = c.horaInicio().compareTo("12:00") < 0 ? "🌅 Mañana" : "🌆 Noche";
                    String dias = String.join(", ", c.dias());
                    setText(turno + ": " + dias + " (" + c.horaInicio() + " - " + c.horaFin() + ") · " + c.instructor());
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });

        cbDisciplinaElegir.valueProperty().addListener((o, ov, nv) -> actualizarTurnos.run());
        cbTurnoClase.valueProperty().addListener((o, ov, nv) -> {
            LocalDate fecha = dpInicioFicha.getValue();
            if (rbUnDiaFicha.isSelected() && fecha != null && !cbTurnoClase.getItems().isEmpty()) {
                avisoTurnos.setText(nv == null ? "" : "Clase del " + UIComponents.formatDate(fecha) + ".");
            }
        });
        dpInicioFicha.valueProperty().addListener((o, ov, nv) -> actualizarTurnos.run());
        tgTipoPlanFicha.selectedToggleProperty().addListener((o, ov, nv) -> actualizarTurnos.run());
        fTurno.getChildren().addAll(lTurno, cbTurnoClase, avisoTurnos);

        VBox fPrecio = new VBox(6);
        HBox lPreBox = new HBox(new Label("Precio a cobrar (S/) *"), UIComponents.spacer(), new Label("Editable"));
        ((Label) lPreBox.getChildren().get(0)).setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        ((Label) lPreBox.getChildren().get(2)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #2563eb;");

        txtPrecioTotalPlan = new TextField();
        txtPrecioTotalPlan.setPromptText("0.00");
        txtPrecioTotalPlan.setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 5px 10px;");

        lblSumaSugerida = new Label("Seleccione tipo de plan y turno para calcular el precio.");
        lblSumaSugerida.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        var precioSugerido = new SimpleStringProperty("");
        java.util.function.Consumer<String> sugerirPrecio = importe -> {
            precioSugerido.set(importe);
            txtPrecioTotalPlan.setText(importe);
        };
        Runnable recalcularPrecioSugerido = () -> {
            if (tgTipoPlanFicha.getSelectedToggle() == null) {
                sugerirPrecio.accept("");
                lblSumaSugerida.setText("Seleccione tipo de plan y turno para calcular el precio.");
                return;
            }
            if (rbUnDiaFicha.isSelected()) {
                sugerirPrecio.accept("20.00");
                lblSumaSugerida.setText("💡 Clase suelta por un día: S/ 20.00 (editable).");
            } else if (rbSesionesFicha.isSelected()) {
                sugerirPrecio.accept("150.00");
                lblSumaSugerida.setText("💡 Paquete de sesiones: S/ 150.00 (editable).");
            } else {
                String t = txtDuracionMesesFicha.getText() != null ? txtDuracionMesesFicha.getText().trim() : "";
                if (t.isEmpty()) {
                    sugerirPrecio.accept("");
                    lblSumaSugerida.setText("💡 Ingrese la duración en meses para calcular el precio.");
                    return;
                }
                int meses;
                int numDisciplinas = 1;
                try {
                    meses = duracionPlan();
                    LocalDate inicio = dpInicioFicha.getValue();
                    if (inicio != null) {
                        var periodo = new HorarioFicha.Periodo(inicio, inicio.plusMonths(meses));
                        numDisciplinas = Math.max(1, disciplinasDelPeriodo(historialMatriculas, periodo,
                                false, cbDisciplinaElegir.getValue()).size());
                    }
                } catch (NumberFormatException | DateTimeException ex) {
                    sugerirPrecio.accept("");
                    lblSumaSugerida.setText("Ingrese una duración válida en meses.");
                    return;
                }

                if (meses >= 6) {
                    BigDecimal sem = new BigDecimal("80.00").multiply(new BigDecimal(numDisciplinas)).multiply(new BigDecimal(meses)).multiply(new BigDecimal("0.85")).setScale(2, java.math.RoundingMode.HALF_UP);
                    sugerirPrecio.accept(sem.toPlainString());
                    lblSumaSugerida.setText("💡 " + numDisciplinas + " disciplina(s) x " + meses + " meses (desc. semestral): S/ " + sem);
                } else {
                    BigDecimal tot = new BigDecimal("80.00").multiply(new BigDecimal(numDisciplinas)).multiply(new BigDecimal(meses));
                    sugerirPrecio.accept(tot.toPlainString());
                    lblSumaSugerida.setText("💡 " + numDisciplinas + " disciplina(s) x " + meses + " mes(es) x S/ 80.00 = S/ " + tot);
                }
            }
        };

        tgTipoPlanFicha.selectedToggleProperty().addListener((o, ov, nv) -> recalcularPrecioSugerido.run());
        txtDuracionMesesFicha.textProperty().addListener((o, ov, nv) -> recalcularPrecioSugerido.run());
        Runnable actualizarPrecioPorSeleccion = () -> {
            String precioElegido = txtPrecioTotalPlan.getText();
            boolean editado = !precioSugerido.get().equals(precioElegido);
            recalcularPrecioSugerido.run();
            if (editado) txtPrecioTotalPlan.setText(precioElegido);
        };
        dpInicioFicha.valueProperty().addListener((o, ov, nv) -> actualizarPrecioPorSeleccion.run());
        cbDisciplinaElegir.valueProperty().addListener((o, ov, nv) -> actualizarPrecioPorSeleccion.run());
        fPrecio.getChildren().addAll(lPreBox, txtPrecioTotalPlan, lblSumaSugerida);

        gridClases.add(fDisc, 0, 0);
        gridClases.add(fTurno, 1, 0);
        gridClases.add(fPrecio, 2, 0);

        // Botones de acción
        HBox rowBotonAsignar = new HBox(12);
        rowBotonAsignar.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancelarAsig = new Button("Cancelar");
        btnCancelarAsig.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-font-weight: 700; -fx-padding: 8px 18px; -fx-cursor: hand;");
        btnCancelarAsig.setOnAction(ev -> {
            limpiarFormularioHorario();
            cardElegirHorario.setVisible(false);
            cardElegirHorario.setManaged(false);
        });

        Button btnAsignar = new Button("Inscribir en este turno", Iconos.of("check", 16, "white"));
        btnAsignar.setStyle(
                "-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-font-weight: 700; -fx-font-size: 12px; -fx-padding: 8px 22px; " +
                "-fx-background-radius: 8px; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 6, 0, 0, 2);"
        );
        btnAsignar.setOnAction(ev -> inscribirTurno(historialMatriculas, actualizarTurnos, true));

        rowBotonAsignar.getChildren().addAll(btnCancelarAsig, btnAsignar);
        academia.ui.ResponsiveForms.adaptar(gridFechas, 620, true);
        academia.ui.ResponsiveForms.adaptar(gridClases, 620, false);
        cardElegirHorario.getChildren().addAll(lblKicker, boxTipoPlan, gridFechas, gridClases, rowBotonAsignar);

        // 3. Card de Tabla "HORARIOS ACTIVOS DEL ALUMNO"
        VBox cardTabla = new VBox(0);
        cardTabla.setStyle(
                "-fx-background-color: white; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 14px; -fx-background-radius: 14px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 6, 0, 0, 2);"
        );

        Label lblTitTabla = new Label("HORARIOS ASIGNADOS DEL ALUMNO");
        lblTitTabla.setStyle("-fx-font-size: 12px; -fx-font-weight: 800; -fx-text-fill: #0f172a; -fx-padding: 16px 20px 12px 20px;");

        tblHorariosAlumno = new TableView<>();
        tblHorariosAlumno.getStyleClass().add("ritmo-table");
        tblHorariosAlumno.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblHorariosAlumno.setPrefHeight(200);

        Label phHorarios = new Label("No hay horarios asignados.");
        phHorarios.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 24px;");
        tblHorariosAlumno.setPlaceholder(phHorarios);

        // Columna 0: Plan
        TableColumn<HorarioAlumnoItem, String> colPlan = new TableColumn<>("Plan");
        colPlan.setPrefWidth(145);
        colPlan.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().plan()));
        colPlan.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) { setGraphic(null); setText(null); return; }
                Label chip = new Label(p);
                chip.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; -fx-font-size: 11px; " +
                        "-fx-font-weight: 700; -fx-background-radius: 6px; -fx-padding: 3px 8px; -fx-border-color: #dbeafe; -fx-border-radius: 6px;");
                setGraphic(chip);
            }
        });

        // Columna 1: Disciplina
        TableColumn<HorarioAlumnoItem, String> colDisc = new TableColumn<>("Disciplina");
        colDisc.setPrefWidth(120);
        colDisc.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().disciplina()));
        colDisc.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String d, boolean empty) {
                super.updateItem(d, empty);
                if (empty || d == null) { setGraphic(null); return; }
                Label chip = new Label(d);
                chip.setStyle(String.format(
                    "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 11px; " +
                    "-fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 4px 10px;",
                    UIComponents.getBgColorDisciplina(d), UIComponents.getColorDisciplina(d)));
                setGraphic(chip);
            }
        });

        // Columna 2: Horario
        TableColumn<HorarioAlumnoItem, String> colHora = new TableColumn<>("Horario");
        colHora.setPrefWidth(110);
        colHora.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().horario()));
        colHora.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String h, boolean empty) {
                super.updateItem(h, empty);
                if (empty || h == null) { setText(null); return; }
                setText(h);
                setStyle("-fx-font-weight: 700; -fx-font-size: 12px; -fx-text-fill: #0f172a;");
            }
        });

        // Columna 3: Días
        TableColumn<HorarioAlumnoItem, HorarioAlumnoItem> colDias = new TableColumn<>("Días y fechas");
        colDias.setPrefWidth(165);
        colDias.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colDias.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioAlumnoItem horario, boolean empty) {
                super.updateItem(horario, empty);
                if (empty || horario == null) {
                    setText(null);
                    setTooltip(null);
                    return;
                }
                var periodo = HorarioFicha.periodoDe(horario, listaHorariosAlumno, historialMatriculas);
                setText(HorarioFicha.mostrarDias(horario, periodo));
                setWrapText(true);
                setTooltip(new Tooltip(periodo == null ? "Fecha sin registrar" : getText()));
                setStyle("-fx-font-size: 12px; -fx-text-fill: #475569; -fx-font-weight: 500;");
            }
        });

        // Columna 4: Sala / Instructor
        TableColumn<HorarioAlumnoItem, HorarioAlumnoItem> colSalaInst = new TableColumn<>("Sala / Instructor");
        colSalaInst.setPrefWidth(180);
        colSalaInst.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colSalaInst.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioAlumnoItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                VBox box = new VBox(2);
                box.setAlignment(Pos.CENTER_LEFT);
                Label lblSala = new Label(item.sala());
                lblSala.setStyle("-fx-font-weight: 600; -fx-font-size: 12px; -fx-text-fill: #334155;");
                Label lblInst = new Label("• " + item.instructor());
                lblInst.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                box.getChildren().addAll(lblSala, lblInst);
                setGraphic(box);
            }
        });

        // Columna 5: Estado
        TableColumn<HorarioAlumnoItem, String> colEst = new TableColumn<>("Estado");
        colEst.setPrefWidth(110);
        colEst.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        colEst.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String st, boolean empty) {
                super.updateItem(st, empty);
                if (empty || st == null) { setGraphic(null); return; }
                Label badge = new Label(st);
                badge.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-font-size: 11px; " +
                        "-fx-font-weight: 700; -fx-background-radius: 9999px; -fx-padding: 3px 10px;");
                setGraphic(badge);
            }
        });

        // Columna 6: Acciones
        TableColumn<HorarioAlumnoItem, HorarioAlumnoItem> colAcc = new TableColumn<>("Acciones");
        colAcc.setPrefWidth(90);
        colAcc.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colAcc.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioAlumnoItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                HBox box = new HBox(8);
                box.setAlignment(Pos.CENTER_LEFT);

                Button btnEdit = new Button("", Iconos.of("edit", 15, "#64748b"));
                btnEdit.setStyle("-fx-background-color: transparent; -fx-padding: 3px; -fx-cursor: hand;");
                btnEdit.setTooltip(new Tooltip("Modificar"));
                btnEdit.setOnAction(ev -> {
                    if (item.plan() != null) {
                        if (item.plan().contains("día")) {
                            rbUnDiaFicha.setSelected(true);
                        } else if (item.plan().contains("sesion")) {
                            rbSesionesFicha.setSelected(true);
                        } else {
                            rbPorMesesFicha.setSelected(true);
                        }
                    }
                    cbDisciplinaElegir.setValue(item.disciplina());
                    cardElegirHorario.setVisible(true);
                    cardElegirHorario.setManaged(true);
                });

                Button btnDel = new Button("", Iconos.of("delete", 15, "#94a3b8"));
                btnDel.setStyle("-fx-background-color: transparent; -fx-padding: 3px; -fx-cursor: hand;");
                btnDel.setTooltip(new Tooltip("Eliminar horario asignado"));
                btnDel.setOnAction(ev -> {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "¿Desea quitar esta disciplina y horario del alumno?", ButtonType.YES, ButtonType.NO);
                    confirm.initOwner(getScene().getWindow());
                    confirm.setHeaderText("Quitar horario de la matrícula");
                    if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
                    try {
                        datos.eliminarHorarioAlumno(alumno.codigo(), item);
                        listaHorariosAlumno.setAll(datos.getHorariosAlumno(alumno.codigo()));
                    } catch (IllegalArgumentException | IllegalStateException fallo) {
                        AlertasGuardado.mostrar(getScene().getWindow(), "No se pudo quitar el horario", fallo);
                    }
                });

                box.getChildren().addAll(btnEdit, btnDel);
                setGraphic(box);
            }
        });

        tblHorariosAlumno.getColumns().addAll(colPlan, colDisc, colHora, colDias, colSalaInst, colEst, colAcc);
        tblHorariosAlumno.setItems(listaHorariosAlumno);

        cardTabla.getChildren().addAll(lblTitTabla, tblHorariosAlumno);

        Label historialTitulo = new Label("Historial de matrículas y renovaciones");
        historialTitulo.getStyleClass().add("card-title");
        TableView<Matricula> historial = new TableView<>(historialMatriculas);
        historial.setMinWidth(0);
        historial.setPrefHeight(210);
        historial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        String[] titulos = {"Inicio", "Fin", "Plan", "Estado", "Importe"};
        for (int i = 0; i < titulos.length; i++) {
            final int indice = i;
            TableColumn<Matricula, String> columna = new TableColumn<>(titulos[i]);
            columna.setCellValueFactory(c -> new ReadOnlyStringWrapper(switch (indice) {
                case 0 -> UIComponents.formatDate(c.getValue().fechaInicio());
                case 1 -> UIComponents.formatDate(c.getValue().fechaFin());
                case 2 -> c.getValue().planDetalle();
                case 3 -> c.getValue().estado();
                default -> UIComponents.formatMoney(c.getValue().precioTotal());
            }));
            historial.getColumns().add(columna);
        }
        sec.getChildren().addAll(cardResumen, cardElegirHorario, cardTabla, historialTitulo, historial);
        return sec;
    }

    private void inscribirTurno(ObservableList<Matricula> historialMatriculas, Runnable actualizarTurnos,
                                boolean permitirRecarga) {
        if (tgTipoPlanFicha.getSelectedToggle() == null) {
            Alert a = new Alert(Alert.AlertType.WARNING, "Por favor seleccione el tipo de plan (Por meses, Sesiones o Un día).");
            a.showAndWait();
            return;
        }

        try {
            dpInicioFicha.commitValue();
        } catch (DateTimeException ex) {
            new Alert(Alert.AlertType.WARNING, "Ingrese una fecha válida en formato dd/mm/aaaa.").showAndWait();
            return;
        }

        LocalDate ini = dpInicioFicha.getValue();
        if (ini == null) {
            Alert a = new Alert(Alert.AlertType.WARNING, "Por favor seleccione la fecha de inicio.");
            a.showAndWait();
            return;
        }
        if (ini.isBefore(LocalDate.now())) {
            new Alert(Alert.AlertType.WARNING, "No puedes elegir una fecha anterior a hoy.").showAndWait();
            return;
        }

        if (cbDisciplinaElegir.getValue() == null || cbDisciplinaElegir.getValue().isBlank()) {
            Alert a = new Alert(Alert.AlertType.WARNING, "Por favor seleccione una disciplina.");
            a.showAndWait();
            return;
        }

        ClaseProgramada turnoSel = cbTurnoClase.getValue();

        if (turnoSel == null) {
            Alert a = new Alert(Alert.AlertType.WARNING, "Por favor seleccione un turno disponible.");
            a.showAndWait();
            return;
        }

        boolean unDia = rbUnDiaFicha.isSelected();
        if (unDia && !HorarioFicha.tieneClase(turnoSel, ini)) {
            new Alert(Alert.AlertType.WARNING, "Este turno no dicta clases el " + UIComponents.formatDate(ini) + ".")
                    .showAndWait();
            return;
        }

        int meses = 1;
        LocalDate fin;
        try {
            if (!unDia) meses = duracionPlan();
            fin = unDia ? ini : ini.plusMonths(meses);
        } catch (NumberFormatException | DateTimeException ex) {
            new Alert(Alert.AlertType.WARNING, "Ingrese una duración válida en meses.").showAndWait();
            return;
        }

        var periodo = new HorarioFicha.Periodo(ini, fin);
        if (avisarCruce(historialMatriculas, turnoSel, periodo)) return;

        BigDecimal precioNuevo;
        try {
            String txtP = txtPrecioTotalPlan.getText() != null ? txtPrecioTotalPlan.getText().trim() : "";
            if (txtP.isEmpty()) throw new NumberFormatException();
            precioNuevo = new BigDecimal(txtP.replace(',', '.'));
            if (precioNuevo.compareTo(BigDecimal.ZERO) < 0) throw new NumberFormatException();
            precioNuevo.movePointRight(2).longValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            Alert a = new Alert(Alert.AlertType.ERROR, "Ingrese un importe válido mayor o igual a 0, en soles y céntimos.");
            a.showAndWait();
            return;
        }

        String planDesc = unDia ? "Solo un día" : rbSesionesFicha.isSelected() ? "Por sesiones" : "Por meses (" + meses + " m.)";
        String disc = cbDisciplinaElegir.getValue();
        Matricula actual = datos.matriculaActual(alumno.codigo());
        boolean soloAsignarTurno = false;
        Matricula renovacionProvisional = null;
        boolean requiereOtraMatricula = requiereMatriculaIndependiente(actual, periodo);
        boolean cambiarPlan = requiereOtraMatricula && !ini.isAfter(actual.fechaFin())
                && !"Cancelada".equals(actual.estado());
        if (cambiarPlan && !validarCambioPlan(actual, periodo, historialMatriculas)) return;

        if (requiereOtraMatricula && !cambiarPlan) {
            actual = renovarParaInscripcion(historialMatriculas, periodo, actual);
            if (actual == null) return;
            soloAsignarTurno = coincidePlan(actual, turnoSel, planDesc, precioNuevo);
            if (soloAsignarTurno) {
                actualizarResumenPlan(actual.planDetalle(), actual.precioTotal(), actual.saldoPendiente(), actual.estado());
            } else {
                renovacionProvisional = actual;
            }
            if (!restaurarTurno(actualizarTurnos, turnoSel) || avisarCruce(historialMatriculas, turnoSel, periodo)) {
                if (renovacionProvisional != null && !cancelarRenovacionIncompleta(historialMatriculas, renovacionProvisional)) {
                    avisarRenovacionIncompleta();
                }
                return;
            }
        }

        String diasStr = HorarioFicha.mostrarDias(turnoSel, periodo, unDia);
        String horarioStr = turnoSel.horaInicio() + " – " + turnoSel.horaFin();
        String salaStr = turnoSel.sala();
        String inst = turnoSel.instructor();

        HorarioAlumnoItem nuevoItem = new HorarioAlumnoItem(
            java.util.UUID.randomUUID().toString(),
            turnoSel.id(),
            planDesc,
            disc,
            horarioStr,
            diasStr,
            salaStr,
            inst,
            "Confirmado"
        );


        List<String> todasDiscs = disciplinasDelPeriodo(historialMatriculas, periodo, unDia, disc);

        BigDecimal totalPagado = actual == null ? BigDecimal.ZERO : actual.precioTotal().subtract(actual.saldoPendiente());

        BigDecimal saldoRestante = precioNuevo.subtract(totalPagado);
        if (saldoRestante.compareTo(BigDecimal.ZERO) < 0) saldoRestante = BigDecimal.ZERO;

        String nuevoEstado = saldoRestante.compareTo(BigDecimal.ZERO) == 0 ? "Activa" : "Pendiente";

        Matricula nueva = new Matricula(alumno.codigo(), alumno.nombreCompleto(), alumno.dni(), planDesc, planDesc, todasDiscs, ini, fin, precioNuevo, saldoRestante, nuevoEstado, inst);
        if (cambiarPlan && !confirmarCambioPlan(actual, nueva, totalPagado)) return;

        try {
            if (soloAsignarTurno) datos.agregarHorarioAlumno(alumno.codigo(), nuevoItem);
            else datos.guardarPlanAlumno(alumno.codigo(), nuevoItem, nueva);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            if (renovacionProvisional != null) {
                if (!recargarDatosFicha(historialMatriculas)) {
                    avisarRenovacionIncompleta();
                    return;
                }
                if (listaHorariosAlumno.stream().anyMatch(h -> h.id().equals(nuevoItem.id()))) {
                    terminarInscripcion(nueva, unDia);
                    return;
                }
                if (cancelarRenovacionIncompleta(historialMatriculas, renovacionProvisional)) {
                    AlertasGuardado.mostrar(getScene().getWindow(), "No se pudo completar el nuevo plan", ex);
                } else {
                    avisarRenovacionIncompleta();
                }
                return;
            }
            var causa = ex.getCause();
            if (permitirRecarga && causa != null && causa.getMessage() != null
                    && causa.getMessage().startsWith("Los datos cambiaron en otra ventana.")) {
                reintentarInscripcion(historialMatriculas, actualizarTurnos, turnoSel);
            } else {
                String encabezado = soloAsignarTurno ? "Matrícula renovada. Queda por guardar el turno"
                        : "No se pudo guardar la inscripción";
                AlertasGuardado.mostrar(getScene().getWindow(), encabezado, ex);
            }
            return;
        }
        listaHorariosAlumno.add(nuevoItem);
        historialMatriculas.setAll(datos.getHistorialMatriculas(alumno.codigo()));
        terminarInscripcion(nueva, unDia);
    }

    private boolean validarCambioPlan(Matricula actual, HorarioFicha.Periodo periodo, List<Matricula> historial) {
        if (!HorarioFicha.puedeCambiarPlan(actual, periodo, listaHorariosAlumno, historial,
                datos.getHistorialAsistencia(alumno.codigo()))) {
            Alert aviso = new Alert(Alert.AlertType.WARNING, "La última matrícula abarca del "
                    + UIComponents.formatDate(actual.fechaInicio()) + " al " + UIComponents.formatDate(actual.fechaFin())
                    + ". Para inscribir otro plan, elige como inicio el "
                    + UIComponents.formatDate(actual.fechaFin().plusDays(1)) + " o una fecha posterior."
                    + "\n\nPuedes cambiar una matrícula activa o pendiente para fechas que coincidan si ya no tiene horarios ni asistencias registradas.");
            aviso.initOwner(getScene().getWindow());
            aviso.setHeaderText("Revisa las fechas del plan");
            aviso.showAndWait();
            return false;
        }
        Matricula otra = HorarioFicha.otraMatriculaEn(actual, periodo, historial);
        if (otra == null) return true;
        Alert aviso = new Alert(Alert.AlertType.WARNING, "El periodo coincide con otra matrícula del "
                + UIComponents.formatDate(otra.fechaInicio()) + " al " + UIComponents.formatDate(otra.fechaFin())
                + ". Elige fechas que queden fuera de ese periodo.");
        aviso.initOwner(getScene().getWindow());
        aviso.setHeaderText("Ya hay otra matrícula en esas fechas");
        aviso.showAndWait();
        return false;
    }

    private boolean confirmarCambioPlan(Matricula actual, Matricula nueva, BigDecimal pagado) {
        if (nueva.precioTotal().compareTo(pagado) < 0) {
            Alert aviso = new Alert(Alert.AlertType.WARNING, "El importe del plan debe ser al menos "
                    + UIComponents.formatMoney(pagado) + ", que es lo que el alumno ya pagó.");
            aviso.initOwner(getScene().getWindow());
            aviso.setHeaderText("Revisa el importe del nuevo plan");
            aviso.showAndWait();
            return false;
        }

        ButtonType cambiar = new ButtonType("Cambiar plan y asignar turno", ButtonBar.ButtonData.OK_DONE);
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                actual.planDetalle() + " (" + UIComponents.formatDate(actual.fechaInicio()) + " al "
                        + UIComponents.formatDate(actual.fechaFin()) + ") se actualizará a " + nueva.planDetalle()
                        + " (" + UIComponents.formatDate(nueva.fechaInicio()) + " al "
                        + UIComponents.formatDate(nueva.fechaFin()) + ")."
                        + "\n\nImporte del nuevo plan: " + UIComponents.formatMoney(nueva.precioTotal())
                        + "\nPago aplicado: " + UIComponents.formatMoney(pagado)
                        + "\nSaldo pendiente: " + UIComponents.formatMoney(nueva.saldoPendiente()),
                cambiar, ButtonType.CANCEL);
        confirmacion.initOwner(getScene().getWindow());
        confirmacion.setHeaderText("Cambiar el plan de esta matrícula");
        return confirmacion.showAndWait().orElse(ButtonType.CANCEL) == cambiar;
    }

    private List<String> disciplinasDelPeriodo(List<Matricula> historial, HorarioFicha.Periodo periodo,
                                               boolean unDia, String disciplinaElegida) {
        var disciplinas = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        listaHorariosAlumno.stream()
                .filter(h -> HorarioFicha.esUnDia(h.plan()) == unDia)
                .filter(h -> periodo.equals(HorarioFicha.periodoDe(h, listaHorariosAlumno, historial)))
                .map(HorarioAlumnoItem::disciplina).forEach(disciplinas::add);
        if (disciplinaElegida != null) disciplinas.add(disciplinaElegida);
        return List.copyOf(disciplinas);
    }

    private void terminarInscripcion(Matricula matricula, boolean unDia) {
        actualizarResumenPlan(matricula.planDetalle(), matricula.precioTotal(), matricula.saldoPendiente(), matricula.estado());
        limpiarFormularioHorario();
        cardElegirHorario.setVisible(false);
        cardElegirHorario.setManaged(false);

        Alert a = new Alert(Alert.AlertType.INFORMATION, unDia
                ? "Clase del " + UIComponents.formatDate(matricula.fechaInicio()) + " inscrita."
                : "Turno inscrito.");
        a.showAndWait();
    }

    private void actualizarResumenPlan(String planDesc, BigDecimal precioNuevo, BigDecimal saldoRestante, String nuevoEstado) {
        lblResumenPlan.setText(planDesc + "  (Total: " + UIComponents.formatMoney(precioNuevo) + ")");
        lblResumenSaldo.setText("Saldo pendiente: " + UIComponents.formatMoney(saldoRestante));
        lblResumenSaldo.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: " + (saldoRestante.compareTo(BigDecimal.ZERO) > 0 ? "#d97706;" : "#16a34a;"));
        lblResumenEstado.setText(nuevoEstado);
    }

    private boolean avisarCruce(List<Matricula> historial, ClaseProgramada turno, HorarioFicha.Periodo periodo) {
        for (HorarioAlumnoItem horario : listaHorariosAlumno) {
            var anterior = HorarioFicha.periodoDe(horario, listaHorariosAlumno, historial);
            LocalDate cruce = HorarioFicha.fechaDeCruce(horario, anterior, turno, periodo);
            if (cruce == null) continue;
            Alert alerta = new Alert(Alert.AlertType.ERROR, "El " + UIComponents.formatDate(cruce)
                    + " el alumno ya tiene " + horario.disciplina() + " de " + horario.horario()
                    + ". Elige otra fecha u otro turno.");
            alerta.setHeaderText("Cruce de horario");
            alerta.showAndWait();
            return true;
        }
        return false;
    }

    private static boolean coincidePlan(Matricula matricula, ClaseProgramada turno, String plan, BigDecimal precio) {
        return matricula != null && plan.equalsIgnoreCase(matricula.tipoPlan())
                && plan.equalsIgnoreCase(matricula.planDetalle())
                && matricula.disciplinas().size() == 1
                && turno.disciplina().equalsIgnoreCase(matricula.disciplinas().getFirst())
                && turno.instructor().equalsIgnoreCase(matricula.instructorAsignado())
                && precio.compareTo(matricula.precioTotal()) == 0;
    }

    private Matricula renovarParaInscripcion(ObservableList<Matricula> historial, HorarioFicha.Periodo periodo,
                                            Matricula anterior) {
        try {
            datos.renovarMatricula(alumno.codigo(), periodo.inicio(), periodo.fin());
        } catch (IllegalArgumentException | IllegalStateException fallo) {
            AlertasGuardado.mostrar(getScene().getWindow(), "No se pudo renovar la matrícula", fallo);
            return null;
        }
        // Comprobar la renovación en los datos recargados antes de asignar el turno.
        if (!recargarDatosFicha(historial)) return null;
        Matricula renovada = datos.matriculaActual(alumno.codigo());
        if (renovada == null || !periodo.inicio().equals(renovada.fechaInicio())
                || !periodo.fin().equals(renovada.fechaFin())
                || !java.util.Objects.equals(anterior.tipoPlan(), renovada.tipoPlan())
                || !java.util.Objects.equals(anterior.planDetalle(), renovada.planDetalle())
                || anterior.precioTotal().compareTo(renovada.precioTotal()) != 0
                || renovada.precioTotal().compareTo(renovada.saldoPendiente()) != 0) {
            AlertasGuardado.mostrar(getScene().getWindow(), "No se pudo confirmar la renovación",
                    "La matrícula para la nueva fecha no se confirmó. Vuelve a intentar guardar.");
            return null;
        }
        return renovada;
    }

    private boolean cancelarRenovacionIncompleta(ObservableList<Matricula> historial, Matricula provisional) {
        Matricula actual = datos.matriculaActual(alumno.codigo());
        if (!provisional.equals(actual)) return false;
        Matricula cancelada = new Matricula(actual.codigo(), actual.alumnoNombre(), actual.alumnoDni(),
                actual.tipoPlan(), actual.planDetalle(), actual.disciplinas(), actual.fechaInicio(), actual.fechaFin(),
                BigDecimal.ZERO.setScale(2), BigDecimal.ZERO.setScale(2), "Cancelada", actual.instructorAsignado());
        try {
            datos.actualizarMatricula(actual, cancelada);
        } catch (IllegalArgumentException | IllegalStateException fallo) {
            return false;
        }
        if (!recargarDatosFicha(historial) || !cancelada.equals(datos.matriculaActual(alumno.codigo()))) return false;
        actualizarResumenPlan(cancelada.planDetalle(), cancelada.precioTotal(), cancelada.saldoPendiente(), cancelada.estado());
        return true;
    }

    private void avisarRenovacionIncompleta() {
        AlertasGuardado.mostrar(getScene().getWindow(), "Quedó una renovación pendiente de revisar",
                "El plan elegido aún no se pudo confirmar. Revisa la matrícula antes de registrar un pago.");
    }

    private List<String> disciplinasParaInscripcion() {
        var disciplinas = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        disciplinas.addAll(datos.getDisciplinasCatalogo());
        datos.getClases().forEach(turno -> disciplinas.add(turno.disciplina()));
        return List.copyOf(disciplinas);
    }

    private void reintentarInscripcion(ObservableList<Matricula> historialMatriculas, Runnable actualizarTurnos,
                                       ClaseProgramada turnoAnterior) {
        if (recargarDatosFicha(historialMatriculas) && restaurarTurno(actualizarTurnos, turnoAnterior)) {
            inscribirTurno(historialMatriculas, actualizarTurnos, false);
        }
    }

    private boolean recargarDatosFicha(ObservableList<Matricula> historialMatriculas) {
        try {
            datos.recargarDatos();
        } catch (RuntimeException fallo) {
            AlertasGuardado.mostrar(getScene().getWindow(), "No se pudieron actualizar los datos de la inscripción", fallo);
            return false;
        }
        Alumno fichaActualizada = datos.buscarPorCodigo(alumno.codigo());
        if (fichaActualizada == null || !fichaActualizada.dni().equals(alumno.dni())) {
            AlertasGuardado.mostrar(getScene().getWindow(), "La ficha del alumno cambió",
                    "Vuelve a Alumnos y abre de nuevo el perfil para inscribir.");
            return false;
        }
        alumno = fichaActualizada;
        inicializarHorariosAlumno();
        historialMatriculas.setAll(datos.getHistorialMatriculas(alumno.codigo()));
        return true;
    }

    private boolean restaurarTurno(Runnable actualizarTurnos, ClaseProgramada turnoAnterior) {
        String disciplina = turnoAnterior.disciplina();
        cbDisciplinaElegir.getItems().setAll(disciplinasParaInscripcion());
        cbDisciplinaElegir.setValue(cbDisciplinaElegir.getItems().stream()
                .filter(d -> d.equalsIgnoreCase(disciplina)).findFirst().orElse(null));
        actualizarTurnos.run();
        if (!cbTurnoClase.getItems().contains(turnoAnterior)) {
            cbTurnoClase.setValue(null);
            AlertasGuardado.mostrar(getScene().getWindow(), "El turno cambió",
                    "Selecciona un turno de la lista actualizada e intenta guardar la inscripción.");
            return false;
        }
        cbTurnoClase.setValue(turnoAnterior);
        return true;
    }

    private int duracionPlan() {
        String texto = txtDuracionMesesFicha.getText().strip();
        return texto.isEmpty() ? 1 : Math.max(1, Integer.parseInt(texto));
    }

    private static boolean tienePlanAsignado(Matricula matricula) {
        return matricula != null && matricula.planDetalle() != null && !matricula.planDetalle().isBlank()
                && !"Sin plan asignado".equalsIgnoreCase(matricula.planDetalle())
                && !"Sin plan".equalsIgnoreCase(matricula.tipoPlan());
    }

    private static boolean requiereMatriculaIndependiente(Matricula actual, HorarioFicha.Periodo periodo) {
        if (!tienePlanAsignado(actual) || actual.fechaInicio() == null || actual.fechaFin() == null) return false;
        return !actual.fechaInicio().equals(periodo.inicio()) || !actual.fechaFin().equals(periodo.fin());
    }

    private void limpiarFormularioHorario() {
        if (tgTipoPlanFicha != null) {
            tgTipoPlanFicha.selectToggle(null);
            if (rbPorMesesFicha != null) rbPorMesesFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");
            if (rbSesionesFicha != null) rbSesionesFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");
            if (rbUnDiaFicha != null) rbUnDiaFicha.setStyle("-fx-font-weight: 600; -fx-text-fill: #334155;");
        }
        if (dpInicioFicha != null) dpInicioFicha.setValue(null);
        if (txtDuracionMesesFicha != null) {
            txtDuracionMesesFicha.clear();
            txtDuracionMesesFicha.setDisable(false);
        }
        if (txtFinCalculadaFicha != null) txtFinCalculadaFicha.clear();
        if (cbDisciplinaElegir != null) cbDisciplinaElegir.setValue(null);
        if (cbTurnoClase != null) {
            cbTurnoClase.getItems().clear();
            cbTurnoClase.setValue(null);
        }
        if (txtPrecioTotalPlan != null) txtPrecioTotalPlan.clear();
        if (lblSumaSugerida != null) lblSumaSugerida.setText("Seleccione tipo de plan y turno para calcular el precio.");
    }

    private void prepararFormularioHorario(Matricula matricula) {
        limpiarFormularioHorario();
        if (!tienePlanAsignado(matricula) || matricula.fechaInicio() == null || matricula.fechaFin() == null
                || matricula.fechaInicio().isBefore(LocalDate.now())) return;

        String plan = (matricula.tipoPlan() + " " + matricula.planDetalle()).toLowerCase(java.util.Locale.ROOT);
        if (plan.contains("día")) {
            rbUnDiaFicha.setSelected(true);
        } else if (plan.contains("sesion")) {
            rbSesionesFicha.setSelected(true);
        } else {
            rbPorMesesFicha.setSelected(true);
        }

        dpInicioFicha.setValue(matricula.fechaInicio());
        long meses = java.time.temporal.ChronoUnit.MONTHS.between(
                java.time.YearMonth.from(matricula.fechaInicio()),
                java.time.YearMonth.from(matricula.fechaFin()));
        txtDuracionMesesFicha.setText(Long.toString(Math.max(1, meses)));
    }

    private VBox crearFormularioDatos() {
        VBox form = new VBox(14);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(14);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(c1, c2);

        txtDni.setText(alumno.dni());
        txtCodigo.setText(alumno.codigo());
        txtCodigo.setEditable(false);
        txtCodigo.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-font-weight: bold; -fx-alignment: center; -fx-padding: 8px 12px;");

        txtNombres.setText(alumno.nombres());
        txtApellidos.setText(alumno.apellidos());
        txtTelefono.setText(alumno.telefono());
        txtCorreo.setText(alumno.correo());

        String estiloInput = "-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 8px 12px; -fx-font-size: 13px; -fx-text-fill: #0f172a;";
        txtDni.setStyle(estiloInput);
        txtNombres.setStyle(estiloInput);
        txtApellidos.setStyle(estiloInput);
        txtTelefono.setStyle(estiloInput);
        txtTelefono.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                txtTelefono.setText(newVal.replaceAll("[^\\d]", ""));
            }
            if (txtTelefono.getText().length() > 9) {
                txtTelefono.setText(txtTelefono.getText().substring(0, 9));
            }
        });
        txtCorreo.setStyle(estiloInput);

        // Fila 1: DNI y Código de asistencia
        VBox fDni = new VBox(4, crearLabelForm("DNI"), txtDni);
        HBox lCodBox = new HBox(crearLabelForm("Código de asistencia"), UIComponents.spacer(), new Label("Solo lectura"));
        ((Label) lCodBox.getChildren().get(2)).setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
        VBox fCod = new VBox(4, lCodBox, txtCodigo);

        // Fila 2: Nombres y Apellidos
        VBox fNom = new VBox(4, crearLabelForm("Nombres"), txtNombres);
        VBox fApe = new VBox(4, crearLabelForm("Apellidos"), txtApellidos);

        // Fila 3: Teléfono y Correo
        VBox fTel = new VBox(4, crearLabelForm("Teléfono"), txtTelefono);
        VBox fCor = new VBox(4, crearLabelForm("Correo"), txtCorreo);

        grid.add(fDni, 0, 0);
        grid.add(fCod, 1, 0);
        grid.add(fNom, 0, 1);
        grid.add(fApe, 1, 1);
        grid.add(fTel, 0, 2);
        grid.add(fCor, 1, 2);

        // Botones Guardar y Cancelar
        HBox footForm = new HBox(12);
        footForm.setAlignment(Pos.CENTER_RIGHT);
        footForm.setPadding(new Insets(6, 0, 0, 0));

        btnCancelar.setStyle(
                "-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-text-fill: #475569; " +
                "-fx-font-weight: 600; -fx-font-size: 12px; -fx-padding: 8px 20px; " +
                "-fx-background-radius: 8px; -fx-border-radius: 8px; -fx-cursor: hand;"
        );
        btnCancelar.setOnAction(e -> {
            txtDni.setText(alumno.dni());
            txtNombres.setText(alumno.nombres());
            txtApellidos.setText(alumno.apellidos());
            txtTelefono.setText(alumno.telefono());
            txtCorreo.setText(alumno.correo());
            setEdicionHabilitada(false);
        });

        btnGuardar.setStyle(
                "-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-font-weight: 700; -fx-font-size: 12px; -fx-padding: 8px 24px; " +
                "-fx-background-radius: 8px; -fx-border-radius: 8px; -fx-cursor: hand;"
        );
        btnGuardar.setOnAction(e -> {
            String tel = txtTelefono.getText().trim();
            if (!tel.isEmpty() && !tel.matches("^9\\d{8}$")) {
                Alert a = new Alert(Alert.AlertType.WARNING, "El teléfono debe tener 9 dígitos y empezar con 9.");
                a.showAndWait();
                return;
            }
            var actualizado = new Alumno(
                    alumno.codigo(),
                    txtDni.getText().trim(),
                    txtNombres.getText().trim(),
                    txtApellidos.getText().trim(),
                    txtTelefono.getText().trim(),
                    txtCorreo.getText().trim(),
                    alumno.fechaNacimiento(),
                    alumno.estado()
            );
            datos.guardar(actualizado);
            alumno = actualizado;
            contenidoPerfil.getChildren().set(0, crearColumnaIzquierda());
            setEdicionHabilitada(false);
            Alert a = new Alert(Alert.AlertType.INFORMATION, "Datos del alumno actualizados correctamente.");
            a.showAndWait();
        });

        footForm.getChildren().addAll(btnCancelar, btnGuardar);
        Button editarDatos = new Button();
        editarDatos.getStyleClass().add("btn-secondary");
        editarDatos.textProperty().bind(javafx.beans.binding.Bindings.when(txtDni.editableProperty())
                .then("Bloquear edición").otherwise("Editar datos"));
        editarDatos.setOnAction(e -> setEdicionHabilitada(!txtDni.isEditable()));
        academia.ui.ResponsiveForms.adaptar(grid, 600, false);
        form.getChildren().addAll(editarDatos, grid, footForm);

        return form;
    }

    private Label crearLabelForm(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #475569;");
        return lbl;
    }

    // --- SECCIÓN: CONTROL DE PESO ---
    private VBox crearSeccionPeso() {
        VBox sec = new VBox(16);

        HBox headSec = new HBox(12);
        headSec.setAlignment(Pos.CENTER_LEFT);

        Label tit = new Label("Control de peso");
        tit.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");

        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);

        Button btnNuevoPeso = new Button("+ Registrar peso");
        btnNuevoPeso.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 6px; -fx-padding: 6px 14px; -fx-cursor: hand;");
        btnNuevoPeso.setOnAction(e -> abrirDialogoRegistrarPeso());

        headSec.getChildren().addAll(tit, sp, btnNuevoPeso);

        // Tarjetas resumen del peso
        academia.ui.ResponsiveRow kpis = new academia.ui.ResponsiveRow(16, 190);
        BigDecimal ult = BigDecimal.ZERO;
        ControlPeso reciente = datos.ultimaMedicion(alumno.codigo());
        if (reciente != null) {
            ult = reciente.pesoKg();
        }

        lblUltimoPeso = new Label(ult + " kg");
        lblUltimoPeso.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        VBox kpi1 = new VBox(4, new Label("ÚLTIMO REGISTRO"), lblUltimoPeso);
        ((Label) kpi1.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        kpi1.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10px; -fx-padding: 12px 16px; -fx-pref-width: 180px;");

        Label lblTotalControles = new Label(listaPesos.size() + " mediciones");
        lblTotalControles.setStyle("-fx-font-size: 22px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        VBox kpi2 = new VBox(4, new Label("TOTAL CONTROLES"), lblTotalControles);
        ((Label) kpi2.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        kpi2.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10px; -fx-padding: 12px 16px; -fx-pref-width: 180px;");

        LocalDate proxima = datos.proximaMedicion(alumno.codigo());
        Label lblProxima = new Label(proxima == null ? "—" : UIComponents.formatDate(proxima));
        lblProxima.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        VBox kpi3 = new VBox(4, new Label("PRÓXIMA MEDICIÓN"), lblProxima);
        ((Label) kpi3.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        kpi3.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10px; -fx-padding: 12px 16px; -fx-pref-width: 190px;");

        kpis.getChildren().addAll(kpi1, kpi2, kpi3);

        // Tabla de pesos
        TableView<ControlPeso> tblPeso = new TableView<>();
        tblPeso.getStyleClass().add("ritmo-table");
        tblPeso.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblPeso.setPrefHeight(200);

        TableColumn<ControlPeso, String> colFecha = new TableColumn<>("Fecha");
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fecha())));
        colFecha.setPrefWidth(140);

        TableColumn<ControlPeso, String> colKg = new TableColumn<>("Peso (kg)");
        colKg.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().pesoKg() + " kg"));
        colKg.setPrefWidth(140);

        TableColumn<ControlPeso, String> colEstado = new TableColumn<>("Variación");
        // La diferencia se calcula contra la medición anterior. Antes esta
        // columna era una constante: ponía «Estable» aunque el alumno hubiera
        // bajado cinco kilos, y el RF-07 pide justo lo contrario.
        colEstado.setCellValueFactory(c -> {
            java.math.BigDecimal delta = datos.variacionPeso(alumno.codigo(), c.getValue());
            if (delta == null) return new ReadOnlyStringWrapper("Primera medición");
            String signo = delta.signum() > 0 ? "+" : delta.signum() < 0 ? "\u2212" : "";
            return new ReadOnlyStringWrapper(signo + delta.abs().setScale(2,
                    java.math.RoundingMode.HALF_UP) + " kg");
        });
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label l = new Label(item);
                String fondo = item.startsWith("+") ? "#fef3c7"
                        : item.startsWith("\u2212") ? "#dbeafe" : "#f1f5f9";
                String letra = item.startsWith("+") ? "#b45309"
                        : item.startsWith("\u2212") ? "#1d4ed8" : "#475569";
                l.setStyle("-fx-background-color: " + fondo + "; -fx-text-fill: " + letra
                        + "; -fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 2px 8px;"
                        + " -fx-background-radius: 9999px;");
                setGraphic(l);
            }
        });

        tblPeso.getColumns().addAll(colFecha, colKg, colEstado);
        tblPeso.setItems(listaPesos);

        sec.getChildren().addAll(headSec, kpis, tblPeso);
        return sec;
    }

    // --- SECCIÓN: ASISTENCIAS ---
    private VBox crearSeccionAsistencias() {
        VBox sec = new VBox(16);

        Label tit = new Label("Asistencias del mes");
        tit.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");

        // KPI Asistencias
        long asistio = listaAsistencias.stream().filter(a -> a.estado() != null && a.estado().startsWith("Asistió")).count();
        long falto = listaAsistencias.stream().filter(a -> a.estado() != null && a.estado().equalsIgnoreCase("Faltó")).count();

        academia.ui.ResponsiveRow kpis = new academia.ui.ResponsiveRow(16, 190);
        lblAsistioCount = new Label(asistio + " clases");
        lblAsistioCount.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #16a34a;");
        VBox k1 = new VBox(4, new Label("ASISTIDAS"), lblAsistioCount);
        ((Label) k1.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        k1.setStyle("-fx-background-color: #f0fdf4; -fx-border-color: #bbf7d0; -fx-border-radius: 10px; -fx-padding: 12px 16px; -fx-pref-width: 160px;");

        lblFaltoCount = new Label(falto + " faltas");
        lblFaltoCount.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #dc2626;");
        VBox k2 = new VBox(4, new Label("FALTAS"), lblFaltoCount);
        ((Label) k2.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        k2.setStyle("-fx-background-color: #fef2f2; -fx-border-color: #fecaca; -fx-border-radius: 10px; -fx-padding: 12px 16px; -fx-pref-width: 160px;");

        kpis.getChildren().addAll(k1, k2);

        // Tabla asistencias
        TableView<AsistenciaHistorial> tblAsist = new TableView<>();
        tblAsist.getStyleClass().add("ritmo-table");
        tblAsist.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblAsist.setPrefHeight(200);

        TableColumn<AsistenciaHistorial, String> colFecha = new TableColumn<>("Fecha");
        colFecha.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fecha())));
        colFecha.setPrefWidth(120);

        TableColumn<AsistenciaHistorial, String> colClase = new TableColumn<>("Clase");
        colClase.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().disciplina()));
        colClase.setPrefWidth(180);

        TableColumn<AsistenciaHistorial, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        colEstado.setPrefWidth(110);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label b = new Label(item);
                    if (item.startsWith("Asistió") || "Presente".equalsIgnoreCase(item)) {
                        b.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-font-size: 10px; -fx-font-weight: 700; -fx-padding: 2px 8px; -fx-background-radius: 9999px;");
                    } else {
                        b.setStyle("-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-size: 10px; -fx-font-weight: 700; -fx-padding: 2px 8px; -fx-background-radius: 9999px;");
                    }
                    setGraphic(b);
                }
            }
        });

        tblAsist.getColumns().addAll(colFecha, colClase, colEstado);
        tblAsist.setItems(listaAsistencias);

        sec.getChildren().addAll(tit, kpis, tblAsist);
        return sec;
    }

    // --- SECCIÓN: PAGOS ---
    private VBox crearSeccionPagos() {
        VBox sec = new VBox(16);

        // Consultar matrícula vigente
        Matricula matActual = datos.getMatriculas().stream()
                .filter(m -> m.codigo().equals(alumno.codigo()))
                .findFirst()
                .orElse(null);

        BigDecimal saldoPend = matActual != null && matActual.saldoPendiente() != null ? matActual.saldoPendiente() : BigDecimal.ZERO;
        BigDecimal precioTot = matActual != null && matActual.precioTotal() != null ? matActual.precioTotal() : BigDecimal.ZERO;
        String planNom = matActual != null && matActual.planDetalle() != null ? matActual.planDetalle() : "Sin plan";

        // Tarjeta resumen del estado de cuenta
        academia.ui.ResponsiveRow cardCuenta = new academia.ui.ResponsiveRow(20, 240);
        cardCuenta.setAlignment(Pos.CENTER_LEFT);
        cardCuenta.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 12px; -fx-background-radius: 12px; -fx-padding: 16px 20px;");

        VBox c1 = new VBox(2, new Label("PLAN ASIGNADO"), new Label(planNom));
        ((Label) c1.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        ((Label) c1.getChildren().get(1)).setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        VBox c2 = new VBox(2, new Label("COSTO TOTAL"), new Label(UIComponents.formatMoney(precioTot)));
        ((Label) c2.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        ((Label) c2.getChildren().get(1)).setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        VBox c3 = new VBox(2, new Label("SALDO PENDIENTE"), new Label(UIComponents.formatMoney(saldoPend)));
        ((Label) c3.getChildren().get(0)).setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        ((Label) c3.getChildren().get(1)).setStyle("-fx-font-size: 14px; -fx-font-weight: 800; -fx-text-fill: " + (saldoPend.compareTo(BigDecimal.ZERO) > 0 ? "#d97706;" : "#16a34a;"));

        Region spCuenta = new Region();
        HBox.setHgrow(spCuenta, Priority.ALWAYS);

        Button btnCobrar = new Button("+ Registrar pago / Cobrar", Iconos.of("plus", 14, "white"));
        btnCobrar.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 8px 16px; -fx-cursor: hand;");
        btnCobrar.setOnAction(e -> abrirDialogoRegistrarCobro(saldoPend, planNom));

        cardCuenta.getChildren().addAll(c1, c2, c3, spCuenta, btnCobrar);

        HBox headSec = new HBox(12);
        headSec.setAlignment(Pos.CENTER_LEFT);

        Label tit = new Label("Historial de pagos y cuotas");
        tit.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");

        headSec.getChildren().add(tit);

        TableView<Pago> tblPagos = new TableView<>();
        tblPagos.getStyleClass().add("ritmo-table");
        tblPagos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblPagos.setPrefHeight(240);

        TableColumn<Pago, String> colFec = new TableColumn<>("Fecha");
        colFec.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fecha())));
        colFec.setPrefWidth(100);

        TableColumn<Pago, String> colCon = new TableColumn<>("Concepto");
        colCon.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().concepto()));
        colCon.setPrefWidth(180);

        TableColumn<Pago, String> colMet = new TableColumn<>("Método");
        colMet.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().metodo()));
        colMet.setPrefWidth(100);
        colMet.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    if ("Yape".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #7e22ce;");
                    } else {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #059669;");
                    }
                }
            }
        });

        TableColumn<Pago, String> colMon = new TableColumn<>("Monto");
        colMon.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatMoney(c.getValue().monto())));
        colMon.setPrefWidth(110);
        colMon.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });

        TableColumn<Pago, String> colEst = new TableColumn<>("Estado");
        colEst.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        colEst.setPrefWidth(110);
        colEst.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(UIComponents.statusBadge(item));
                }
            }
        });

        Label phPagos = new Label("No hay pagos registrados para este alumno.");
        phPagos.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px; -fx-padding: 24px;");
        tblPagos.setPlaceholder(phPagos);

        tblPagos.getColumns().addAll(colFec, colCon, colMet, colMon, colEst);
        tblPagos.setItems(listaPagos);

        sec.getChildren().addAll(cardCuenta, headSec, tblPagos);
        return sec;
    }

    private void abrirDialogoRegistrarCobro(BigDecimal saldoPend, String planNom) {
        Dialog<ButtonType> dlg = new Dialog<>();
        dlg.setTitle("Registrar cobro");
        dlg.setHeaderText("Registrar pago para " + alumno.getNombreCompleto());

        ButtonType btnOk = new ButtonType("Generar nota de venta y cobrar", ButtonBar.ButtonData.OK_DONE);
        dlg.getDialogPane().getButtonTypes().addAll(btnOk, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        content.setPrefWidth(380);

        TextField txtConceptoCobro = new TextField("Mensualidad - " + planNom);
        TextField txtMontoCobro = new TextField(saldoPend.compareTo(BigDecimal.ZERO) > 0 ? saldoPend.toPlainString() : "80.00");
        txtMontoCobro.setStyle("-fx-font-size: 14px; -fx-font-weight: 800;");

        ToggleGroup tgMet = new ToggleGroup();
        RadioButton rbYape = new RadioButton("Yape");
        rbYape.setToggleGroup(tgMet);
        rbYape.setSelected(true);
        RadioButton rbEfe = new RadioButton("Efectivo");
        rbEfe.setToggleGroup(tgMet);
        HBox metBox = new HBox(16, rbYape, rbEfe);

        content.getChildren().addAll(
                new Label("Concepto de pago:"), txtConceptoCobro,
                new Label("Monto a cobrar (S/):"), txtMontoCobro,
                new Label("Método de pago:"), metBox, new YapeQrPane(rbYape)
        );
        dlg.getDialogPane().setContent(content);

        Optional<ButtonType> res = dlg.showAndWait();
        if (res.isPresent() && res.get() == btnOk) {
            BigDecimal monto;
            try {
                monto = new BigDecimal(txtMontoCobro.getText().trim());
                if (monto.compareTo(BigDecimal.ZERO) <= 0) throw new NumberFormatException();
            } catch (Exception ex) {
                new Alert(Alert.AlertType.ERROR, "Monto inválido.").showAndWait();
                return;
            }

            String metodo = rbYape.isSelected() ? "Yape" : "Efectivo";
            String nroBoleta = datos.generarSiguienteBoleta();
            Pago p = new Pago(
                    alumno.codigo(),
                    alumno.getNombreCompleto(),
                    txtConceptoCobro.getText().trim(),
                    metodo,
                    nroBoleta,
                    monto,
                    "Pagado",
                    LocalDate.now()
            );

            // El aviso de exito va DESPUES de que el pago se haya guardado: antes
            // se mostraba siempre, incluso cuando el pago no llegaba a la base.
            try {
                datos.registrarPago(p);
            } catch (RuntimeException error) {
                new Alert(Alert.AlertType.ERROR,
                        "No se pudo registrar el pago. " + error.getMessage()).showAndWait();
                return;
            }

            // Refrescar vista
            activarTab("Pagos");
            new Alert(Alert.AlertType.INFORMATION, "Pago registrado con la nota de venta " + nroBoleta + ".").showAndWait();
        }
    }

    private void setEdicionHabilitada(boolean habilitado) {
        txtDni.setEditable(habilitado);
        txtNombres.setEditable(habilitado);
        txtApellidos.setEditable(habilitado);
        txtTelefono.setEditable(habilitado);
        txtCorreo.setEditable(habilitado);

        btnGuardar.setDisable(!habilitado);
        btnCancelar.setDisable(!habilitado);
    }

    private void abrirDialogoRegistrarPeso() {
        Dialog<BigDecimal> dlg = new Dialog<>();
        dlg.setTitle("Registrar peso");
        dlg.setHeaderText("Registrar control de peso para " + alumno.getNombreCompleto());

        ButtonType btnOk = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        dlg.getDialogPane().getButtonTypes().addAll(btnOk, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setPadding(new Insets(20));

        DatePicker dp = new DatePicker(LocalDate.now());
        TextField txtPeso = new TextField();
        txtPeso.setPromptText("Ej. 58.4");

        content.getChildren().addAll(
                new Label("Fecha de control:"), dp,
                new Label("Peso en kg:"), txtPeso
        );
        dlg.getDialogPane().setContent(content);

        dlg.setResultConverter(btn -> {
            if (btn == btnOk) {
                try {
                    return new BigDecimal(txtPeso.getText().trim());
                } catch (Exception ex) {
                    return null;
                }
            }
            return null;
        });

        Optional<BigDecimal> res = dlg.showAndWait();
        res.ifPresent(kg -> {
            LocalDate f = dp.getValue() != null ? dp.getValue() : LocalDate.now();
            datos.registrarPeso(alumno.codigo(), new ControlPeso(f, kg));
            ControlPeso ahoraLaUltima = datos.ultimaMedicion(alumno.codigo());
            lblUltimoPeso.setText((ahoraLaUltima == null ? kg : ahoraLaUltima.pesoKg()) + " kg");
        });
    }
}
