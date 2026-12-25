package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.Instructor;
import academia.ui.service.ClaseService;
import academia.ui.service.DatosDemo;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.WeakListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class CalendarioView extends VBox {

    private final ClaseService claseService;
    private final Runnable onNuevaClase;
    private final Consumer<ClaseProgramada> onVerDetalle;

    // Contenedores principales
    private VBox vistaCalendario;
    private VBox vistaHorarios;
    private StackPane contenedorVistas;

    // Botones del header de Horarios
    private Button btnVerCalendarioHeader;
    private Button btnNuevoHorarioHeader;

    // ── Elementos del Calendario Semanal ─────────────────────────────────
    private int semanaOffset = 0;
    private Label lblRangoSemana;
    private final List<Label> encabezadosDias = new ArrayList<>();
    private ComboBox<String> cbCalDisciplinas;
    private ComboBox<String> cbCalInstructores;
    private GridPane cuadriculaCalendario;
    private final ObservableList<EventoCalendario> todosLosEventos = FXCollections.observableArrayList();

    // ── Elementos de la vista Horarios (Tabla + KPIs) ─────────────────────
    private ComboBox<String> cbSalas;
    private ComboBox<String> cbDisciplinas;
    private final ObservableList<HorarioItem> itemsHorarios = FXCollections.observableArrayList();
    private final FilteredList<HorarioItem> itemsFiltrados = new FilteredList<>(itemsHorarios, item -> true);
    private TableView<HorarioItem> tablaHorarios;
    private final ListChangeListener<ClaseProgramada> cambiosDeClases = cambio -> {
        actualizarHorarios();
        actualizarOpciones(cbDisciplinas, "Todas las disciplinas", disciplinasDisponibles());
        actualizarFiltrosCalendario();
        renderizarCuadriculaCalendario();
    };

    public CalendarioView(Runnable onNuevaClase, Consumer<ClaseProgramada> onVerDetalle) {
        this.claseService = DatosDemo.getInstancia();
        this.onNuevaClase = onNuevaClase;
        this.onVerDetalle = onVerDetalle;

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

        actualizarHorarios();
        construirVista();
        claseService.getClases().addListener(new WeakListChangeListener<>(cambiosDeClases));
    }

    private void actualizarHorarios() {
        itemsHorarios.setAll(claseService.getClases().stream().map(clase -> {
            String hora = clase.horaInicio() + " – " + clase.horaFin();
            int inicio = Integer.parseInt(clase.horaInicio().substring(0, 2));
            String turno = inicio < 12 ? "Mañana" : inicio < 18 ? "Tarde" : "Noche";
            String iniciales = java.util.Arrays.stream(clase.instructor().split("\\s+")).filter(n -> !n.isBlank()).limit(2).map(n -> n.substring(0,1)).reduce("", String::concat);
            return new HorarioItem(clase.id(), hora, turno, clase.dias(), clase.sala(), "", clase.disciplina(),
                    clase.instructor(), iniciales, clase.cupoOcupado(), clase.cupoMaximo(),
                    clase.cupoOcupado() >= clase.cupoMaximo() ? "Lleno" : "Confirmado");
        }).toList());
        actualizarEventos();
    }

    private void actualizarEventos() {
        List<EventoCalendario> eventos = new ArrayList<>();
        for (ClaseProgramada clase : claseService.getClases()) {
            String horario = clase.horaInicio() + " – " + clase.horaFin();
            clase.dias().stream().mapToInt(DatosDemo::diaSemana).filter(dia -> dia > 0).distinct()
                    .forEach(dia -> eventos.add(new EventoCalendario(
                            clase.id() + "-" + dia, clase.disciplina(), clase.instructor(),
                            horario, dia, clase.horaInicio(), "#eff6ff", "#2563eb", "#1d4ed8", "#1e3a8a", clase)));
        }
        todosLosEventos.setAll(eventos);
    }

    private List<String> disciplinasDisponibles() {
        return Stream.concat(DatosDemo.getInstance().getDisciplinasCatalogo().stream(),
                        itemsHorarios.stream().map(HorarioItem::disciplina))
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private void guardarHorario(HorarioItem item) {
        String[] horas = item.hora().split(" – ");
        claseService.guardar(new ClaseProgramada(item.id(), item.disciplina(), item.instructor(), item.dias(), horas[0], horas[1], item.cupoMaximo(), item.cupoOcupado(), item.sala()));
    }

    private void construirVista() {
        // Construcción de ambas vistas
        vistaHorarios = construirVistaHorarios();
        vistaCalendario = construirVistaCalendario();

        vistaCalendario.setVisible(false);
        vistaCalendario.setManaged(false);

        vistaHorarios.setVisible(true);
        vistaHorarios.setManaged(true);

        contenedorVistas = new StackPane(vistaHorarios, vistaCalendario);
        VBox.setVgrow(contenedorVistas, Priority.ALWAYS);

        getChildren().add(contenedorVistas);
    }

    private void cambiarModo(boolean aCalendario) {
        if (aCalendario) {
            vistaHorarios.setVisible(false);
            vistaHorarios.setManaged(false);
            vistaCalendario.setVisible(true);
            vistaCalendario.setManaged(true);
        } else {
            vistaCalendario.setVisible(false);
            vistaCalendario.setManaged(false);
            vistaHorarios.setVisible(true);
            vistaHorarios.setManaged(true);
        }
    }

    public void mostrarHorariosTrasGuardar() {
        cbSalas.setValue("Todas las salas");
        cbDisciplinas.setValue("Todas las disciplinas");
        aplicarFiltros();
        cambiarModo(false);
    }

    // ══════════════════════════════════════════════════════════════════════
    //  VISTA CALENDARIO: Exacto a media_1794841458554_9d6eb2a1.png
    // ══════════════════════════════════════════════════════════════════════
    private VBox construirVistaCalendario() {
        VBox root = new VBox(20);
        VBox.setVgrow(root, Priority.ALWAYS);

        // ── 1. Cabecera con controles ─────────────────────────────────────
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        // Título "Calendario"
        Label lblTitulo = new Label("Calendario");
        lblTitulo.setStyle("-fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        // Rango de la semana con flechas
        HBox weekBox = new HBox(0);
        weekBox.setAlignment(Pos.CENTER);
        weekBox.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 4, 0, 0, 1);");

        Button btnSemanaAnt = new Button("", Iconos.of("chevron_left", 16, "#475569"));
        btnSemanaAnt.setStyle("-fx-background-color: transparent; -fx-padding: 7px 10px; -fx-cursor: hand; " +
                "-fx-border-color: transparent #e2e8f0 transparent transparent;");
        btnSemanaAnt.setOnAction(e -> {
            semanaOffset--;
            actualizarRangoSemana();
        });

        lblRangoSemana = new Label();
        lblRangoSemana.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #1e293b; -fx-padding: 0 14px;");

        Button btnSemanaSig = new Button("", Iconos.of("chevron_right", 16, "#475569"));
        btnSemanaSig.setStyle("-fx-background-color: transparent; -fx-padding: 7px 10px; -fx-cursor: hand; " +
                "-fx-border-color: transparent transparent transparent #e2e8f0;");
        btnSemanaSig.setOnAction(e -> {
            semanaOffset++;
            actualizarRangoSemana();
        });

        weekBox.getChildren().addAll(btnSemanaAnt, lblRangoSemana, btnSemanaSig);

        // Botón "Hoy"
        Button btnHoy = new Button("Hoy");
        btnHoy.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-padding: 7px 14px; -fx-font-size: 12px; -fx-font-weight: 600; " +
                "-fx-text-fill: #334155; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 4, 0, 0, 1);");
        btnHoy.setOnAction(e -> {
            semanaOffset = 0;
            actualizarRangoSemana();
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Filtro Disciplina
        cbCalDisciplinas = new ComboBox<>();
        cbCalDisciplinas.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #334155; " +
                "-fx-padding: 4px 8px; -fx-cursor: hand;");

        // Filtro Instructor
        cbCalInstructores = new ComboBox<>();
        cbCalInstructores.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #334155; " +
                "-fx-padding: 4px 8px; -fx-cursor: hand;");
        actualizarFiltrosCalendario();
        cbCalDisciplinas.setOnAction(e -> renderizarCuadriculaCalendario());
        cbCalInstructores.setOnAction(e -> renderizarCuadriculaCalendario());

        // Botón "Ver tabla de horarios"
        Button btnVerHorariosTabla = new Button("Ver tabla de horarios", Iconos.of("schedule", 16, "#475569"));
        btnVerHorariosTabla.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #334155; " +
                "-fx-padding: 7px 14px; -fx-cursor: hand; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 4, 0, 0, 1);");
        btnVerHorariosTabla.setOnAction(e -> cambiarModo(false));

        // Botón "+ Nueva clase"
        Button btnNuevaClase = new Button("Nueva clase", Iconos.of("add", 16, "white"));
        btnNuevaClase.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 12px; " +
                "-fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 6, 0, 0, 2);");
        btnNuevaClase.setOnAction(e -> {
            if (onNuevaClase != null) onNuevaClase.run();
        });

        cabecera.getChildren().addAll(lblTitulo, weekBox, btnHoy, spacer, cbCalDisciplinas, cbCalInstructores, btnVerHorariosTabla, btnNuevaClase);

        cuadriculaCalendario = new GridPane();
        cuadriculaCalendario.setMinWidth(920);
        cuadriculaCalendario.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 14px; -fx-background-radius: 14px;");

        for (int columna = 0; columna <= 7; columna++) {
            ColumnConstraints ancho = new ColumnConstraints();
            ancho.setPercentWidth(columna == 0 ? 7 : 93.0 / 7);
            cuadriculaCalendario.getColumnConstraints().add(ancho);

            Label titulo = new Label(columna == 0 ? "HORA" : "");
            titulo.setAlignment(Pos.CENTER);
            titulo.setMaxWidth(Double.MAX_VALUE);
            titulo.setMinHeight(44);
            titulo.setStyle("-fx-background-color: #e0f2fe; -fx-font-size: 11px; " +
                    "-fx-font-weight: 700; -fx-text-fill: #0369a1; " +
                    "-fx-border-color: transparent #bae6fd #bae6fd transparent; -fx-border-width: 0 1 1 0;");
            cuadriculaCalendario.add(titulo, columna, 0);
            if (columna > 0) encabezadosDias.add(titulo);
        }
        actualizarRangoSemana();

        ScrollPane desplazamiento = new ScrollPane(cuadriculaCalendario);
        desplazamiento.setFitToWidth(true);
        desplazamiento.setMinWidth(0);
        desplazamiento.setPrefHeight(500);
        root.getChildren().addAll(cabecera, desplazamiento);
        return root;
    }

    private void actualizarFiltrosCalendario() {
        actualizarOpciones(cbCalDisciplinas, "Todas las disciplinas",
                todosLosEventos.stream().map(EventoCalendario::disciplina).distinct().sorted().toList());
        actualizarOpciones(cbCalInstructores, "Todos los instructores",
                todosLosEventos.stream().map(EventoCalendario::instructor).distinct().sorted().toList());
    }

    private void actualizarOpciones(ComboBox<String> filtro, String opcionGeneral, List<String> opciones) {
        String seleccion = filtro.getValue();
        filtro.getItems().setAll(opcionGeneral);
        filtro.getItems().addAll(opciones);
        filtro.setValue(filtro.getItems().contains(seleccion) ? seleccion : opcionGeneral);
    }

    private void renderizarCuadriculaCalendario() {
        cuadriculaCalendario.getChildren().removeIf(nodo -> GridPane.getRowIndex(nodo) > 0);

        String disciplina = cbCalDisciplinas.getValue();
        String instructor = cbCalInstructores.getValue();
        List<EventoCalendario> visibles = todosLosEventos.stream()
                .filter(evento -> disciplina == null || "Todas las disciplinas".equals(disciplina)
                        || evento.disciplina().equalsIgnoreCase(disciplina))
                .filter(evento -> instructor == null || "Todos los instructores".equals(instructor)
                        || evento.instructor().equalsIgnoreCase(instructor))
                .toList();
        List<String> horas = visibles.stream().map(EventoCalendario::horaFila).distinct().sorted().toList();
        int diaHoy = semanaOffset == 0 ? java.time.LocalDate.now().getDayOfWeek().getValue() : 0;

        for (int indice = 0; indice < horas.size(); indice++) {
            int fila = indice + 1;
            String hora = horas.get(indice);
            Label etiquetaHora = new Label(hora);
            etiquetaHora.setAlignment(Pos.CENTER);
            etiquetaHora.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            etiquetaHora.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #94a3b8; " +
                    "-fx-border-color: transparent #f1f5f9 #f1f5f9 transparent; -fx-border-width: 0 1 1 0;");
            cuadriculaCalendario.add(etiquetaHora, 0, fila);

            for (int dia = 1; dia <= 7; dia++) {
                VBox celda = new VBox(5);
                celda.setPadding(new Insets(5));
                celda.setMinHeight(82);
                String fondo = dia == diaHoy ? "-fx-background-color: rgba(224, 242, 254, 0.22); " : "";
                celda.setStyle(fondo + "-fx-border-color: transparent #f1f5f9 #f1f5f9 transparent; " +
                        "-fx-border-width: 0 1 1 0;");

                for (EventoCalendario evento : visibles) {
                    if (evento.dia() == dia && evento.horaFila().equals(hora)) {
                        celda.getChildren().add(crearNodoTarjetaClase(evento));
                    }
                }
                cuadriculaCalendario.add(celda, dia, fila);
            }
        }
    }

    private Node crearNodoTarjetaClase(EventoCalendario ev) {
        VBox card = new VBox(2);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(7, 10, 7, 10));
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMaxHeight(Double.MAX_VALUE);
        VBox.setVgrow(card, Priority.ALWAYS);

        String estiloBase = String.format(
            "-fx-background-color: %s; " +
            "-fx-border-color: transparent transparent transparent %s; " +
            "-fx-border-width: 0 0 0 4px; " +
            "-fx-background-radius: 8px; " +
            "-fx-border-radius: 2px; " +
            "-fx-cursor: hand;",
            ev.bgColor(), ev.borderColor()
        );
        card.setStyle(estiloBase);

        Label lblTit = new Label(ev.disciplina());
        lblTit.setStyle(String.format("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: %s;", ev.textColor()));

        Label lblSub = new Label(ev.instructor());
        lblSub.setStyle(String.format("-fx-font-size: 11px; -fx-font-weight: 500; -fx-text-fill: %s;", ev.subTextColor()));

        Label lblTime = new Label(ev.horario());
        lblTime.setStyle("-fx-font-size: 10px; -fx-font-weight: 500; -fx-text-fill: #64748b;");

        card.getChildren().addAll(lblTit, lblSub, lblTime);

        // Hover effect dinámico
        card.setOnMouseEntered(e -> {
            card.setStyle(estiloBase + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.12), 6, 0, 0, 2);");
        });
        card.setOnMouseExited(e -> {
            card.setStyle(estiloBase);
        });

        // Click: abrir detalle de clase
        card.setOnMouseClicked(e -> {
            if (onVerDetalle != null && ev.claseProgramada() != null) {
                onVerDetalle.accept(ev.claseProgramada());
            }
        });

        return card;
    }

    private void actualizarRangoSemana() {
        java.time.LocalDate lunes = java.time.LocalDate.now().with(java.time.DayOfWeek.MONDAY).plusWeeks(semanaOffset);
        var formato = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy", java.util.Locale.forLanguageTag("es-PE"));
        lblRangoSemana.setText(lunes.format(formato) + " – " + lunes.plusDays(6).format(formato));
        for (int i = 0; i < encabezadosDias.size(); i++) encabezadosDias.get(i).setText(lunes.plusDays(i).format(java.time.format.DateTimeFormatter.ofPattern("EEE dd", java.util.Locale.forLanguageTag("es-PE"))));
        renderizarCuadriculaCalendario();
    }

    // ══════════════════════════════════════════════════════════════════════
    //  VISTA HORARIOS (IMAGEN 1): Header + KPIs + Filtros + Tabla Distribución
    // ══════════════════════════════════════════════════════════════════════
    private VBox construirVistaHorarios() {
        VBox root = new VBox(20);
        VBox.setVgrow(root, Priority.ALWAYS);

        // ── Header: Título "Horarios" + Botones "Ver calendario" y "+ Nuevo horario" ──
        academia.ui.ResponsiveToolbar topHeader = new academia.ui.ResponsiveToolbar(16);
        topHeader.setAlignment(Pos.CENTER_LEFT);

        VBox headerText = new VBox(2);
        Label lblT = new Label("Horarios");
        lblT.setStyle("-fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        Label lblS = new Label("Planificación semanal por salas, turnos e instructores");
        lblS.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        headerText.getChildren().addAll(lblT, lblS);

        Region spacerTop = new Region();
        HBox.setHgrow(spacerTop, Priority.ALWAYS);

        btnVerCalendarioHeader = new Button("Ver calendario", Iconos.of("calendar_month", 16, "#475569"));
        btnVerCalendarioHeader.setStyle(
                "-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; " +
                "-fx-background-radius: 8px; -fx-padding: 8px 16px; -fx-font-size: 12px; " +
                "-fx-font-weight: 600; -fx-text-fill: #334155; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 4, 0, 0, 1);"
        );
        btnVerCalendarioHeader.setOnAction(e -> cambiarModo(true));

        btnNuevoHorarioHeader = new Button("Nuevo horario", Iconos.of("add", 16, "white"));
        btnNuevoHorarioHeader.setStyle(
                "-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-size: 12px; " +
                "-fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 6, 0, 0, 2);"
        );
        btnNuevoHorarioHeader.setOnAction(e -> {
            if (onNuevaClase != null) onNuevaClase.run();
        });

        topHeader.getChildren().addAll(headerText, spacerTop, btnVerCalendarioHeader, btnNuevoHorarioHeader);

        // ── 1. 4 Tarjetas Resumen (KPIs) ──────────────────────────────────
        academia.ui.ResponsiveRow kpiRow = new academia.ui.ResponsiveRow(16, 220);
        kpiRow.setAlignment(Pos.CENTER);

        HBox c1 = crearKpiCard("clock", "#3b82f6", "#eff6ff", "Turnos semanales",
                Bindings.size(todosLosEventos).asString(), "Programados", "#16a34a");
        HBox c2 = crearKpiCard("door", "#22c55e", "#f0fdf4", "Salas",
                Bindings.size(DatosDemo.getInstance().getSalas()).asString(), "Salas registradas", "#64748b");
        HBox c3 = crearKpiCard("speedometer", "#f59e0b", "#fffbeb", "Alumnos inscritos",
                Bindings.createStringBinding(() -> Long.toString(itemsHorarios.stream()
                        .mapToLong(HorarioItem::cupoOcupado).sum()), itemsHorarios), "Según clases registradas", "#d97706");
        HBox c4 = crearKpiCard("whistle", "#a855f7", "#faf5ff", "Instructores en turno",
                Bindings.createStringBinding(() -> Long.toString(itemsHorarios.stream()
                        .map(HorarioItem::instructor).distinct().count()), itemsHorarios), "Asignados", "#7e22ce");

        HBox.setHgrow(c1, Priority.ALWAYS);
        HBox.setHgrow(c2, Priority.ALWAYS);
        HBox.setHgrow(c3, Priority.ALWAYS);
        HBox.setHgrow(c4, Priority.ALWAYS);

        kpiRow.getChildren().addAll(c1, c2, c3, c4);

        // ── 2. Card de Filtros ────────────────────────────────────────────
        VBox cardFiltros = new VBox(14);
        cardFiltros.getStyleClass().add("card");
        cardFiltros.setPadding(new Insets(16, 20, 16, 20));

        academia.ui.ResponsiveToolbar filaDropdowns = new academia.ui.ResponsiveToolbar(12);
        filaDropdowns.setAlignment(Pos.CENTER_LEFT);

        cbSalas = new ComboBox<>();
        cbSalas.getItems().add("Todas las salas");
        cbSalas.getItems().addAll(DatosDemo.getInstance().getSalas().stream().map(academia.ui.model.Models.Sala::etiqueta).toList());
        cbSalas.setValue("Todas las salas");
        cbSalas.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 3px 6px;");
        cbSalas.setOnAction(e -> aplicarFiltros());

        cbDisciplinas = new ComboBox<>();
        cbDisciplinas.getItems().add("Todas las disciplinas");
        cbDisciplinas.getItems().addAll(disciplinasDisponibles());
        cbDisciplinas.setValue("Todas las disciplinas");
        cbDisciplinas.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 3px 6px;");
        cbDisciplinas.setOnAction(e -> aplicarFiltros());

        Button btnExportar = new Button("Exportar", Iconos.of("export", 15, "#475569"));
        btnExportar.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 14px; " +
                "-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #475569; -fx-cursor: hand;");

        Button nuevaSala = new Button("+ Nueva sala");
        nuevaSala.getStyleClass().add("btn-secondary");
        nuevaSala.setOnAction(e -> NuevaSalaDialog.mostrar(getScene().getWindow()).ifPresent(sala -> {
            cbSalas.getItems().add(sala.etiqueta());
            cbSalas.setValue(sala.etiqueta());
        }));
        Button gestionarSalas = new Button("Gestionar salas");
        gestionarSalas.getStyleClass().add("btn-secondary");
        gestionarSalas.setOnAction(e -> {
            GestionarSalasDialog.mostrar(getScene().getWindow(),
                    DatosDemo.getInstance().getSalas(), claseService.getClases(),
                    DatosDemo.getInstance()::eliminarSala);
            String seleccion = cbSalas.getValue();
            cbSalas.getItems().setAll("Todas las salas");
            cbSalas.getItems().addAll(DatosDemo.getInstance().getSalas().stream()
                    .map(academia.ui.model.Models.Sala::etiqueta).toList());
            cbSalas.setValue(cbSalas.getItems().contains(seleccion) ? seleccion : "Todas las salas");
            aplicarFiltros();
        });
        filaDropdowns.getChildren().addAll(cbSalas, nuevaSala, gestionarSalas, cbDisciplinas, btnExportar);
        cardFiltros.getChildren().add(filaDropdowns);

        // ── 3. Card de Tabla "Distribución semanal de horarios" ───────────
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        // Header de tabla
        HBox tableHeader = new HBox(8);
        tableHeader.setAlignment(Pos.CENTER_LEFT);
        tableHeader.setPadding(new Insets(16, 20, 16, 20));
        tableHeader.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label lblDistribucion = new Label("Distribución semanal de horarios");
        lblDistribucion.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");

        Label badgeActivo = new Label("Activo");
        badgeActivo.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; -fx-font-size: 10px; " +
                "-fx-font-weight: 700; -fx-background-radius: 9999px; -fx-padding: 2px 8px;");

        Region spTH = new Region();
        HBox.setHgrow(spTH, Priority.ALWAYS);

        // El aviso se calcula. Antes era un texto fijo que siempre decia que no
        // habia solapamiento, lo comprobara o no: un cartel que miente es peor
        // que no tener cartel.
        long chocan = solapamientos();
        Label lblSolapamiento = new Label(chocan == 0
                ? "\u25cf  Salas sin solapamiento"
                : "\u25cf  " + chocan + (chocan == 1 ? " solapamiento de sala" : " solapamientos de sala"));
        lblSolapamiento.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: "
                + (chocan == 0 ? "#16a34a" : "#dc2626") + ";");

        tableHeader.getChildren().addAll(lblDistribucion, badgeActivo, spTH, lblSolapamiento);

        // TableView
        tablaHorarios = new TableView<>();
        tablaHorarios.getStyleClass().add("ritmo-table");
        tablaHorarios.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tablaHorarios, Priority.ALWAYS);

        // Col 1: TURNO / HORA
        TableColumn<HorarioItem, HorarioItem> colTurno = new TableColumn<>("TURNO /\nHORA");
        colTurno.setPrefWidth(120);
        colTurno.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colTurno.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                VBox box = new VBox(2);
                box.setAlignment(Pos.CENTER_LEFT);
                Label lblHora = new Label(item.hora());
                lblHora.setStyle("-fx-font-weight: 700; -fx-font-size: 13px; -fx-text-fill: #0f172a;");
                Label lblTurno = new Label(item.turno());
                lblTurno.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                box.getChildren().addAll(lblHora, lblTurno);
                setGraphic(box);
            }
        });

        // Col 2: DÍAS
        TableColumn<HorarioItem, List<String>> colDias = new TableColumn<>("DÍAS");
        colDias.setPrefWidth(110);
        colDias.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().dias()));
        colDias.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(List<String> dias, boolean empty) {
                super.updateItem(dias, empty);
                if (empty || dias == null) { setGraphic(null); return; }
                HBox box = new HBox(4);
                box.setAlignment(Pos.CENTER_LEFT);
                for (String d : dias) {
                    Label p = new Label(d);
                    p.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #2563eb; " +
                            "-fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 6px; " +
                            "-fx-min-width: 22px; -fx-min-height: 22px; -fx-alignment: center;");
                    box.getChildren().add(p);
                }
                setGraphic(box);
            }
        });

        // Col 3: SALA
        TableColumn<HorarioItem, HorarioItem> colSala = new TableColumn<>("SALA");
        colSala.setPrefWidth(140);
        colSala.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colSala.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                HBox box = new HBox(6);
                box.setAlignment(Pos.CENTER_LEFT);
                Label icon = new Label("", Iconos.of("door", 16, "#94a3b8"));
                VBox textCol = new VBox(1);
                Label lblSala = new Label(item.sala());
                lblSala.setStyle("-fx-font-weight: 600; -fx-font-size: 13px; -fx-text-fill: #334155;");
                Label lblDet = new Label(item.salaDetalle());
                lblDet.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                textCol.getChildren().addAll(lblSala, lblDet);
                box.getChildren().addAll(icon, textCol);
                setGraphic(box);
            }
        });

        // Col 4: DISCIPLINA
        TableColumn<HorarioItem, String> colDisc = new TableColumn<>("DISCIPLINA");
        colDisc.setPrefWidth(150);
        colDisc.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().disciplina()));
        colDisc.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String d, boolean empty) {
                super.updateItem(d, empty);
                if (empty || d == null) { setGraphic(null); return; }
                Label chip = new Label(d);
                chip.setStyle(String.format(
                    "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 11px; " +
                    "-fx-font-weight: 700; -fx-background-radius: 9999px; -fx-padding: 3px 10px;",
                    UIComponents.getBgColorDisciplina(d), UIComponents.getColorDisciplina(d)));
                setGraphic(chip);
            }
        });

        // Col 5: INSTRUCTOR
        TableColumn<HorarioItem, HorarioItem> colInst = new TableColumn<>("INSTRUCTOR");
        colInst.setPrefWidth(170);
        colInst.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colInst.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                HBox box = new HBox(8);
                box.setAlignment(Pos.CENTER_LEFT);
                String[] col = avatarColor(item.instructorIniciales());
                Label avatar = new Label(item.instructorIniciales());
                avatar.setStyle(String.format(
                    "-fx-background-color: %s; -fx-text-fill: %s; -fx-font-size: 10px; " +
                    "-fx-font-weight: 700; -fx-background-radius: 9999px; " +
                    "-fx-min-width: 26px; -fx-min-height: 26px; -fx-alignment: center;", col[0], col[1]));
                Label nombre = new Label(item.instructor());
                nombre.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #334155;");
                box.getChildren().addAll(avatar, nombre);
                setGraphic(box);
            }
        });

        // Col 6: CUPOS
        TableColumn<HorarioItem, HorarioItem> colCupos = new TableColumn<>("CUPOS");
        colCupos.setPrefWidth(90);
        colCupos.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colCupos.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                Label l = new Label(item.cupoOcupado() + "/" + item.cupoMaximo());
                l.setStyle("-fx-font-weight: 700; -fx-font-size: 12px; -fx-text-fill: #334155;");
                setGraphic(l);
            }
        });

        // Col 7: ESTADO
        TableColumn<HorarioItem, String> colEstado = new TableColumn<>("ESTADO");
        colEstado.setPrefWidth(120);
        colEstado.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().estado()));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String st, boolean empty) {
                super.updateItem(st, empty);
                if (empty || st == null) { setGraphic(null); return; }
                Label badge = new Label(st);
                badge.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; " +
                        "-fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 9999px; -fx-padding: 3px 10px;");
                setGraphic(badge);
            }
        });

        // Col 8: ACCIONES
        TableColumn<HorarioItem, HorarioItem> colAcc = new TableColumn<>("ACCIONES");
        colAcc.setPrefWidth(130);
        colAcc.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colAcc.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(HorarioItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                HBox box = new HBox(8);
                box.setAlignment(Pos.CENTER_LEFT);

                Button btnEdit = new Button("", Iconos.of("edit", 15, "#2563eb"));
                btnEdit.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #bfdbfe; " +
                        "-fx-border-radius: 6px; -fx-background-radius: 6px; -fx-padding: 4px 6px; -fx-cursor: hand;");
                btnEdit.setTooltip(new Tooltip("Editar horario"));
                btnEdit.setOnAction(e -> mostrarDialogoEditar(item));

                Button btnSwap = new Button("", Iconos.of("swap", 15, "#64748b"));
                btnSwap.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; " +
                        "-fx-border-radius: 6px; -fx-background-radius: 6px; -fx-padding: 4px 6px; -fx-cursor: hand;");
                btnSwap.setTooltip(new Tooltip("Reprogramar horario"));
                btnSwap.setOnAction(e -> mostrarDialogoReprogramar(item));

                Button btnEliminar = new Button("", Iconos.of("delete", 15, "#dc2626"));
                btnEliminar.getStyleClass().add("btn-secondary");
                btnEliminar.setTooltip(new Tooltip("Eliminar horario"));
                btnEliminar.setOnAction(e -> confirmarEliminarHorario(item));
                box.getChildren().addAll(btnEdit, btnSwap, btnEliminar);
                setGraphic(box);
            }
        });

        tablaHorarios.getColumns().addAll(colTurno, colDias, colSala, colDisc, colInst, colCupos, colEstado, colAcc);
        tablaHorarios.setItems(itemsFiltrados);

        // Footer paginación
        academia.ui.ResponsiveToolbar tableFooter = new academia.ui.ResponsiveToolbar(12);
        tableFooter.setAlignment(Pos.CENTER_LEFT);
        tableFooter.setPadding(new Insets(12, 20, 12, 20));
        tableFooter.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0 transparent transparent transparent;");

        Label lblFilas = new Label("Filas por página:");
        lblFilas.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        ComboBox<Integer> cbPaginacion = new ComboBox<>(FXCollections.observableArrayList(10, 25, 50));
        cbPaginacion.setValue(10);
        cbPaginacion.setStyle("-fx-font-size: 11px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 6px;");

        Label lblConteo = new Label();
        lblConteo.textProperty().bind(Bindings.createStringBinding(() -> {
            int cantidad = itemsHorarios.size();
            return cantidad + (cantidad == 1 ? " horario registrado" : " horarios registrados");
        }, itemsHorarios));
        lblConteo.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        Region spTF = new Region();
        HBox.setHgrow(spTF, Priority.ALWAYS);

        HBox pagBtns = new HBox(4);
        pagBtns.setAlignment(Pos.CENTER);
        Label btnPrev = new Label("<");
        btnPrev.setStyle("-fx-padding: 4px 8px; -fx-text-fill: #cbd5e1; -fx-font-size: 12px;");

        Label btnP1 = new Label("1");
        btnP1.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: 700; " +
                "-fx-min-width: 24px; -fx-min-height: 24px; -fx-alignment: center; -fx-background-radius: 6px;");

        Label btnP2 = new Label("2");
        btnP2.setStyle("-fx-padding: 4px 8px; -fx-text-fill: #64748b; -fx-font-size: 12px; -fx-cursor: hand;");

        Label btnP3 = new Label("3");
        btnP3.setStyle("-fx-padding: 4px 8px; -fx-text-fill: #64748b; -fx-font-size: 12px; -fx-cursor: hand;");

        Label btnNext = new Label(">");
        btnNext.setStyle("-fx-padding: 4px 8px; -fx-text-fill: #64748b; -fx-font-size: 12px; -fx-cursor: hand;");

        pagBtns.getChildren().addAll(btnPrev, btnP1, btnP2, btnP3, btnNext);
        tableFooter.getChildren().addAll(lblFilas, cbPaginacion, lblConteo, spTF, pagBtns);

        cardTabla.getChildren().addAll(tableHeader, tablaHorarios, tableFooter);
        root.getChildren().addAll(topHeader, kpiRow, cardFiltros, cardTabla);
        return root;
    }

    private void aplicarFiltros() {
        String salaSel = cbSalas.getValue();
        String discSel = cbDisciplinas.getValue();

        itemsFiltrados.setPredicate(item -> {
            boolean matchSala = salaSel == null || "Todas las salas".equals(salaSel) || item.sala().equalsIgnoreCase(DatosDemo.getInstance().nombreSala(salaSel));
            boolean matchDisc = discSel == null || "Todas las disciplinas".equals(discSel) || item.disciplina().equalsIgnoreCase(discSel);
            return matchSala && matchDisc;
        });
        tablaHorarios.refresh();
    }

    private HBox crearKpiCard(String iconName, String iconColor, String iconBg, String labelText,
                             ObservableValue<String> valor, String subText, String subColor) {
        HBox card = new HBox(14);
        card.getStyleClass().add("card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(16, 18, 16, 18));

        StackPane iconBox = new StackPane(Iconos.of(iconName, 20, iconColor));
        iconBox.setStyle(String.format(
                "-fx-background-color: %s; -fx-background-radius: 12px; " +
                "-fx-min-width: 44px; -fx-min-height: 44px; -fx-max-width: 44px; -fx-max-height: 44px; " +
                "-fx-alignment: center;", iconBg));

        VBox textCol = new VBox(2);
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #64748b;");

        Label val = new Label();
        val.textProperty().bind(valor);
        val.setStyle("-fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        Label sub = new Label(subText);
        sub.setStyle(String.format("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: %s;", subColor));

        textCol.getChildren().addAll(lbl, val, sub);
        card.getChildren().addAll(iconBox, textCol);
        return card;
    }

    private void confirmarEliminarHorario(HorarioItem item) {
        ClaseProgramada clase = claseService.getClases().stream()
                .filter(c -> c.id().equals(item.id())).findFirst().orElse(null);
        if (clase == null) return;
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION);
        confirmar.initOwner(getScene().getWindow());
        confirmar.setTitle("Eliminar horario");
        confirmar.setHeaderText("¿Eliminar este horario semanal?");
        confirmar.setContentText(item.disciplina() + " · " + item.instructor() + "\n"
                + String.join(", ", item.dias()) + " · " + item.hora() + " · " + item.sala()
                + "\nSe quitará de Horarios y del calendario semanal.");
        ButtonType eliminar = new ButtonType("Eliminar horario", ButtonBar.ButtonData.OK_DONE);
        confirmar.getButtonTypes().setAll(ButtonType.CANCEL, eliminar);
        if (confirmar.showAndWait().orElse(ButtonType.CANCEL) != eliminar) return;
        try {
            claseService.eliminar(clase);
        } catch (RuntimeException fallo) {
            new Alert(Alert.AlertType.ERROR, "No se pudo eliminar el horario. " + fallo.getMessage()).showAndWait();
        }
    }

    private void mostrarDialogoEditar(HorarioItem item) {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Editar horario");

        VBox root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: white;");
        root.setPrefWidth(680);

        // Header
        VBox titleBox = new VBox(2);
        Label lblT = new Label("Editar horario");
        lblT.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblS = new Label("Modificar turno, sala, instructor o cupo");
        lblS.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        titleBox.getChildren().addAll(lblT, lblS);

        // ── SECCIÓN 1: ACTIVIDAD E INSTRUCTOR ─────────────────────────
        VBox sec1 = new VBox(12);
        Label lblS1 = new Label("1  ACTIVIDAD E INSTRUCTOR");
        lblS1.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af;");

        GridPane g1 = new GridPane();
        g1.setHgap(16); g1.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(50);
        g1.getColumnConstraints().addAll(c1, c2);

        ComboBox<String> cbDisc = new ComboBox<>();
        cbDisc.getItems().addAll(DatosDemo.getInstance().getDisciplinasCatalogo());
        if (item.disciplina() != null && !item.disciplina().isBlank()) {
            if (!cbDisc.getItems().contains(item.disciplina())) cbDisc.getItems().add(item.disciplina());
            cbDisc.setValue(item.disciplina());
        } else if (!cbDisc.getItems().isEmpty()) {
            cbDisc.setValue(cbDisc.getItems().get(0));
        } else {
            cbDisc.setPromptText("Seleccione o escriba disciplina...");
        }
        cbDisc.setMaxWidth(Double.MAX_VALUE);
        cbDisc.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        // Fila para escribir y agregar nueva disciplina en modal de edición
        HBox boxCrearDisc = new HBox(6);
        boxCrearDisc.setAlignment(Pos.CENTER_LEFT);
        boxCrearDisc.setVisible(false);
        boxCrearDisc.setManaged(false);

        TextField txtNuevaDisc = new TextField();
        txtNuevaDisc.setPromptText("Escribir nueva disciplina...");
        txtNuevaDisc.setStyle("-fx-font-size: 11px;");
        HBox.setHgrow(txtNuevaDisc, Priority.ALWAYS);

        Button btnAddDisc = new Button("+");
        btnAddDisc.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 6px; -fx-cursor: hand;");
        btnAddDisc.setOnAction(ev -> {
            String nd = txtNuevaDisc.getText().trim();
            if (!nd.isEmpty()) {
                if (!cbDisc.getItems().contains(nd)) cbDisc.getItems().add(0, nd);
                cbDisc.setValue(nd);
                txtNuevaDisc.clear();
                boxCrearDisc.setVisible(false);
                boxCrearDisc.setManaged(false);
            }
        });

        Label lnkNueva = new Label("⊕ Nueva disciplina");
        lnkNueva.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #2563eb; -fx-cursor: hand;");
        lnkNueva.setOnMouseClicked(ev -> {
            boolean m = !boxCrearDisc.isVisible();
            boxCrearDisc.setVisible(m);
            boxCrearDisc.setManaged(m);
            if (m) txtNuevaDisc.requestFocus();
        });

        HBox labelRow = new HBox(new Label("Disciplina *"), UIComponents.spacer(), lnkNueva);
        boxCrearDisc.getChildren().addAll(txtNuevaDisc, btnAddDisc);

        VBox fDiscModal = new VBox(4, labelRow, cbDisc, boxCrearDisc);

        ComboBox<String> cbInst = new ComboBox<>();
        var instructoresDisponibles = DatosDemo.getInstancia().getInstructores().stream().map(Instructor::nombre).toList();
        cbInst.getItems().addAll(instructoresDisponibles);
        if (item.instructor() != null && !item.instructor().isBlank() && instructoresDisponibles.contains(item.instructor())) {
            cbInst.setValue(item.instructor());
        } else if (!instructoresDisponibles.isEmpty()) {
            cbInst.setValue(instructoresDisponibles.get(0));
        } else {
            cbInst.setPromptText("Sin instructores");
        }
        cbInst.setMaxWidth(Double.MAX_VALUE);
        cbInst.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        g1.add(fDiscModal, 0, 0, 1, 2);
        g1.add(new Label("Instructor asignado *"), 1, 0);
        g1.add(cbInst, 1, 1);
        sec1.getChildren().addAll(lblS1, g1);

        // ── SECCIÓN 2: SALA Y CAPACIDAD ───────────────────────────────
        VBox sec2 = new VBox(12);
        Label lblS2 = new Label("2  SALA Y CAPACIDAD");
        lblS2.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af;");

        GridPane g2 = new GridPane();
        g2.setHgap(16); g2.setVgap(10);
        g2.getColumnConstraints().addAll(c1, c2);

        ComboBox<String> cbS = new ComboBox<>();
        cbS.getItems().addAll(DatosDemo.getInstance().getSalas().stream().map(academia.ui.model.Models.Sala::etiqueta).toList());
        String salaVal = DatosDemo.getInstance().getSalas().stream().filter(sala -> sala.nombre().equals(item.sala())).map(academia.ui.model.Models.Sala::etiqueta).findFirst().orElse(item.sala());
        cbS.setValue(salaVal);
        cbS.setMaxWidth(Double.MAX_VALUE);
        cbS.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        TextField txtCupo = new TextField(String.valueOf(item.cupoMaximo()));
        txtCupo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700;");

        g2.add(new Label("Sala de clase *"), 0, 0);
        g2.add(cbS, 0, 1);
        g2.add(new Label("Cupo límite de alumnos *"), 1, 0);
        g2.add(txtCupo, 1, 1);
        sec2.getChildren().addAll(lblS2, g2);

        // ── SECCIÓN 3: FRECUENCIA Y HORAS ─────────────────────────────
        VBox sec3 = new VBox(12);
        Label lblS3 = new Label("3  FRECUENCIA Y HORAS");
        lblS3.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af;");

        // Días de recurrencia
        HBox diasBox = new HBox(8);
        String[] diasNombres = {"L", "M", "X", "J", "V", "S", "D"};
        String[] diasLabels = {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"};
        List<ToggleButton> diasBtns = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            ToggleButton tb = new ToggleButton(diasLabels[i]);
            tb.setPrefWidth(54);
            tb.setPrefHeight(38);
            final int numeroDia = i + 1;
            boolean sel = item.dias().stream().anyMatch(d -> DatosDemo.diaSemana(d) == numeroDia);
            tb.setSelected(sel);
            tb.setStyle(tb.isSelected()
                ? "-fx-background-color: #eff6ff; -fx-border-color: #2563eb; -fx-text-fill: #2563eb; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-border-radius: 8px;"
                : "-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-text-fill: #64748b; -fx-background-radius: 8px; -fx-border-radius: 8px;");
            tb.setOnAction(ev -> {
                tb.setStyle(tb.isSelected()
                    ? "-fx-background-color: #eff6ff; -fx-border-color: #2563eb; -fx-text-fill: #2563eb; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-border-radius: 8px;"
                    : "-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-text-fill: #64748b; -fx-background-radius: 8px; -fx-border-radius: 8px;");
            });
            diasBtns.add(tb);
            diasBox.getChildren().add(tb);
        }

        GridPane g3 = new GridPane();
        g3.setHgap(16); g3.setVgap(10);
        ColumnConstraints ch1 = new ColumnConstraints(); ch1.setPercentWidth(34);
        ColumnConstraints ch2 = new ColumnConstraints(); ch2.setPercentWidth(33);
        ColumnConstraints ch3 = new ColumnConstraints(); ch3.setPercentWidth(33);
        g3.getColumnConstraints().addAll(ch1, ch2, ch3);

        ComboBox<String> cbT = new ComboBox<>();
        cbT.getItems().addAll("Mañana", "Tarde", "Noche");
        cbT.setValue(item.turno());
        cbT.setMaxWidth(Double.MAX_VALUE);
        cbT.setStyle("-fx-font-size: 12px; -fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        String[] horasSplit = item.hora().split("–");
        String horaIniStr = horasSplit.length > 0 ? horasSplit[0].trim() : "07:00";
        String horaFinStr = horasSplit.length > 1 ? horasSplit[1].trim() : "08:00";

        TextField txtIni = new TextField(horaIniStr);
        TextField txtFin = new TextField(horaFinStr);
        txtIni.setStyle("-fx-font-size: 12px; -fx-font-weight: 700;");
        txtFin.setStyle("-fx-font-size: 12px; -fx-font-weight: 700;");

        g3.add(new Label("Turno *"), 0, 0);
        g3.add(cbT, 0, 1);
        g3.add(new Label("Hora inicio *"), 1, 0);
        g3.add(txtIni, 1, 1);
        g3.add(new Label("Hora fin *"), 2, 0);
        g3.add(txtFin, 2, 1);

        sec3.getChildren().addAll(lblS3, new Label("Días de recurrencia semanal *"), diasBox, g3);

        // Footer botones
        Separator sep = new Separator();
        HBox foot = new HBox(12);
        foot.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancel = new Button("Cancelar");
        btnCancel.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 8px 18px; -fx-cursor: hand;");
        btnCancel.setOnAction(ev -> modal.close());

        Button btnSave = new Button("Guardar cambios", Iconos.of("check", 16, "white"));
        btnSave.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-padding: 8px 20px; -fx-cursor: hand;");
        btnSave.setOnAction(ev -> {
            // Tragarse lo tecleado guardaba el cupo viejo como si lo hubiera
            // aceptado: quien escribia mal se iba creyendo que lo habia cambiado.
            int cupo;
            try {
                cupo = Integer.parseInt(txtCupo.getText().trim());
            } catch (NumberFormatException noEsNumero) {
                AlertasGuardado.mostrar(modal, "No se pudo actualizar el horario",
                        new IllegalArgumentException("El cupo máximo tiene que ser un número entero. "
                                + "Se escribió «" + txtCupo.getText().trim() + "»."));
                return;
            }

            String salaCompleta = cbS.getValue();
            String nombreSala = DatosDemo.getInstance().nombreSala(salaCompleta);
            String detalleSala = "";

            List<String> nuevosDias = new ArrayList<>();
            for (int i = 0; i < diasBtns.size(); i++) {
                if (diasBtns.get(i).isSelected()) {
                    nuevosDias.add(diasNombres[i]);
                }
            }
            if (nuevosDias.isEmpty()) nuevosDias.addAll(item.dias());

            String[] partes = cbInst.getValue().split(" ");
            String inits = partes.length >= 2 ? ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase() : "CR";

            String nuevaHora = txtIni.getText().trim() + " – " + txtFin.getText().trim();

            HorarioItem actualizado = new HorarioItem(
                    item.id(),
                    nuevaHora,
                    cbT.getValue(),
                    nuevosDias,
                    nombreSala,
                    detalleSala,
                    cbDisc.getValue(),
                    cbInst.getValue(),
                    inits,
                    item.cupoOcupado(),
                    cupo,
                    item.estado()
            );

            try {
                guardarHorario(actualizado);
            } catch (RuntimeException fallo) {
                AlertasGuardado.mostrar(modal, "No se pudo actualizar el horario", fallo);
                return;
            }
            modal.close();

            Alert alert = new Alert(Alert.AlertType.INFORMATION, "Horario actualizado correctamente.");
            alert.showAndWait();
        });

        foot.getChildren().addAll(btnCancel, btnSave);
        root.getChildren().addAll(titleBox, sec1, sec2, sec3, sep, foot);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/academia/ritmo.css").toExternalForm());
        modal.setScene(scene);
        modal.showAndWait();
    }

    private void mostrarDialogoReprogramar(HorarioItem item) {
        mostrarDialogoEditar(item);
    }

    private String[] avatarColor(String iniciales) {
        return switch (iniciales) {
            case "CR" -> new String[]{"#ffedd5", "#ea580c"};
            case "VS" -> new String[]{"#ccfbf1", "#0f766e"};
            case "MR" -> new String[]{"#dcfce7", "#15803d"};
            case "LG" -> new String[]{"#f3e8ff", "#7e22ce"};
            case "EN" -> new String[]{"#fce7f3", "#be185d"};
            default   -> new String[]{"#e0f2fe", "#0284c7"};
        };
    }

    /** Record para los eventos mostrados en la cuadrícula de Calendario */
    public record EventoCalendario(
            String id,
            String disciplina,
            String instructor,
            String horario,
            int dia,
            String horaFila,
            String bgColor,
            String borderColor,
            String textColor,
            String subTextColor,
            ClaseProgramada claseProgramada
    ) {}

    /** Record para los items de la tabla Horarios */
    public record HorarioItem(
            String id,
            String hora,
            String turno,
            List<String> dias,
            String sala,
            String salaDetalle,
            String disciplina,
            String instructor,
            String instructorIniciales,
            int cupoOcupado,
            int cupoMaximo,
            String estado
    ) {}

    /** Parejas de clases que comparten sala, dia y franja horaria. */
    private long solapamientos() {
        var lista = claseService.getClases();
        long cuenta = 0;
        for (int i = 0; i < lista.size(); i++) {
            for (int j = i + 1; j < lista.size(); j++) {
                var a = lista.get(i);
                var b = lista.get(j);
                if (a.sala() == null || !a.sala().equals(b.sala())) continue;
                boolean mismoDia = a.dias().stream().anyMatch(d -> b.dias().contains(d));
                if (!mismoDia) continue;
                if (a.horaInicio().compareTo(b.horaFin()) < 0
                        && a.horaFin().compareTo(b.horaInicio()) > 0) {
                    cuenta++;
                }
            }
        }
        return cuenta;
    }
}
