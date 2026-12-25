package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.model.Models.ClaseProgramada;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public final class NuevaClaseView extends VBox {
    private final DatosDemo datos = DatosDemo.getInstance();
    private final Runnable onBack;
    private final Runnable onGuardado;

    // Campos Sección 1
    private ComboBox<String> cbDisciplina;
    private TextField txtNuevaDisciplina;
    private HBox boxNuevaDisciplina;
    private Label lnkNuevaDisc;
    private ComboBox<String> cbInstructor;

    // Campos Sección 2
    private ComboBox<String> cbSala;
    private TextField txtCupo;

    // Campos Sección 3
    private final List<DayCard> dayCards = new ArrayList<>();
    private ComboBox<String> cbTurno;
    private TextField txtInicio;
    private TextField txtFin;

    public NuevaClaseView(Runnable onBack) {
        this(onBack, onBack);
    }

    public NuevaClaseView(Runnable onBack, Runnable onGuardado) {
        this.onBack = onBack;
        this.onGuardado = onGuardado;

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
                setSpacing(24);
            }
        });

        construirVista();
    }

    private void construirVista() {
        // ── Cabecera ───────────────────────────────────────────────────────
        Button backBtn = new Button("", Iconos.of("arrow_back", 18, "#64748b"));
        backBtn.setStyle("-fx-background-color: #f1f5f9; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 10px; -fx-cursor: hand;");
        backBtn.setOnAction(e -> onBack.run());

        VBox titleBox = new VBox(2);
        Label lblTitulo = new Label("Nuevo horario");
        lblTitulo.getStyleClass().add("page-title");
        Label lblSub = new Label("Asignación periódica de turnos, sala e instructor");
        lblSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        titleBox.getChildren().addAll(lblTitulo, lblSub);

        HBox header = new HBox(14, backBtn, titleBox);
        header.setAlignment(Pos.CENTER_LEFT);

        // ── Tarjeta de Formulario Principal ───────────────────────────────
        VBox card = new VBox(28);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(32));
        card.setMaxWidth(860);

        // ── SECCIÓN 1: ACTIVIDAD E INSTRUCTOR ─────────────────────────────
        VBox sec1 = new VBox(16);
        HBox sec1Header = crearSeccionHeader("1", "ACTIVIDAD E INSTRUCTOR");

        GridPane grid1 = new GridPane();
        grid1.setHgap(20);
        grid1.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints(); c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints(); c2.setPercentWidth(50);
        grid1.getColumnConstraints().addAll(c1, c2);

        // Disciplina: editable con desplegable y con opción explícita para guardar nueva disciplina
        VBox fDisc = new VBox(6);

        HBox lDiscRow = new HBox(8);
        lDiscRow.setAlignment(Pos.CENTER_LEFT);
        Label lDisc = campoLabel("Disciplina *");
        Region spDisc = new Region();
        HBox.setHgrow(spDisc, Priority.ALWAYS);

        Button btnModalNuevaDisc = new Button("+ Nueva disciplina");
        btnModalNuevaDisc.setStyle("-fx-background-color: transparent; -fx-text-fill: #2563eb; -fx-font-weight: 700; -fx-font-size: 11px; -fx-cursor: hand; -fx-padding: 0;");
        lDiscRow.getChildren().addAll(lDisc, spDisc, btnModalNuevaDisc);

        cbDisciplina = new ComboBox<>();
        cbDisciplina.setItems(datos.getDisciplinasCatalogo());
        cbDisciplina.setEditable(true);
        cbDisciplina.setValue(null);
        cbDisciplina.setPromptText("Seleccione o escriba disciplina...");
        cbDisciplina.setMaxWidth(Double.MAX_VALUE);
        cbDisciplina.setStyle("-fx-font-size: 13px; -fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px;");

        if (cbDisciplina.getEditor() != null) {
            cbDisciplina.getEditor().setPromptText("Seleccione o escriba disciplina (Ej. Salsa, Zumba, Pilates)...");
            cbDisciplina.getEditor().setStyle("-fx-font-size: 13px; -fx-text-fill: #0f172a; -fx-padding: 6px 10px;");
            cbDisciplina.getEditor().setOnAction(e -> guardarNuevaDisciplina());
        }

        btnModalNuevaDisc.setOnAction(e -> {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Nueva disciplina");
            dialog.setHeaderText("Registrar nueva disciplina en la academia");
            dialog.setContentText("Nombre de la disciplina:");
            dialog.showAndWait().ifPresent(nueva -> {
                if (!nueva.isBlank()) {
                    String lim = nueva.trim();
                    datos.agregarDisciplina(lim);
                    if (!cbDisciplina.getItems().contains(lim)) {
                        cbDisciplina.getItems().add(lim);
                    }
                    cbDisciplina.setValue(lim);
                    Alert a = new Alert(Alert.AlertType.INFORMATION, "¡Disciplina '" + lim + "' guardada exitosamente!\nHa sido agregada al catálogo de disciplinas.");
                    a.setHeaderText("Disciplina guardada");
                    a.showAndWait();
                }
            });
        });

        Label lblAyudaDisc = new Label("Selecciona una disciplina o usa «+ Nueva disciplina» para añadirla.");
        lblAyudaDisc.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");
        lblAyudaDisc.setWrapText(true);

        fDisc.getChildren().addAll(lDiscRow, cbDisciplina, lblAyudaDisc);

        // Instructor cargado dinámicamente desde DatosDemo
        VBox fInst = new VBox(6);
        Label lInst = campoLabel("Instructor asignado *");
        cbInstructor = new ComboBox<>();
        datos.getInstructores().forEach(ins -> cbInstructor.getItems().add(ins.nombre()));
        cbInstructor.setValue(null);
        cbInstructor.setPromptText("Seleccionar instructor...");
        cbInstructor.setMaxWidth(Double.MAX_VALUE);
        cbInstructor.setStyle("-fx-font-size: 13px; -fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-padding: 3px 6px;");
        fInst.getChildren().addAll(lInst, cbInstructor);

        grid1.add(fDisc, 0, 0);
        grid1.add(fInst, 1, 0);
        academia.ui.ResponsiveForms.adaptar(grid1, 620, false);
        sec1.getChildren().addAll(sec1Header, grid1);

        // ── SECCIÓN 2: SALA Y CAPACIDAD ───────────────────────────────────
        VBox sec2 = new VBox(16);
        HBox sec2Header = crearSeccionHeader("2", "SALA Y CAPACIDAD");

        GridPane grid2 = new GridPane();
        grid2.setHgap(20);
        grid2.setVgap(16);
        grid2.getColumnConstraints().addAll(c1, c2);

        // Sala
        VBox fSala = new VBox(6);
        Label lSala = campoLabel("Sala de clase *");
        cbSala = new ComboBox<>();
        cbSala.getItems().setAll(datos.getSalas().stream().map(academia.ui.model.Models.Sala::etiqueta).toList());
        cbSala.setValue(null);
        cbSala.setPromptText("Seleccionar sala...");
        cbSala.setMaxWidth(Double.MAX_VALUE);
        cbSala.setStyle("-fx-font-size: 13px; -fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-padding: 3px 6px;");
        Button nuevaSala = new Button("+ Nueva sala");
        nuevaSala.getStyleClass().add("btn-secondary");
        nuevaSala.setOnAction(e -> NuevaSalaDialog.mostrar(getScene().getWindow()).ifPresent(sala -> {
            cbSala.getItems().setAll(datos.getSalas().stream().map(academia.ui.model.Models.Sala::etiqueta).toList());
            cbSala.setValue(sala.etiqueta());
        }));
        HBox filaSala = new HBox(8, cbSala, nuevaSala);
        HBox.setHgrow(cbSala, Priority.ALWAYS);
        fSala.getChildren().addAll(lSala, filaSala);

        // Cupo límite de alumnos
        VBox fCupo = new VBox(6);
        Label lCupo = campoLabel("Cupo límite de alumnos *");
        HBox cupoBox = new HBox();
        cupoBox.setAlignment(Pos.CENTER_LEFT);
        cupoBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 2px 10px;");

        txtCupo = new TextField();
        txtCupo.setPromptText("Ej. 20");
        txtCupo.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-font-size: 13px; -fx-font-weight: 700;");
        HBox.setHgrow(txtCupo, Priority.ALWAYS);

        Label lblSuffix = new Label("alumnos");
        lblSuffix.setStyle("-fx-font-size: 12px; -fx-text-fill: #94a3b8;");
        cupoBox.getChildren().addAll(txtCupo, lblSuffix);
        fCupo.getChildren().addAll(lCupo, cupoBox);

        grid2.add(fSala, 0, 0);
        grid2.add(fCupo, 1, 0);
        academia.ui.ResponsiveForms.adaptar(grid2, 620, false);
        sec2.getChildren().addAll(sec2Header, grid2);

        // ── SECCIÓN 3: FRECUENCIA Y HORAS ─────────────────────────────────
        VBox sec3 = new VBox(16);
        HBox sec3Header = crearSeccionHeader("3", "FRECUENCIA Y HORAS");

        // Días de recurrencia semanal (inician todos deseleccionados/vacíos)
        VBox fDias = new VBox(8);
        Label lDias = campoLabel("Días de recurrencia semanal *");

        academia.ui.ResponsiveToolbar diasCardsRow = new academia.ui.ResponsiveToolbar(10);
        diasCardsRow.setAlignment(Pos.CENTER_LEFT);

        dayCards.add(new DayCard("Lun", false));
        dayCards.add(new DayCard("Mar", false));
        dayCards.add(new DayCard("Mié", false));
        dayCards.add(new DayCard("Jue", false));
        dayCards.add(new DayCard("Vie", false));
        dayCards.add(new DayCard("Sáb", false));
        dayCards.add(new DayCard("Dom", false));

        for (DayCard dc : dayCards) {
            diasCardsRow.getChildren().add(dc);
            dc.setOnMouseClicked(e -> dc.toggle());
        }
        fDias.getChildren().addAll(lDias, diasCardsRow);

        // Turno, Hora inicio, Hora fin en una fila de 3
        GridPane gridHoras = new GridPane();
        gridHoras.setHgap(16);
        gridHoras.setVgap(16);
        ColumnConstraints ch1 = new ColumnConstraints(); ch1.setPercentWidth(34);
        ColumnConstraints ch2 = new ColumnConstraints(); ch2.setPercentWidth(33);
        ColumnConstraints ch3 = new ColumnConstraints(); ch3.setPercentWidth(33);
        gridHoras.getColumnConstraints().addAll(ch1, ch2, ch3);

        VBox fTurno = new VBox(6);
        Label lTurno = campoLabel("Turno *");
        cbTurno = new ComboBox<>();
        cbTurno.getItems().addAll("Mañana", "Tarde", "Noche");
        cbTurno.setValue(null);
        cbTurno.setPromptText("Seleccionar turno...");
        cbTurno.setMaxWidth(Double.MAX_VALUE);
        cbTurno.setStyle("-fx-font-size: 13px; -fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-padding: 3px 6px;");
        cbTurno.setOnAction(e -> {
            if ("Mañana".equalsIgnoreCase(cbTurno.getValue())) {
                txtInicio.setText("07:00");
                txtFin.setText("08:00");
            } else if ("Tarde".equalsIgnoreCase(cbTurno.getValue())) {
                txtInicio.setText("16:00");
                txtFin.setText("17:00");
            } else if ("Noche".equalsIgnoreCase(cbTurno.getValue())) {
                txtInicio.setText("19:00");
                txtFin.setText("20:00");
            }
        });
        fTurno.getChildren().addAll(lTurno, cbTurno);

        VBox fIni = new VBox(6);
        Label lIni = campoLabel("Hora inicio *");
        HBox iniBox = new HBox(8);
        iniBox.setAlignment(Pos.CENTER_LEFT);
        iniBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 2px 10px;");
        txtInicio = new TextField();
        txtInicio.setPromptText("Ej. 07:00");
        txtInicio.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-font-size: 13px; -fx-font-weight: 700;");
        HBox.setHgrow(txtInicio, Priority.ALWAYS);
        iniBox.getChildren().addAll(txtInicio, Iconos.of("clock", 16, "#94a3b8"));
        fIni.getChildren().addAll(lIni, iniBox);

        VBox fFin = new VBox(6);
        Label lFin = campoLabel("Hora fin *");
        HBox finBox = new HBox(8);
        finBox.setAlignment(Pos.CENTER_LEFT);
        finBox.setStyle("-fx-background-color: white; -fx-border-color: #cbd5e1; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 2px 10px;");
        txtFin = new TextField();
        txtFin.setPromptText("Ej. 08:00");
        txtFin.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-font-size: 13px; -fx-font-weight: 700;");
        HBox.setHgrow(txtFin, Priority.ALWAYS);
        finBox.getChildren().addAll(txtFin, Iconos.of("clock", 16, "#94a3b8"));
        fFin.getChildren().addAll(lFin, finBox);

        gridHoras.add(fTurno, 0, 0);
        gridHoras.add(fIni, 1, 0);
        gridHoras.add(fFin, 2, 0);

        academia.ui.ResponsiveForms.adaptar(gridHoras, 620, false);
        sec3.getChildren().addAll(sec3Header, fDias, gridHoras);

        // ── Footer con Botones ────────────────────────────────────────────
        Separator sepFoot = new Separator();
        HBox foot = new HBox(12);
        foot.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().addAll("button", "btn-secondary");
        btnCancelar.setStyle("-fx-padding: 9px 20px; -fx-font-size: 13px; -fx-font-weight: 600; -fx-cursor: hand;");
        btnCancelar.setOnAction(e -> onBack.run());

        Button btnGuardar = new Button("Guardar", Iconos.of("check", 16, "white"));
        btnGuardar.getStyleClass().addAll("button", "btn-primary");
        btnGuardar.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-padding: 9px 24px; -fx-font-size: 13px; -fx-font-weight: 700; -fx-background-radius: 8px; -fx-cursor: hand;");
        btnGuardar.setOnAction(e -> procesarGuardar());

        foot.getChildren().addAll(btnCancelar, btnGuardar);

        card.getChildren().addAll(sec1, sec2, sec3, sepFoot, foot);
        getChildren().addAll(header, card);
    }

    private void procesarGuardar() {
        // 1. Obtener disciplina (del editor si la escribió o de la selección)
        String disc = (cbDisciplina.getEditor() != null && !cbDisciplina.getEditor().getText().isBlank())
                ? cbDisciplina.getEditor().getText().trim()
                : (cbDisciplina.getValue() != null ? cbDisciplina.getValue().trim() : null);

        if (disc == null || disc.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Debes seleccionar o escribir el nombre de la disciplina.");
            alert.showAndWait();
            cbDisciplina.requestFocus();
            return;
        }
        if (disc.length() < 2) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "El nombre de la disciplina debe tener al menos 2 caracteres.");
            alert.showAndWait();
            cbDisciplina.requestFocus();
            return;
        }
        if (disc.matches("^[0-9]+$")) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "El nombre de la disciplina no puede contener solo números.");
            alert.showAndWait();
            cbDisciplina.requestFocus();
            return;
        }
        if (disc.contains("(")) disc = disc.substring(0, disc.indexOf("(")).trim();

        // 2. Validación de Instructor obligatorio
        String inst = cbInstructor.getValue();
        if (inst == null || inst.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Debes seleccionar un instructor asignado.");
            alert.showAndWait();
            cbInstructor.requestFocus();
            return;
        }

        // 4. Validación de Sala obligatoria
        String sala = cbSala.getValue();
        if (sala == null || sala.trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Debes seleccionar una sala de clase.");
            alert.showAndWait();
            cbSala.requestFocus();
            return;
        }

        // 5. Validación de Cupo
        int cupo = 20;
        try {
            String cupoStr = txtCupo.getText().trim();
            if (cupoStr.isEmpty()) throw new NumberFormatException();
            cupo = Integer.parseInt(cupoStr);
            if (cupo <= 0) throw new NumberFormatException();
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Ingrese un cupo válido de alumnos (mayor a 0).");
            alert.showAndWait();
            txtCupo.requestFocus();
            return;
        }

        // 6. Validación de Días seleccionados
        List<String> dias = new ArrayList<>();
        for (DayCard dc : dayCards) {
            if (dc.isActive()) {
                dias.add(switch (dc.dayName) {
                    case "Lun" -> "Lunes";
                    case "Mar" -> "Martes";
                    case "Mié" -> "Miércoles";
                    case "Jue" -> "Jueves";
                    case "Vie" -> "Viernes";
                    case "Sáb" -> "Sábado";
                    default    -> "Domingo";
                });
            }
        }
        if (dias.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Debes seleccionar al menos un día de recurrencia semanal (Lun, Mar, Mié...).");
            alert.showAndWait();
            return;
        }

        // 7. Validación de Horas
        String horaIni = txtInicio.getText().trim();
        String horaFin = txtFin.getText().trim();
        if (horaIni.isEmpty() || horaFin.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Debe especificar la hora de inicio y fin de la clase.");
            alert.showAndWait();
            return;
        }

        LocalTime inicio;
        LocalTime fin;
        try {
            DateTimeFormatter entrada = DateTimeFormatter.ofPattern("H:mm")
                    .withResolverStyle(java.time.format.ResolverStyle.STRICT);
            inicio = LocalTime.parse(horaIni, entrada);
            fin = LocalTime.parse(horaFin, entrada);
            if (!fin.isAfter(inicio)) {
                new Alert(Alert.AlertType.WARNING, "La hora de fin debe ser posterior a la de inicio.").showAndWait();
                return;
            }
        } catch (DateTimeParseException fallo) {
            new Alert(Alert.AlertType.WARNING, "Ingrese las horas en formato de 24 horas, por ejemplo 16:00.").showAndWait();
            return;
        }

        ClaseProgramada clase = new ClaseProgramada(
                java.util.UUID.randomUUID().toString(),
                disc,
                inst,
                dias,
                inicio.toString(),
                fin.toString(),
                cupo,
                0,
                datos.nombreSala(sala)
        );
        try {
            datos.guardar(clase);
        } catch (RuntimeException fallo) {
            AlertasGuardado.mostrar(getScene().getWindow(), "No se pudo guardar el horario", fallo);
            return;
        }
        onGuardado.run();
    }

    private void guardarNuevaDisciplina() {
        String texto = cbDisciplina.getEditor() != null ? cbDisciplina.getEditor().getText().trim() : "";
        if (texto.isEmpty() && cbDisciplina.getValue() != null) {
            texto = cbDisciplina.getValue().trim();
        }
        if (texto.isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Escriba el nombre de la nueva disciplina antes de guardarla.");
            alert.setHeaderText("Campo vacío");
            alert.showAndWait();
            return;
        }

        datos.agregarDisciplina(texto);
        if (!cbDisciplina.getItems().contains(texto)) {
            cbDisciplina.getItems().add(texto);
        }
        cbDisciplina.setValue(texto);

        Alert a = new Alert(Alert.AlertType.INFORMATION, "¡Disciplina '" + texto + "' guardada exitosamente!\nHa sido agregada al catálogo de disciplinas de la academia.");
        a.setHeaderText("Disciplina guardada");
        a.showAndWait();
    }

    private HBox crearSeccionHeader(String num, String texto) {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setStyle("-fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");

        Label numCircle = new Label(num);
        numCircle.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; " +
                "-fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 9999px; " +
                "-fx-min-width: 20px; -fx-min-height: 20px; -fx-alignment: center;");

        Label lbl = new Label(texto);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af;");

        box.getChildren().addAll(numCircle, lbl);
        return box;
    }

    private Label campoLabel(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        return l;
    }

    /** Tarjeta de día semanal individual interactiva (Lun, Mar, Mié...) */
    private static class DayCard extends VBox {
        private final String dayName;
        private boolean active;
        private final Label lblDay;
        private final Label lblStatus;

        public DayCard(String dayName, boolean active) {
            this.dayName = dayName;
            this.active = active;

            setAlignment(Pos.CENTER);
            setSpacing(3);
            setPrefWidth(72);
            setPrefHeight(62);
            setCursor(javafx.scene.Cursor.HAND);

            lblDay = new Label(dayName);
            lblStatus = new Label();
            getChildren().addAll(lblDay, lblStatus);

            actualizarEstilos();
        }

        public void toggle() {
            active = !active;
            actualizarEstilos();
        }

        public boolean isActive() {
            return active;
        }

        private void actualizarEstilos() {
            if (active) {
                setStyle("-fx-background-color: white; -fx-border-color: #2563eb; -fx-border-width: 1.5px; " +
                        "-fx-border-radius: 10px; -fx-background-radius: 10px;");
                lblDay.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #2563eb;");
                lblStatus.setText("Activo");
                lblStatus.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #2563eb;");
            } else {
                setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-width: 1px; " +
                        "-fx-border-radius: 10px; -fx-background-radius: 10px;");
                lblDay.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
                lblStatus.setText("—");
                lblStatus.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #94a3b8;");
            }
        }
    }
}
